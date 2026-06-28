package com.errorbook.service.impl;

import com.errorbook.common.BizException;
import com.errorbook.constant.ErrorStatusConstant;
import com.errorbook.context.RequestContext;
import com.errorbook.dto.AnalyzeRequest;
import com.errorbook.dto.StuUserConfig;
import com.errorbook.entity.ErrorQuestion;
import com.errorbook.entity.StuUser;
import com.errorbook.mapper.ErrorQuestionMapper;
import com.errorbook.mapper.StuUserMapper;
import com.errorbook.service.AiAnalysisService;
import com.errorbook.service.AnalyzeService;
import com.errorbook.storage.CropArea;
import com.errorbook.storage.StorageService;
import com.errorbook.storage.UploadResult;
import com.errorbook.util.JsonUtil;
import com.errorbook.vo.AnalyzeResultVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;

/**
 * 错题上传与分析触发服务实现
 * <p>流程：upload 仅上传图片；analyze 创建错题记录后调用 AiAnalysisService 完整执行 OCR + AI 解析。</p>
 * <p>二期新增：cropArea 裁剪区域，仅裁剪区域送入 OCR，原始图片保留存档；读取用户 AI 思考开关配置。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyzeServiceImpl implements AnalyzeService {

    private final StorageService storageService;
    private final ErrorQuestionMapper questionMapper;
    private final StuUserMapper stuUserMapper;
    private final AiAnalysisService aiAnalysisService;

    @Override
    public UploadResult upload(MultipartFile file) {
        long start = System.currentTimeMillis();
        UploadResult result = storageService.uploadFile(file);
        log.info("[{}] AnalyzeService.upload fileKey={} 耗时 {}ms",
                RequestContext.REQUEST_ID.orElse("unknown"),
                result.getFileKey(), System.currentTimeMillis() - start);
        return result;
    }

    @Override
    public AnalyzeResultVO analyze(AnalyzeRequest req) {
        long start = System.currentTimeMillis();
        Long userId = RequestContext.USER_ID.orElse(1L);

        // 2. 裁剪处理（二期新增）：若提供 cropArea，读取原图裁剪后另存，OCR 使用裁剪后图像
        String ocrFileKey = null;
        if (req.getCropArea() != null) {
            ocrFileKey = cropAndStoreOriginal(req.getFileKey(), req.getCropArea());
            log.info("[{}] 裁剪完成，OCR 使用裁剪图像 fileKey={}",
                    RequestContext.REQUEST_ID.orElse("unknown"), ocrFileKey);
        }

        // 3. 读取用户个性化配置中的 AI 思考过程开关（优先使用请求参数，其次读取用户配置）
        boolean withThoughtProcess = Boolean.TRUE.equals(req.getWithThoughtProcess());
        if (!withThoughtProcess) {
            withThoughtProcess = readUserAiThoughtConfig(userId);
        }

        // 4. 预触发 AI 分析（同步执行：OCR + AI 解析）
        // 解析失败则不创建错题记录，直接返回错误
        AiAnalysisService.AnalysisResult analysisResult;
        try {
            // 四期新增：如果用户传入了编辑后的 OCR 文本，则跳过 OCR 直接使用
            if (req.getUserOcrText() != null && !req.getUserOcrText().isBlank()) {
                log.info("[{}] 使用用户编辑的 OCR 文本，跳过 OCR 识别",
                        RequestContext.REQUEST_ID.orElse("unknown"));
                analysisResult = aiAnalysisService.preAnalyzeWithOcrText(
                        req.getFileKey(), withThoughtProcess, req.getUserOcrText());
            } else {
                analysisResult = aiAnalysisService.preAnalyze(req.getFileKey(), withThoughtProcess, ocrFileKey);
            }
        } catch (Exception e) {
            log.error("[{}] AI 分析失败: {}",
                    RequestContext.REQUEST_ID.orElse("unknown"), e.getMessage(), e);
            throw new BizException("AI 分析失败: " + e.getMessage());
        }

        if (analysisResult == null || analysisResult.title() == null || analysisResult.title().isBlank()) {
            throw new BizException("AI 无法识别题目内容，请重新拍摄或调整裁剪区域");
        }

        // 5. AI 分析成功后才创建错题记录
        ErrorQuestion q = new ErrorQuestion();
        q.setUserId(userId);
        q.setFileKey(req.getFileKey());
        q.setImageUrl(storageService.getAccessUrl(req.getFileKey()));
        q.setSubject(req.getSubject());
        q.setScenario(req.getScenario());
        q.setStatusCode(ErrorStatusConstant.UNMASTERED);
        q.setErrorTime(LocalDate.now());
        q.setGrade(readUserGrade(userId));
        
        String title = buildTitle(req.getSubject(), analysisResult.errorType(), analysisResult.knowledge());
        q.setTitle(title);
        q.setOcrText(analysisResult.ocrText());
        q.setArchived(0);
        questionMapper.insert(q);
        log.info("[{}] AnalyzeService.analyze 创建错题记录 questionId={}",
                RequestContext.REQUEST_ID.orElse("unknown"), q.getId());

        // 6. 将 AI 分析结果入库并生成复习任务
        try {
            aiAnalysisService.saveAnalysis(q.getId(), analysisResult);
        } catch (Exception e) {
            log.error("[{}] 错题 {} AI 分析结果保存失败: {}",
                    RequestContext.REQUEST_ID.orElse("unknown"), q.getId(), e.getMessage(), e);
        }

        log.info("[{}] AnalyzeService.analyze 完成 questionId={} 总耗时 {}ms",
                RequestContext.REQUEST_ID.orElse("unknown"), q.getId(), System.currentTimeMillis() - start);
        return new AnalyzeResultVO(q.getId());
    }

    /**
     * 读取原图字节，按 cropArea 裁剪后存储，返回裁剪后图像 fileKey
     */
    private String cropAndStoreOriginal(String originalFileKey, CropArea cropArea) {
        try (InputStream is = storageService.getFileStream(originalFileKey)) {
            byte[] originalBytes = is.readAllBytes();
            UploadResult cropped = storageService.uploadFile(
                    originalBytes, originalFileKey, "image/png", cropArea);
            return cropped.getFileKey();
        } catch (IOException e) {
            log.warn("[{}] 裁剪图像读取失败 fileKey={}: {}",
                    RequestContext.REQUEST_ID.orElse("unknown"), originalFileKey, e.getMessage());
            return null;
        }
    }

    /**
     * 读取用户个性化配置中的 AI 思考过程开关（默认 false）
     */
    private boolean readUserAiThoughtConfig(Long userId) {
        try {
            StuUser user = stuUserMapper.selectById(userId);
            if (user == null || user.getUserConfig() == null || user.getUserConfig().isBlank()) {
                return false;
            }
            StuUserConfig config = JsonUtil.parse(user.getUserConfig(), StuUserConfig.class);
            return config != null && Boolean.TRUE.equals(config.getShowAiThought());
        } catch (Exception e) {
            log.warn("[{}] 读取用户 AI 思考配置失败 userId={}: {}",
                    RequestContext.REQUEST_ID.orElse("unknown"), userId, e.getMessage());
            return false;
        }
    }

    /**
     * 读取用户年级
     */
    private String readUserGrade(Long userId) {
        try {
            StuUser user = stuUserMapper.selectById(userId);
            if (user == null) {
                return "三年级";
            }
            return user.getGrade() != null ? user.getGrade() : "三年级";
        } catch (Exception e) {
            log.warn("[{}] 读取用户年级失败 userId={}: {}",
                    RequestContext.REQUEST_ID.orElse("unknown"), userId, e.getMessage());
            return "三年级";
        }
    }

    /**
     * 构建错题标题，格式：科目-错误类型-错误知识点-时间戳
     * 例如：数学-计算粗心-应用题-20260628152301
     */
    private String buildTitle(String subject, String errorType, String knowledge) {
        String safeSubject = (subject == null || subject.isBlank()) ? "未分类" : subject;
        String safeErrorType = (errorType == null || errorType.isBlank()) ? "未分类" : errorType;
        String safeKnowledge = (knowledge == null || knowledge.isBlank()) ? "未分类" : knowledge;

        // 时间戳格式：yyyyMMddHHmmss（14位：年月日时分秒）
        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        String timestamp = now.format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        
        return String.format("%s-%s-%s-%s", safeSubject, safeErrorType, safeKnowledge, timestamp);
    }
}
