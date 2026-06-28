package com.errorbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.errorbook.common.BizException;
import com.errorbook.constant.ErrorStatusConstant;
import com.errorbook.context.RequestContext;
import com.errorbook.dto.BatchStatusRequest;
import com.errorbook.dto.QuestionQueryRequest;
import com.errorbook.dto.UpdateRemarkRequest;
import com.errorbook.dto.UpdateStatusRequest;
import com.errorbook.entity.ErrorAiAnalysis;
import com.errorbook.entity.ErrorQuestion;
import com.errorbook.entity.ErrorStatus;
import com.errorbook.entity.ReviewTask;
import com.errorbook.mapper.ErrorAiAnalysisMapper;
import com.errorbook.mapper.ErrorQuestionMapper;
import com.errorbook.mapper.ErrorStatusMapper;
import com.errorbook.mapper.ReviewTaskMapper;
import com.errorbook.service.QuestionService;
import com.errorbook.storage.StorageService;
import com.errorbook.util.EbbinghausUtil;
import com.errorbook.util.JsonUtil;
import com.errorbook.util.PdfExportUtil;
import com.errorbook.vo.PageResult;
import com.errorbook.vo.QuestionDetailVO;
import com.errorbook.vo.QuestionListVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 错题服务实现
 * <p>错题详情 / 状态变更 / 备注 / PDF 导出 / 加入复习 / 分页查询 / 批量操作。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class QuestionServiceImpl implements QuestionService {

    private final ErrorQuestionMapper questionMapper;
    private final ErrorAiAnalysisMapper analysisMapper;
    private final ErrorStatusMapper statusMapper;
    private final ReviewTaskMapper reviewTaskMapper;
    private final StorageService storageService;
    private final PdfExportUtil pdfExportUtil;
    private final EbbinghausUtil ebbinghausUtil;
    private final com.errorbook.service.AiAnalysisService aiAnalysisService;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public QuestionDetailVO getDetail(Long id) {
        ErrorQuestion q = questionMapper.selectById(id);
        if (q == null) {
            throw new BizException(404, "错题不存在: " + id);
        }
        QuestionDetailVO vo = new QuestionDetailVO();
        vo.setId(q.getId());
        vo.setImageUrl(q.getImageUrl());
        vo.setOcrText(q.getOcrText());
        vo.setTitle(q.getTitle());
        vo.setSubject(q.getSubject());
        vo.setScenario(q.getScenario());
        vo.setErrorType(q.getErrorType());
        vo.setStatusCode(q.getStatusCode());
        vo.setRemark(q.getRemark());
        vo.setErrorTime(q.getErrorTime());
        vo.setArchived(q.getArchived() == null ? 0 : q.getArchived());
        vo.setCreateTime(q.getCreateTime());

        // 状态字典翻译
        ErrorStatus status = statusMapper.selectOne(
                new LambdaQueryWrapper<ErrorStatus>().eq(ErrorStatus::getStatusCode, q.getStatusCode())
        );
        if (status != null) {
            vo.setStatusName(status.getStatusName());
            vo.setColor(status.getColor());
        }

        // AI 分析（取最新一条）
        ErrorAiAnalysis ai = analysisMapper.selectOne(
                new LambdaQueryWrapper<ErrorAiAnalysis>()
                        .eq(ErrorAiAnalysis::getQuestionId, id)
                        .orderByDesc(ErrorAiAnalysis::getId)
                        .last("LIMIT 1")
        );
        if (ai != null) {
            QuestionDetailVO.Analysis a = new QuestionDetailVO.Analysis();
            a.setKnowledge(ai.getKnowledge());
            a.setKnowledgeConcept(ai.getKnowledgeConcept());
            a.setErrorType(q.getErrorType());
            a.setErrorRootCause(ai.getErrorRootCause());
            a.setErrorAnalysis(ai.getErrorAnalysis());
            a.setCorrectAnswer(ai.getCorrectAnswer());
            // solveSteps JSON 解析需要异常保护，避免非法数据导致整个详情接口崩溃
            try {
                a.setSolveSteps(JsonUtil.parseStringList(ai.getSolveSteps()));
            } catch (Exception e) {
                log.warn("解析 solveSteps JSON 失败: {}", e.getMessage());
                a.setSolveSteps(new java.util.ArrayList<>());
            }
            a.setTip(ai.getTip());
            a.setSummary(ai.getSummary());
            // 解析类似练习题JSON
            if (ai.getSimilarQuestions() != null && !ai.getSimilarQuestions().isBlank()) {
                try {
                    a.setSimilarQuestions(JsonUtil.parseList(ai.getSimilarQuestions(), QuestionDetailVO.SimilarQuestion.class));
                } catch (Exception e) {
                    log.warn("解析类似练习题JSON失败: {}", e.getMessage());
                }
            }
            a.setThoughtProcess(ai.getThoughtProcess());
            a.setModelUsed(ai.getModelUsed());
            a.setModelDisplayName(ai.getModelDisplayName());
            vo.setAnalysis(a);
        }
        return vo;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateStatus(Long id, UpdateStatusRequest req) {
        ErrorQuestion q = questionMapper.selectById(id);
        if (q == null) {
            throw new BizException(404, "错题不存在: " + id);
        }
        String statusCode = req.getStatusCode();
        validateStatusCode(statusCode);

        q.setStatusCode(statusCode);
        questionMapper.updateById(q);

        // 同步更新关联 PENDING 复习任务的优先级
        ReviewTask pendingTask = reviewTaskMapper.selectOne(
                new LambdaQueryWrapper<ReviewTask>()
                        .eq(ReviewTask::getQuestionId, id)
                        .eq(ReviewTask::getStatus, "PENDING")
                        .last("LIMIT 1")
        );
        if (pendingTask != null) {
            int reviewCount = pendingTask.getReviewCount() == null ? 0 : pendingTask.getReviewCount();
            pendingTask.setPriority(ebbinghausUtil.calcPriority(statusCode, reviewCount));
            reviewTaskMapper.updateById(pendingTask);
        }
        log.info("[{}] 错题 {} 状态变更为 {}", RequestContext.REQUEST_ID.orElse("unknown"), id, statusCode);
    }

    @Override
    public void updateRemark(Long id, UpdateRemarkRequest req) {
        ErrorQuestion q = questionMapper.selectById(id);
        if (q == null) {
            throw new BizException(404, "错题不存在: " + id);
        }
        q.setRemark(req.getRemark() == null ? "" : req.getRemark());
        questionMapper.updateById(q);
        log.info("[{}] 错题 {} 备注已更新", RequestContext.REQUEST_ID.orElse("unknown"), id);
    }

    @Override
    public byte[] exportSinglePdf(Long id) {
        QuestionDetailVO vo = getDetail(id);
        byte[] imageBytes = readImageBytes(vo.getImageUrl(), String.valueOf(id));
        return pdfExportUtil.exportSingle(vo, imageBytes);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void addReview(Long id) {
        ErrorQuestion q = questionMapper.selectById(id);
        if (q == null) {
            throw new BizException(404, "错题不存在: " + id);
        }
        // 若已有 PENDING 任务则直接返回，避免重复
        ReviewTask existing = reviewTaskMapper.selectOne(
                new LambdaQueryWrapper<ReviewTask>()
                        .eq(ReviewTask::getQuestionId, id)
                        .eq(ReviewTask::getStatus, "PENDING")
                        .last("LIMIT 1")
        );
        if (existing != null) {
            log.info("[{}] 错题 {} 已存在待复习任务 {}, 跳过", RequestContext.REQUEST_ID.orElse("unknown"), id, existing.getId());
            return;
        }
        // 取历史最大 review_count，继续递进
        Integer maxCount = reviewTaskMapper.selectList(
                        new LambdaQueryWrapper<ReviewTask>()
                                .eq(ReviewTask::getQuestionId, id)
                                .orderByDesc(ReviewTask::getReviewCount)
                                .last("LIMIT 1"))
                .stream()
                .map(ReviewTask::getReviewCount)
                .findFirst()
                .orElse(0);
        int newCount = (maxCount == null ? 0 : maxCount) + 1;
        String statusCode = q.getStatusCode() == null ? ErrorStatusConstant.UNMASTERED : q.getStatusCode();
        ReviewTask task = new ReviewTask();
        task.setQuestionId(id);
        task.setUserId(q.getUserId() == null ? RequestContext.USER_ID.orElse(1L) : q.getUserId());
        task.setReviewDate(LocalDate.now());
        task.setReviewCount(newCount);
        task.setNextReviewDate(ebbinghausUtil.calcNextReviewDate(newCount));
        task.setPriority(ebbinghausUtil.calcPriority(statusCode, newCount));
        task.setStatus("PENDING");
        reviewTaskMapper.insert(task);
        log.info("[{}] 错题 {} 加入复习队列, taskId={}, reviewCount={}",
                RequestContext.REQUEST_ID.orElse("unknown"), id, task.getId(), newCount);
    }

    @Override
    public PageResult<QuestionListVO> pageQuery(QuestionQueryRequest req) {
        Long userId = RequestContext.USER_ID.orElse(1L);
        int page = req.getPage() == null || req.getPage() < 1 ? 1 : req.getPage();
        int size = req.getSize() == null || req.getSize() < 1 ? 10 : req.getSize();
        if (size > 100) {
            size = 100;
        }

        LambdaQueryWrapper<ErrorQuestion> wrapper = new LambdaQueryWrapper<ErrorQuestion>()
                .eq(ErrorQuestion::getUserId, userId)
                .orderByDesc(ErrorQuestion::getCreateTime);

        // 归档筛选（二期新增）：showArchived=true 显示全部（含归档），false 仅显示未归档
        boolean showArchived = Boolean.TRUE.equals(req.getShowArchived());
        if (!showArchived) {
            wrapper.eq(ErrorQuestion::getArchived, 0);
        }

        if (req.getSubject() != null && !req.getSubject().isBlank()) {
            wrapper.eq(ErrorQuestion::getSubject, req.getSubject());
        }
        if (req.getStatusCode() != null && !req.getStatusCode().isBlank()) {
            wrapper.eq(ErrorQuestion::getStatusCode, req.getStatusCode());
        }
        if (req.getGrade() != null && !req.getGrade().isBlank()) {
            wrapper.eq(ErrorQuestion::getGrade, req.getGrade());
        }
        if (req.getKeyword() != null && !req.getKeyword().isBlank()) {
            String kw = req.getKeyword().trim();
            wrapper.and(w -> w.like(ErrorQuestion::getTitle, kw)
                    .or().like(ErrorQuestion::getOcrText, kw));
        }
        // 月份筛选（yyyy-MM）
        if (req.getMonth() != null && !req.getMonth().isBlank()) {
            String month = req.getMonth().trim();
            try {
                java.time.YearMonth ym = java.time.YearMonth.parse(month);
                LocalDate monthStart = ym.atDay(1);
                LocalDate monthEnd = ym.atEndOfMonth();
                wrapper.ge(ErrorQuestion::getErrorTime, monthStart);
                wrapper.le(ErrorQuestion::getErrorTime, monthEnd);
            } catch (Exception e) {
                log.warn("[查询] 月份格式无效: {}", month);
            }
        }
        LocalDate startDate = parseDate(req.getStartDate());
        LocalDate endDate = parseDate(req.getEndDate());
        if (startDate != null) {
            wrapper.ge(ErrorQuestion::getErrorTime, startDate);
        }
        if (endDate != null) {
            wrapper.le(ErrorQuestion::getErrorTime, endDate);
        }

        Page<ErrorQuestion> pageResult = questionMapper.selectPage(new Page<>(page, size), wrapper);
        List<ErrorQuestion> records = pageResult.getRecords();
        if (records == null || records.isEmpty()) {
            return PageResult.of(new ArrayList<>(), pageResult.getTotal(), page, size);
        }

        // 预加载状态字典 + AI 分析知识点
        Map<String, ErrorStatus> statusMap = loadStatusMap();
        Map<Long, String> knowledgeMap = loadKnowledgeMap(records.stream().map(ErrorQuestion::getId).toList());

        List<QuestionListVO> list = new ArrayList<>(records.size());
        for (ErrorQuestion q : records) {
            QuestionListVO vo = new QuestionListVO();
            vo.setId(q.getId());
            vo.setTitle(q.getTitle());
            vo.setSubject(q.getSubject());
            vo.setStatusCode(q.getStatusCode());
            vo.setDate(q.getErrorTime());
            vo.setErrorType(q.getErrorType());
            vo.setArchived(q.getArchived() == null ? 0 : q.getArchived());
            vo.setCreateTime(q.getCreateTime());
            vo.setGrade(q.getGrade());
            ErrorStatus st = statusMap.get(q.getStatusCode());
            if (st != null) {
                vo.setStatusName(st.getStatusName());
                vo.setColor(st.getColor());
            }
            vo.setKnowledge(knowledgeMap.get(q.getId()));
            list.add(vo);
        }
        return PageResult.of(list, pageResult.getTotal(), page, size);
    }

    @Override
    public byte[] batchExportPdf(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BizException(400, "ids 不能为空");
        }
        List<QuestionDetailVO> voList = new ArrayList<>(ids.size());
        List<byte[]> imgList = new ArrayList<>(ids.size());
        for (Long id : ids) {
            QuestionDetailVO vo = getDetail(id);
            voList.add(vo);
            imgList.add(readImageBytes(vo.getImageUrl(), String.valueOf(id)));
        }
        return pdfExportUtil.exportBatch(voList, imgList);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchUpdateStatus(BatchStatusRequest req) {
        String statusCode = req.getStatusCode();
        validateStatusCode(statusCode);
        List<Long> ids = req.getIds();
        if (ids == null || ids.isEmpty()) {
            return;
        }
        // 批量更新错题状态
        questionMapper.update(null,
                new LambdaUpdateWrapper<ErrorQuestion>()
                        .in(ErrorQuestion::getId, ids)
                        .set(ErrorQuestion::getStatusCode, statusCode)
        );
        // 同步更新关联 PENDING 复习任务优先级
        List<ReviewTask> pendingTasks = reviewTaskMapper.selectList(
                new LambdaQueryWrapper<ReviewTask>()
                        .in(ReviewTask::getQuestionId, ids)
                        .eq(ReviewTask::getStatus, "PENDING")
        );
        for (ReviewTask t : pendingTasks) {
            int reviewCount = t.getReviewCount() == null ? 0 : t.getReviewCount();
            t.setPriority(ebbinghausUtil.calcPriority(statusCode, reviewCount));
            reviewTaskMapper.updateById(t);
        }
        log.info("[{}] 批量更新 {} 条错题状态为 {}", RequestContext.REQUEST_ID.orElse("unknown"), ids.size(), statusCode);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void batchDelete(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        // 先查 fileKey 与归档状态用于清理与拦截
        List<ErrorQuestion> questions = questionMapper.selectList(
                new LambdaQueryWrapper<ErrorQuestion>()
                        .select(ErrorQuestion::getId, ErrorQuestion::getFileKey, ErrorQuestion::getArchived)
                        .in(ErrorQuestion::getId, ids)
        );
        // 归档状态拦截（二期新增）：归档错题禁止删除，需先取消归档
        List<Long> archivedIds = questions.stream()
                .filter(q -> q.getArchived() != null && q.getArchived() == 1)
                .map(ErrorQuestion::getId)
                .toList();
        if (!archivedIds.isEmpty()) {
            throw new BizException("已归档错题无法删除，请先取消归档后再操作。涉及错题ID: " + archivedIds);
        }
        // 逻辑删除错题（@TableLogic 自动转换为 UPDATE deleted=1）
        questionMapper.deleteByIds(ids);
        // 异步清理存储文件（不阻塞主流程）
        List<String> fileKeys = new ArrayList<>();
        for (ErrorQuestion q : questions) {
            if (q.getFileKey() != null && !q.getFileKey().isBlank()) {
                fileKeys.add(q.getFileKey());
            }
        }
        if (!fileKeys.isEmpty()) {
            try {
                storageService.batchDelete(fileKeys);
            } catch (Exception e) {
                log.warn("[{}] 批量删除存储文件失败（错题已逻辑删除）: {}",
                        RequestContext.REQUEST_ID.orElse("unknown"), e.getMessage());
            }
        }
        log.info("[{}] 批量删除 {} 条错题", RequestContext.REQUEST_ID.orElse("unknown"), ids.size());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void archive(Long id) {
        ErrorQuestion q = questionMapper.selectById(id);
        if (q == null) {
            throw new BizException(404, "错题不存在: " + id);
        }
        q.setArchived(1);
        questionMapper.updateById(q);
        log.info("[{}] 错题 {} 已归档", RequestContext.REQUEST_ID.orElse("unknown"), id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void unarchive(Long id) {
        ErrorQuestion q = questionMapper.selectById(id);
        if (q == null) {
            throw new BizException(404, "错题不存在: " + id);
        }
        q.setArchived(0);
        questionMapper.updateById(q);
        log.info("[{}] 错题 {} 已取消归档", RequestContext.REQUEST_ID.orElse("unknown"), id);
    }

    @Override
    public void retryAnalyze(Long id) {
        ErrorQuestion q = questionMapper.selectById(id);
        if (q == null) {
            throw new BizException(404, "错题不存在: " + id);
        }
        try {
            aiAnalysisService.analyzeQuestion(id, false);
            log.info("[{}] 错题 {} 重试解析已触发", RequestContext.REQUEST_ID.orElse("unknown"), id);
        } catch (Exception e) {
            log.error("[{}] 错题 {} 重试解析失败: {}", RequestContext.REQUEST_ID.orElse("unknown"), id, e.getMessage());
            throw new BizException("解析失败: " + e.getMessage());
        }
    }

    private void validateStatusCode(String statusCode) {
        if (statusCode == null || statusCode.isBlank()) {
            throw new BizException("状态码不能为空");
        }
        if (!statusCode.equals(ErrorStatusConstant.UNMASTERED)
                && !statusCode.equals(ErrorStatusConstant.REVIEWING)
                && !statusCode.equals(ErrorStatusConstant.MASTERED)
                && !statusCode.equals(ErrorStatusConstant.REPEAT)) {
            throw new BizException("状态码非法: " + statusCode);
        }
    }

    private LocalDate parseDate(String s) {
        if (s == null || s.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(s.trim(), DATE_FMT);
        } catch (DateTimeParseException e) {
            throw new BizException("日期格式错误: " + s + "，应为 yyyy-MM-dd");
        }
    }

    private Map<String, ErrorStatus> loadStatusMap() {
        List<ErrorStatus> all = statusMapper.selectList(null);
        Map<String, ErrorStatus> map = new HashMap<>(all == null ? 0 : all.size());
        if (all != null) {
            for (ErrorStatus s : all) {
                map.put(s.getStatusCode(), s);
            }
        }
        return map;
    }

    private Map<Long, String> loadKnowledgeMap(List<Long> questionIds) {
        if (questionIds == null || questionIds.isEmpty()) {
            return new HashMap<>();
        }
        List<ErrorAiAnalysis> list = analysisMapper.selectList(
                new LambdaQueryWrapper<ErrorAiAnalysis>()
                        .in(ErrorAiAnalysis::getQuestionId, questionIds)
                        .orderByDesc(ErrorAiAnalysis::getId)
        );
        Map<Long, String> map = new HashMap<>(list.size());
        for (ErrorAiAnalysis a : list) {
            // 保留最新一条（id 最大），靠前的覆盖靠后的
            if (!map.containsKey(a.getQuestionId())) {
                map.put(a.getQuestionId(), a.getKnowledge());
            }
        }
        return map;
    }

    private byte[] readImageBytes(String accessUrl, String questionIdHint) {
        if (accessUrl == null || accessUrl.isBlank()) {
            return null;
        }
        try (InputStream is = storageService.getFileStream(accessUrl)) {
            return is.readAllBytes();
        } catch (IOException e) {
            log.warn("[{}] 读取错题 {} 图片字节失败: {}",
                    RequestContext.REQUEST_ID.orElse("unknown"), questionIdHint, e.getMessage());
            return null;
        } catch (Exception e) {
            log.warn("[{}] 读取错题 {} 图片失败: {}",
                    RequestContext.REQUEST_ID.orElse("unknown"), questionIdHint, e.getMessage());
            return null;
        }
    }
}
