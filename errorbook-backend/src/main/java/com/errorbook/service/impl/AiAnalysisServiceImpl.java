package com.errorbook.service.impl;

import com.alibaba.fastjson2.JSONObject;
import com.errorbook.common.BizException;
import com.errorbook.constant.AiModelConstant;
import com.errorbook.constant.ErrorStatusConstant;
import com.errorbook.context.RequestContext;
import com.errorbook.entity.ErrorAiAnalysis;
import com.errorbook.entity.ErrorQuestion;
import com.errorbook.entity.KnowledgeDict;
import com.errorbook.entity.ReviewTask;
import com.errorbook.mapper.ErrorAiAnalysisMapper;
import com.errorbook.mapper.ErrorQuestionMapper;
import com.errorbook.mapper.ReviewTaskMapper;
import com.errorbook.service.AiAnalysisService;
import com.errorbook.service.KnowledgeService;
import com.errorbook.storage.StorageService;
import com.errorbook.util.AliyunQwenClient;
import com.errorbook.util.EbbinghausUtil;
import com.errorbook.util.ImagePreprocessUtil;
import com.errorbook.util.JsonUtil;
import com.errorbook.util.QwenOcrClient;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.StructuredTaskScope;

/**
 * AI 分析编排服务实现
 * <p>JDK21 预览特性 StructuredTaskScope.ShutdownOnFailure 实现 OCR + 知识点字典并行加载；
 * 阿里云百炼解析 → 校验知识点 → best-effort 兜底接受。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiAnalysisServiceImpl implements AiAnalysisService {

    private final ErrorQuestionMapper questionMapper;
    private final ErrorAiAnalysisMapper analysisMapper;
    private final ReviewTaskMapper reviewTaskMapper;
    private final StorageService storageService;
    private final QwenOcrClient ocrClient;
    private final AliyunQwenClient aliyunClient;
    private final KnowledgeService knowledgeService;
    private final ImagePreprocessUtil imagePreprocessUtil;
    private final EbbinghausUtil ebbinghausUtil;

    @Override
    public AnalysisResult preAnalyze(String fileKey, boolean withThoughtProcess, String ocrFileKey) {
        long start = System.currentTimeMillis();
        String rid = RequestContext.REQUEST_ID.orElse("unknown");

        // 1. 读取图片字节：优先使用 ocrFileKey（裁剪后图像），否则回退 fileKey
        String ocrKey = (ocrFileKey != null && !ocrFileKey.isBlank()) ? ocrFileKey : fileKey;
        byte[] imageBytes = readImageBytes(ocrKey, rid);
        if (imageBytes == null) {
            throw new BizException("图片不存在或读取失败: " + ocrKey);
        }

        // 2. 图片预处理（灰度+二值化+裁剪），失败回退原图
        byte[] processed = imagePreprocessUtil.preprocess(imageBytes);
        log.info("[{}] 预分析图片预处理完成 原始 {} 字节 → 预处理 {} 字节",
                rid, imageBytes.length, processed.length);

        // 3. StructuredTaskScope 并行执行：OCR + 知识点字典加载
        String ocrText;
        List<KnowledgeDict> knowledgeList;
        try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {
            var ocrTask = scope.fork(() -> ocrClient.recognize(processed, "image/png"));
            var knowledgeTask = scope.fork(() -> knowledgeService.listAll());
            scope.join();
            scope.throwIfFailed(ex -> new BizException("OCR / 知识点加载失败: " + ex.getMessage()));
            ocrText = ocrTask.get();
            knowledgeList = knowledgeTask.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BizException("AI 分析被中断");
        }
        if (ocrText == null) {
            ocrText = "";
        }
        log.info("[{}] 预分析 OCR 完成 文本长度 {}", rid, ocrText.length());

        // 4. 提取标题
        String title = extractTitle(ocrText);
        if (title == null || title.isBlank() || "未识别".equals(title)) {
            throw new BizException("OCR 无法识别题目内容，请重新拍摄");
        }

        // 5. 调用阿里云百炼解析
        AiAnalysisService.AnalysisResult result = null;
        try {
            String content = aliyunClient.analyze(ocrText, "", withThoughtProcess);
            result = parseAndValidateRecord(content, knowledgeList);
            if (result != null) {
                log.info("[{}] 预分析阿里云百炼解析成功 (思考过程={})", rid, withThoughtProcess);
            }
        } catch (Exception e) {
            log.warn("[{}] 预分析阿里云百炼调用异常: {}", rid, e.getMessage());
        }

        // 6. 预分析不启用 best-effort 兜底，解析失败直接返回错误
        if (result == null) {
            throw new BizException("AI 解析失败，无法识别题目内容");
        }

        log.info("[{}] 预分析完成 总耗时 {}ms", rid, System.currentTimeMillis() - start);
        return new AnalysisResult(
                title,
                ocrText,
                result.knowledge(),
                result.knowledgeConcept(),
                result.errorType(),
                result.errorRootCause(),
                result.errorAnalysis(),
                result.correctAnswer(),
                JsonUtil.toJson(result.solveSteps()),
                result.tip(),
                result.summary(),
                result.similarQuestions(),
                result.thoughtProcess(),
                result.modelUsed(),
                result.modelDisplayName()
        );
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void saveAnalysis(Long questionId, AnalysisResult analysisResult) {
        String rid = RequestContext.REQUEST_ID.orElse("unknown");
        ErrorQuestion q = questionMapper.selectById(questionId);
        if (q == null) {
            throw new BizException(404, "错题不存在: " + questionId);
        }

        String solveStepsJson = analysisResult.solveSteps();
        ErrorAiAnalysis existing = analysisMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ErrorAiAnalysis>()
                        .eq(ErrorAiAnalysis::getQuestionId, questionId)
                        .orderByDesc(ErrorAiAnalysis::getId)
                        .last("LIMIT 1"));

        if (existing == null) {
            ErrorAiAnalysis ai = new ErrorAiAnalysis();
            ai.setQuestionId(questionId);
            ai.setKnowledge(analysisResult.knowledge());
            ai.setKnowledgeConcept(analysisResult.knowledgeConcept());
            ai.setErrorType(analysisResult.errorType());
            ai.setErrorRootCause(analysisResult.errorRootCause());
            ai.setErrorAnalysis(analysisResult.errorAnalysis());
            ai.setCorrectAnswer(analysisResult.correctAnswer());
            ai.setSolveSteps(solveStepsJson);
            ai.setTip(analysisResult.tip());
            ai.setSummary(analysisResult.summary());
            ai.setSimilarQuestions(analysisResult.similarQuestions());
            ai.setThoughtProcess(analysisResult.thoughtProcess());
            ai.setModelUsed(analysisResult.modelUsed());
            ai.setModelDisplayName(analysisResult.modelDisplayName());
            ai.setOcrRaw(analysisResult.ocrText());
            analysisMapper.insert(ai);
        } else {
            existing.setKnowledge(analysisResult.knowledge());
            existing.setKnowledgeConcept(analysisResult.knowledgeConcept());
            existing.setErrorType(analysisResult.errorType());
            existing.setErrorRootCause(analysisResult.errorRootCause());
            existing.setErrorAnalysis(analysisResult.errorAnalysis());
            existing.setCorrectAnswer(analysisResult.correctAnswer());
            existing.setSolveSteps(solveStepsJson);
            existing.setTip(analysisResult.tip());
            existing.setSummary(analysisResult.summary());
            existing.setSimilarQuestions(analysisResult.similarQuestions());
            existing.setThoughtProcess(analysisResult.thoughtProcess());
            existing.setModelUsed(analysisResult.modelUsed());
            existing.setModelDisplayName(analysisResult.modelDisplayName());
            existing.setOcrRaw(analysisResult.ocrText());
            analysisMapper.updateById(existing);
        }

        q.setErrorType(analysisResult.errorType() != null && !analysisResult.errorType().isBlank() ? analysisResult.errorType() : "未分类");
        questionMapper.updateById(q);

        Long existingTaskCount = reviewTaskMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ReviewTask>()
                        .eq(ReviewTask::getQuestionId, questionId));
        if (existingTaskCount == null || existingTaskCount == 0) {
            ReviewTask task = new ReviewTask();
            task.setQuestionId(questionId);
            task.setUserId(q.getUserId());
            task.setReviewDate(LocalDate.now());
            task.setReviewCount(0);
            task.setNextReviewDate(ebbinghausUtil.calcNextReviewDate(0));
            task.setPriority(ebbinghausUtil.calcPriority(q.getStatusCode(), 0));
            task.setStatus("PENDING");
            reviewTaskMapper.insert(task);
        }

        log.info("[{}] 错题 {} 分析结果保存完成", rid, questionId);
    }

    @Override
    public String ocrOnly(String fileKey, String ocrFileKey) {
        long start = System.currentTimeMillis();
        String rid = RequestContext.REQUEST_ID.orElse("unknown");

        // 1. 读取图片字节：优先使用 ocrFileKey（裁剪后图像），否则回退 fileKey
        String ocrKey = (ocrFileKey != null && !ocrFileKey.isBlank()) ? ocrFileKey : fileKey;
        byte[] imageBytes = readImageBytes(ocrKey, rid);
        if (imageBytes == null) {
            throw new BizException("图片不存在或读取失败: " + ocrKey);
        }

        // 2. 图片预处理（灰度+二值化+裁剪），失败回退原图
        byte[] processed = imagePreprocessUtil.preprocess(imageBytes);
        log.info("[{}] OCR-only 图片预处理完成 原始 {} 字节 → 预处理 {} 字节",
                rid, imageBytes.length, processed.length);

        // 3. 执行 OCR
        String ocrText = ocrClient.recognize(processed, "image/png");
        if (ocrText == null) {
            ocrText = "";
        }
        log.info("[{}] OCR-only 完成 文本长度 {} 耗时 {}ms",
                rid, ocrText.length(), System.currentTimeMillis() - start);

        return ocrText;
    }

    @Override
    public AnalysisResult preAnalyzeWithOcrText(String fileKey, boolean withThoughtProcess, String userOcrText) {
        long start = System.currentTimeMillis();
        String rid = RequestContext.REQUEST_ID.orElse("unknown");

        log.info("[{}] 使用用户编辑的 OCR 文本进行预分析 文本长度 {}", rid, userOcrText.length());

        // 1. 直接使用用户提供的 OCR 文本，跳过识别步骤
        String ocrText = userOcrText;

        // 2. 提取标题
        String title = extractTitle(ocrText);
        if (title == null || title.isBlank() || "未识别".equals(title)) {
            throw new BizException("OCR 文本无法提取标题，请检查输入内容");
        }

        // 3. 加载知识点字典
        List<KnowledgeDict> knowledgeList = knowledgeService.listAll();
        log.info("[{}] 加载知识点字典完成 共 {} 条", rid, knowledgeList.size());

        // 4. 调用阿里云百炼解析
        AiAnalysisService.AnalysisResult result = null;
        try {
            String content = aliyunClient.analyze(ocrText, "", withThoughtProcess);
            result = parseAndValidateRecord(content, knowledgeList);
            if (result != null) {
                log.info("[{}] 预分析（用户OCR文本）阿里云百炼解析成功 (思考过程={})", rid, withThoughtProcess);
            }
        } catch (Exception e) {
            log.warn("[{}] 预分析（用户OCR文本）阿里云百炼调用异常: {}", rid, e.getMessage());
        }

        // 5. 预分析启用 best-effort 兜底：知识点校验失败时使用默认值，确保用户编辑OCR后仍能成功分析
        if (result == null) {
            log.warn("[{}] 预分析（用户OCR文本）解析失败，启用 best-effort 兜底策略", rid);
            // 构造兜底结果：使用AI返回的原始内容，知识点设为"未知知识点"
            result = buildFallbackResult(ocrText, title);
        }

        log.info("[{}] 预分析（用户OCR文本）完成 总耗时 {}ms", rid, System.currentTimeMillis() - start);
        return new AnalysisResult(
                title,
                ocrText,
                result.knowledge(),
                result.knowledgeConcept(),
                result.errorType(),
                result.errorRootCause(),
                result.errorAnalysis(),
                result.correctAnswer(),
                JsonUtil.toJson(result.solveSteps()),
                result.tip(),
                result.summary(),
                result.similarQuestions(),
                result.thoughtProcess(),
                result.modelUsed(),
                result.modelDisplayName()
        );
    }

    /** best-effort 兜底模型标识 */
    private static final String MODEL_FALLBACK = "fallback-empty";

    @Override
    public void analyzeQuestion(Long questionId) {
        analyzeQuestion(questionId, false, null);
    }

    @Override
    public void analyzeQuestion(Long questionId, boolean withThoughtProcess) {
        analyzeQuestion(questionId, withThoughtProcess, null);
    }

    @Override
    public void analyzeQuestion(Long questionId, boolean withThoughtProcess, String ocrFileKey) {
        long start = System.currentTimeMillis();
        String rid = RequestContext.REQUEST_ID.orElse("unknown");

        ErrorQuestion q = questionMapper.selectById(questionId);
        if (q == null) {
            throw new BizException(404, "错题不存在: " + questionId);
        }
        String subject = q.getSubject() == null ? "" : q.getSubject();

        // 1. 读取错题图片字节：优先使用 ocrFileKey（裁剪后图像），否则回退 question.fileKey
        String ocrKey = (ocrFileKey != null && !ocrFileKey.isBlank()) ? ocrFileKey : q.getFileKey();
        byte[] imageBytes = readImageBytes(ocrKey, rid);
        if (imageBytes == null) {
            throw new BizException("错题图片不存在或读取失败: " + ocrKey);
        }

        // 2. 图片预处理（灰度+二值化+裁剪），失败回退原图
        byte[] processed = imagePreprocessUtil.preprocess(imageBytes);
        log.info("[{}] 错题 {} 图片预处理完成 原始 {} 字节 → 预处理 {} 字节",
                rid, questionId, imageBytes.length, processed.length);

        // 3. StructuredTaskScope 并行执行：OCR + 知识点字典加载
        String ocrText;
        List<KnowledgeDict> knowledgeList;
        try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {
            var ocrTask = scope.fork(() -> ocrClient.recognize(processed, "image/png"));
            var knowledgeTask = scope.fork(() -> knowledgeService.listBySubject(subject));
            scope.join();
            scope.throwIfFailed(ex -> new BizException("OCR / 知识点加载失败: " + ex.getMessage()));
            ocrText = ocrTask.get();
            knowledgeList = knowledgeTask.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BizException("AI 分析被中断");
        }
        if (ocrText == null) {
            ocrText = "";
        }
        log.info("[{}] 错题 {} OCR 完成 文本长度 {}", rid, questionId, ocrText.length());

        // 4. 更新错题 OCR 文本与标题
        q.setOcrText(ocrText);
        q.setTitle(extractTitle(ocrText));
        questionMapper.updateById(q);

        // 5. 调用阿里云百炼解析
        InternalAnalysisResult result = null;
        try {
            String content = aliyunClient.analyze(ocrText, subject, withThoughtProcess);
            result = parseAndValidate(content, knowledgeList);
            if (result != null) {
                result.modelUsed = aliyunClient.getModel();
                result.modelDisplayName = aliyunClient.getModelDisplayName();
                log.info("[{}] 错题 {} 阿里云百炼解析成功 (思考过程={})",
                        rid, questionId, withThoughtProcess);
            }
        } catch (Exception e) {
            log.warn("[{}] 错题 {} 阿里云百炼调用异常: {}",
                    rid, questionId, e.getMessage());
        }

        // 6. best-effort 兜底
        if (result == null) {
            log.warn("[{}] 错题 {} 阿里云解析失败，启用 best-effort 兜底", rid, questionId);
            result = buildFallback(ocrText, subject);
        }

        // 7. 持久化分析结果 + 写入 error_type 到错题 + 生成复习任务（事务保护）
        persistAnalysisAndReview(q, ocrText, result);

        log.info("[{}] 错题 {} AI 分析全流程完成 总耗时 {}ms, model={}",
                rid, questionId, System.currentTimeMillis() - start, result.modelUsed);
    }

    /**
     * 解析 AI 返回的 JSON 字符串并按字典校验
     *
     * @param content       AI 返回的 content 字段
     * @param knowledgeList 知识点字典
     */
    private InternalAnalysisResult parseAndValidate(String content, List<KnowledgeDict> knowledgeList) {
        if (content == null || content.isBlank()) {
            return null;
        }
        // 清理可能的 markdown 包裹
        String cleaned = stripCodeFence(content);
        JSONObject obj = JsonUtil.parseObject(cleaned);
        if (obj == null) {
            log.warn("AI 返回内容无法解析为 JSON: {}", truncate(content, 200));
            return null;
        }
        String knowledge = JsonUtil.getStr(obj, "knowledge");
        String knowledgeConcept = JsonUtil.getStr(obj, "knowledge_concept");
        String errorType = JsonUtil.getStr(obj, "error_type");
        String errorRootCause = JsonUtil.getStr(obj, "error_root_cause");
        String errorAnalysis = JsonUtil.getStr(obj, "error_analysis");
        String correctAnswer = JsonUtil.getStr(obj, "correct_answer");
        String tip = JsonUtil.getStr(obj, "tip");
        String summary = JsonUtil.getStr(obj, "summary");
        String similarQuestions = obj.getJSONArray("similar_questions") != null 
                ? obj.getJSONArray("similar_questions").toJSONString() : null;
        String thoughtProcess = JsonUtil.getStr(obj, "thought_process");
        List<String> solveSteps = JsonUtil.parseStringList(obj.getJSONArray("solve_steps") != null
                ? obj.getJSONArray("solve_steps").toJSONString() : null);

        // 必填字段缺失校验
        boolean knowledgeMissing = knowledge == null || knowledge.isBlank();
        boolean rootCauseMissing = errorRootCause == null || errorRootCause.isBlank();
        if (knowledgeMissing && rootCauseMissing) {
            log.warn("AI 返回关键字段缺失，knowledge 与 error_root_cause 均为空");
            return null;
        }

        // 知识点字典校验：核心关键词匹配（取字典项前2字符作为关键词，如"周长计算"→"周长"），
        // AI知识点包含该关键词即视为通过。例如字典"周长计算"匹配AI返回"长方形周长公式的应用"。
        if (!knowledgeMissing && knowledgeList != null && !knowledgeList.isEmpty()) {
            boolean found = false;
            for (KnowledgeDict k : knowledgeList) {
                if (k == null || k.getKnowledgeName() == null) {
                    continue;
                }
                String dictName = k.getKnowledgeName();
                // 完全匹配或字典项包含AI知识点（短知识点场景）
                if (knowledge.equals(dictName) || dictName.contains(knowledge)) {
                    found = true;
                    break;
                }
                // 核心关键词匹配：字典项前2字符作为关键词
                if (dictName.length() >= 2) {
                    String keyword = dictName.substring(0, 2);
                    if (knowledge.contains(keyword)) {
                        found = true;
                        break;
                    }
                }
            }
            if (!found) {
                log.warn("知识点校验失败：知识点 [{}] 不在字典内", knowledge);
                return null;
            }
        }

        InternalAnalysisResult r = new InternalAnalysisResult();
        r.knowledge = knowledgeMissing ? "未知知识点" : knowledge;
        r.knowledgeConcept = knowledgeConcept;
        r.errorType = errorType == null || errorType.isBlank() ? "未分类" : errorType;
        r.errorRootCause = rootCauseMissing ? "未知根源" : errorRootCause;
        r.errorAnalysis = errorAnalysis;
        r.correctAnswer = correctAnswer;
        r.tip = tip == null || tip.isBlank() ? "暂无提示" : tip;
        r.summary = summary;
        r.similarQuestions = similarQuestions;
        r.solveSteps = (solveSteps == null || solveSteps.isEmpty())
                ? List.of("（AI 未返回解题步骤）") : solveSteps;
        r.thoughtProcess = thoughtProcess == null ? "" : thoughtProcess;
        return r;
    }

    /**
     * 解析 AI 返回的 JSON 字符串并按字典校验（返回接口 record）
     */
    private AiAnalysisService.AnalysisResult parseAndValidateRecord(String content, List<KnowledgeDict> knowledgeList) {
        if (content == null || content.isBlank()) {
            return null;
        }
        String cleaned = stripCodeFence(content);
        JSONObject obj = JsonUtil.parseObject(cleaned);
        if (obj == null) {
            log.warn("AI 返回内容无法解析为 JSON: {}", truncate(content, 200));
            return null;
        }
        String knowledge = JsonUtil.getStr(obj, "knowledge");
        String knowledgeConcept = JsonUtil.getStr(obj, "knowledge_concept");
        String errorType = JsonUtil.getStr(obj, "error_type");
        String errorRootCause = JsonUtil.getStr(obj, "error_root_cause");
        String errorAnalysis = JsonUtil.getStr(obj, "error_analysis");
        String correctAnswer = JsonUtil.getStr(obj, "correct_answer");
        String tip = JsonUtil.getStr(obj, "tip");
        String summary = JsonUtil.getStr(obj, "summary");
        String similarQuestions = obj.getJSONArray("similar_questions") != null 
                ? obj.getJSONArray("similar_questions").toJSONString() : null;
        String thoughtProcess = JsonUtil.getStr(obj, "thought_process");
        List<String> solveSteps = JsonUtil.parseStringList(obj.getJSONArray("solve_steps") != null
                ? obj.getJSONArray("solve_steps").toJSONString() : null);

        boolean knowledgeMissing = knowledge == null || knowledge.isBlank();
        boolean rootCauseMissing = errorRootCause == null || errorRootCause.isBlank();
        if (knowledgeMissing && rootCauseMissing) {
            log.warn("AI 返回关键字段缺失，knowledge 与 error_root_cause 均为空");
            return null;
        }

        if (!knowledgeMissing && knowledgeList != null && !knowledgeList.isEmpty()) {
            boolean found = false;
            for (KnowledgeDict k : knowledgeList) {
                if (k == null || k.getKnowledgeName() == null) continue;
                String dictName = k.getKnowledgeName();
                if (knowledge.equals(dictName) || dictName.contains(knowledge)) {
                    found = true;
                    break;
                }
                if (dictName.length() >= 2) {
                    String keyword = dictName.substring(0, 2);
                    if (knowledge.contains(keyword)) {
                        found = true;
                        break;
                    }
                }
            }
            if (!found) {
                log.warn("知识点校验失败：知识点 [{}] 不在字典内", knowledge);
                return null;
            }
        }

        return new AiAnalysisService.AnalysisResult(
                null,
                null,
                knowledgeMissing ? "未知知识点" : knowledge,
                knowledgeConcept,
                errorType == null || errorType.isBlank() ? "未分类" : errorType,
                rootCauseMissing ? "未知根源" : errorRootCause,
                errorAnalysis,
                correctAnswer,
                JsonUtil.toJson((solveSteps == null || solveSteps.isEmpty()) ? List.of("（AI 未返回解题步骤）") : solveSteps),
                tip == null || tip.isBlank() ? "暂无提示" : tip,
                summary,
                similarQuestions,
                thoughtProcess == null ? "" : thoughtProcess,
                aliyunClient.getModel(),
                aliyunClient.getModelDisplayName()
        );
    }

    /**
     * 兜底结果：阿里云解析失败时构造默认值，确保错题仍可入库并加入复习
     */
    private InternalAnalysisResult buildFallback(String ocrText, String subject) {
        InternalAnalysisResult r = new InternalAnalysisResult();
        r.knowledge = "未知知识点";
        r.knowledgeConcept = "";
        r.errorType = "未分类";
        r.errorRootCause = "AI 解析失败，请稍后重试";
        r.errorAnalysis = "";
        r.correctAnswer = "";
        r.tip = "请老师或家长协助解析本题";
        r.summary = "";
        r.similarQuestions = "[]";
        r.solveSteps = List.of("（AI 解析失败，待人工补充）");
        r.thoughtProcess = "";
        r.modelUsed = MODEL_FALLBACK;
        r.modelDisplayName = AiModelConstant.DISPLAY_FALLBACK;
        return r;
    }

    /**
     * 兜底结果（用于预分析）：知识点校验失败时构造默认值
     */
    private AiAnalysisService.AnalysisResult buildFallbackResult(String ocrText, String title) {
        return new AiAnalysisService.AnalysisResult(
                title,
                ocrText,
                "未知知识点",
                "",
                "未分类",
                "AI 解析失败，请稍后重试",
                "",
                "",
                JsonUtil.toJson(List.of("（AI 解析失败，待人工补充）")),
                "请老师或家长协助解析本题",
                "",
                "[]",
                "",
                MODEL_FALLBACK,
                AiModelConstant.DISPLAY_FALLBACK
        );
    }

    /**
     * 入库分析结果 + 同步写 error_type 到错题 + 生成首条 PENDING 复习任务
     */
    @Transactional(rollbackFor = Exception.class)
    public void persistAnalysisAndReview(ErrorQuestion q, String ocrText, InternalAnalysisResult result) {
        // 1. 写 error_ai_analysis（如已存在则更新最新一条，避免重复堆积）
        ErrorAiAnalysis existing = analysisMapper.selectOne(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ErrorAiAnalysis>()
                        .eq(ErrorAiAnalysis::getQuestionId, q.getId())
                        .orderByDesc(ErrorAiAnalysis::getId)
                        .last("LIMIT 1"));
        String solveStepsJson = JsonUtil.toJson(result.solveSteps);
        if (existing == null) {
            ErrorAiAnalysis ai = new ErrorAiAnalysis();
            ai.setQuestionId(q.getId());
            ai.setKnowledge(result.knowledge);
            ai.setErrorRootCause(result.errorRootCause);
            ai.setSolveSteps(solveStepsJson);
            ai.setTip(result.tip);
            ai.setThoughtProcess(result.thoughtProcess);
            ai.setModelUsed(result.modelUsed);
            ai.setModelDisplayName(result.modelDisplayName);
            ai.setOcrRaw(ocrText);
            analysisMapper.insert(ai);
        } else {
            existing.setKnowledge(result.knowledge);
            existing.setErrorRootCause(result.errorRootCause);
            existing.setSolveSteps(solveStepsJson);
            existing.setTip(result.tip);
            existing.setThoughtProcess(result.thoughtProcess);
            existing.setModelUsed(result.modelUsed);
            existing.setModelDisplayName(result.modelDisplayName);
            existing.setOcrRaw(ocrText);
            analysisMapper.updateById(existing);
        }

        // 2. 同步 error_type 写入错题（AI 返回的错误类型）
        q.setErrorType(result.errorType);
        // 同步标题（如果之前未提取到）
        if (q.getTitle() == null || q.getTitle().isBlank() || "待解析".equals(q.getTitle())) {
            q.setTitle(result.knowledge + "-" + result.errorType);
        }
        questionMapper.updateById(q);

        // 3. 生成首条 PENDING 复习任务（若不存在）
        Long existingTaskCount = reviewTaskMapper.selectCount(
                new com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper<ReviewTask>()
                        .eq(ReviewTask::getQuestionId, q.getId()));
        if (existingTaskCount == null || existingTaskCount == 0) {
            ReviewTask task = new ReviewTask();
            task.setQuestionId(q.getId());
            task.setUserId(q.getUserId());
            task.setReviewDate(LocalDate.now());
            task.setReviewCount(0);
            task.setNextReviewDate(ebbinghausUtil.calcNextReviewDate(0));
            task.setPriority(ebbinghausUtil.calcPriority(q.getStatusCode(), 0));
            task.setStatus("PENDING");
            reviewTaskMapper.insert(task);
        }
    }

    /**
     * 从 OCR 文本提取标题（取首行非空文本，截断 20 字符）
     * 自动剥离 qwen3.5-ocr 等模型返回的 LaTeX 包裹标记
     */
    private String extractTitle(String ocrText) {
        if (ocrText == null || ocrText.isBlank()) {
            return "未识别";
        }
        String cleaned = stripLatex(ocrText);
        for (String line : cleaned.split("\\r?\\n")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                return trimmed.length() > 20 ? trimmed.substring(0, 20) + "..." : trimmed;
            }
        }
        return "未识别";
    }

    /**
     * 剥离 OCR 返回中的 LaTeX 包裹标记
     * 处理 qwen3.5-ocr 输出格式：\begin{array}{l}\text{ 已知长方形...}\end{array}
     */
    private String stripLatex(String text) {
        if (text == null) {
            return "";
        }
        String s = text;
        // 移除 ```latex 和 ``` 代码块标记
        s = s.replaceAll("```latex\\s*", "").replaceAll("```\\s*", "");
        // 移除 \begin{...} 和 \end{...} 包裹
        s = s.replaceAll("\\\\begin\\{[^}]*\\}(?:\\{[^}]*\\})?", "");
        s = s.replaceAll("\\\\end\\{[^}]*\\}", "");
        // \text{ 内容 } → 内容（含中文空格场景）
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("\\\\text\\s*\\{\\s*([^}]*)\\s*\\}").matcher(s);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            m.appendReplacement(sb, java.util.regex.Matcher.quoteReplacement(m.group(1)));
        }
        m.appendTail(sb);
        s = sb.toString();
        // 通用 \command{内容} → 内容（处理 \textbf{} \section{} \mathbf{} 等）
        s = s.replaceAll("\\\\[a-zA-Z]+\\{([^}]*)\\}", "$1");
        // 移除残留的 \command（如 \item \quad 等）
        s = s.replaceAll("\\\\[a-zA-Z]+", " ");
        // 移除 $ 和 $$ 数学定界符
        s = s.replaceAll("\\$\\$", "").replaceAll("\\$", "");
        // \\ 或 \\\\ 换行符 → 实际换行
        s = s.replaceAll("\\\\\\\\", "\n");
        // 移除残留的 \, \quad \, 等空白控制符
        s = s.replaceAll("\\\\(quad|,|;|!|:)", " ");
        // 合并多余空格
        s = s.replaceAll("\\s+", " ").trim();
        return s;
    }

    /**
     * 去除 AI 输出可能包裹的 ```json ... ``` 代码块
     */
    private String stripCodeFence(String content) {
        String s = content.trim();
        if (s.startsWith("```")) {
            int firstNewline = s.indexOf('\n');
            if (firstNewline > 0) {
                s = s.substring(firstNewline + 1);
            }
            int lastFence = s.lastIndexOf("```");
            if (lastFence >= 0) {
                s = s.substring(0, lastFence);
            }
        }
        return s.trim();
    }

    private byte[] readImageBytes(String fileKey, String rid) {
        if (fileKey == null || fileKey.isBlank()) {
            return null;
        }
        try (InputStream is = storageService.getFileStream(fileKey)) {
            return is.readAllBytes();
        } catch (IOException e) {
            log.warn("[{}] 读取错题图片字节失败 fileKey={}: {}", rid, fileKey, e.getMessage());
            return null;
        } catch (Exception e) {
            log.warn("[{}] 读取错题图片失败 fileKey={}: {}", rid, fileKey, e.getMessage());
            return null;
        }
    }

    private String truncate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() > max ? s.substring(0, max) + "..." : s;
    }

    /**
     * 内部解析结果载体（增强版：支持知识点概念、错误分析、举一反三、练习题推荐）
     */
    private static class InternalAnalysisResult {
        String knowledge;
        String knowledgeConcept;
        String errorType;
        String errorRootCause;
        String errorAnalysis;
        String correctAnswer;
        List<String> solveSteps = new ArrayList<>();
        String tip;
        String summary;
        String similarQuestions;
        String thoughtProcess;
        String modelUsed;
        String modelDisplayName;
    }
}
