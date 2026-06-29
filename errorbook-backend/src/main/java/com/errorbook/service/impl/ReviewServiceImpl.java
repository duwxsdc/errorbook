package com.errorbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.errorbook.common.BizException;
import com.errorbook.constant.ErrorStatusConstant;
import com.errorbook.context.RequestContext;
import com.errorbook.dto.MarkReviewRequest;
import com.errorbook.entity.ErrorAiAnalysis;
import com.errorbook.entity.ErrorQuestion;
import com.errorbook.entity.ReviewTask;
import com.errorbook.mapper.ErrorAiAnalysisMapper;
import com.errorbook.mapper.ErrorQuestionMapper;
import com.errorbook.mapper.ReviewTaskMapper;
import com.errorbook.service.ReviewService;
import com.errorbook.storage.StorageService;
import com.errorbook.util.EbbinghausUtil;
import com.errorbook.vo.ReviewTaskVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 复习任务服务实现
 * <p>艾宾浩斯复习曲线调度 + 标记复习结果触发状态机变更。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ReviewServiceImpl implements ReviewService {

    private final ReviewTaskMapper reviewTaskMapper;
    private final ErrorQuestionMapper questionMapper;
    private final ErrorAiAnalysisMapper analysisMapper;
    private final EbbinghausUtil ebbinghausUtil;
    private final StorageService storageService;

    @Override
    public List<ReviewTaskVO> getTodayTasks() {
        Long userId = RequestContext.USER_ID.orElse(1L);
        LocalDate today = LocalDate.now();

        List<ReviewTask> tasks = reviewTaskMapper.selectList(
                new LambdaQueryWrapper<ReviewTask>()
                        .eq(ReviewTask::getUserId, userId)
                        .eq(ReviewTask::getStatus, "PENDING")
                        .le(ReviewTask::getReviewDate, today)
                        .orderByDesc(ReviewTask::getPriority)
                        .orderByAsc(ReviewTask::getReviewDate)
        );
        if (tasks == null || tasks.isEmpty()) {
            return new ArrayList<>();
        }

        // 批量预加载关联错题
        List<Long> questionIds = tasks.stream().map(ReviewTask::getQuestionId).distinct().toList();
        Map<Long, ErrorQuestion> questionMap = loadQuestionMap(questionIds);
        Map<Long, ErrorAiAnalysis> analysisMap = loadAnalysisMap(questionIds);

        List<ReviewTaskVO> result = new ArrayList<>(tasks.size());
        for (ReviewTask t : tasks) {
            ReviewTaskVO vo = new ReviewTaskVO();
            vo.setTaskId(t.getId());
            vo.setQuestionId(t.getQuestionId());
            vo.setPriority(t.getPriority() == null ? 50 : t.getPriority());

            ErrorQuestion q = questionMap.get(t.getQuestionId());
            if (q == null) {
                // 关联错题已被删除，跳过该任务
                continue;
            }
            vo.setSubject(q.getSubject());
            vo.setImageUrl(q.getImageUrl());
            String ocr = q.getOcrText();
            // 剥离 qwen3.5-ocr 返回的 LaTeX 包裹标记，避免复习页面显示 \begin{array}{l}\text{...}\end{array}
            vo.setContent(truncate(stripLatex(ocr), 80));
            ErrorAiAnalysis ai = analysisMap.get(t.getQuestionId());
            if (ai != null) {
                vo.setKnowledge(ai.getKnowledge());
                vo.setHint(ai.getTip());
                vo.setLastErrorPoint(ai.getErrorRootCause());
                vo.setCorrectAnswer(ai.getCorrectAnswer());
                vo.setErrorAnalysis(ai.getErrorAnalysis());
                vo.setSummary(ai.getSummary());
                // 答案取解题步骤第一条概要
                String steps = ai.getSolveSteps();
                if (steps != null && !steps.isBlank() && steps.length() > 2) {
                    String first = steps.replaceFirst("^\\[\"?", "")
                            .replaceFirst("\"?.*$", "");
                    vo.setAnswer(truncate(first, 60));
                }
            }
            result.add(vo);
        }
        return result;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void markReview(Long taskId, MarkReviewRequest req) {
        ReviewTask task = reviewTaskMapper.selectById(taskId);
        if (task == null) {
            throw new BizException("复习任务不存在: " + taskId);
        }
        if (!"PENDING".equals(task.getStatus())) {
            throw new BizException("复习任务已完成，不可重复标记");
        }
        String result = req.getResult();
        int currentCount = task.getReviewCount() == null ? 0 : task.getReviewCount();
        int newCount = currentCount + 1;
        LocalDate nextDate = ebbinghausUtil.calcNextReviewDate(newCount);

        task.setReviewCount(newCount);
        task.setNextReviewDate(nextDate);
        task.setLastResult(result);

        ErrorQuestion q = questionMapper.selectById(task.getQuestionId());
        if (q == null) {
            throw new BizException("关联错题不存在: " + task.getQuestionId());
        }

        if ("UNDERSTOOD".equalsIgnoreCase(result)) {
            // 已掌握：任务完成，错题状态变 MASTERED
            task.setStatus("DONE");
            q.setStatusCode(ErrorStatusConstant.MASTERED);
            log.info("[{}] 复习任务 {} 标记为已掌握，错题 {} 状态变 MASTERED",
                    RequestContext.REQUEST_ID.orElse("unknown"), taskId, q.getId());
        } else if ("STILL_NOT".equalsIgnoreCase(result)) {
            // 仍不会：错题状态变 REPEAT，重新调度下次复习
            task.setStatus("PENDING");
            q.setStatusCode(ErrorStatusConstant.REPEAT);
            task.setPriority(ebbinghausUtil.calcPriority(ErrorStatusConstant.REPEAT, newCount));
            task.setReviewDate(nextDate);
            log.info("[{}] 复习任务 {} 标记为仍不会，错题 {} 状态变 REPEAT，下次复习 {}",
                    RequestContext.REQUEST_ID.orElse("unknown"), taskId, q.getId(), nextDate);
        } else {
            throw new BizException("复习结果非法，仅支持 UNDERSTOOD / STILL_NOT");
        }

        reviewTaskMapper.updateById(task);
        questionMapper.updateById(q);
    }

    private Map<Long, ErrorQuestion> loadQuestionMap(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return new HashMap<>();
        }
        List<ErrorQuestion> list = questionMapper.selectList(
                new LambdaQueryWrapper<ErrorQuestion>().in(ErrorQuestion::getId, ids)
        );
        Map<Long, ErrorQuestion> map = new HashMap<>(list.size());
        for (ErrorQuestion q : list) {
            map.put(q.getId(), q);
        }
        return map;
    }

    private Map<Long, ErrorAiAnalysis> loadAnalysisMap(List<Long> questionIds) {
        if (questionIds == null || questionIds.isEmpty()) {
            return new HashMap<>();
        }
        List<ErrorAiAnalysis> list = analysisMapper.selectList(
                new LambdaQueryWrapper<ErrorAiAnalysis>().in(ErrorAiAnalysis::getQuestionId, questionIds)
        );
        Map<Long, ErrorAiAnalysis> map = new HashMap<>(list.size());
        for (ErrorAiAnalysis a : list) {
            // 一个错题可能有多条历史分析，保留最新一条（id 最大）
            ErrorAiAnalysis existing = map.get(a.getQuestionId());
            if (existing == null || (a.getId() != null && a.getId() > existing.getId())) {
                map.put(a.getQuestionId(), a);
            }
        }
        return map;
    }

    private String truncate(String s, int max) {
        if (s == null) {
            return null;
        }
        return s.length() > max ? s.substring(0, max) + "..." : s;
    }

    /**
     * 剥离 OCR 返回中的 LaTeX 包裹标记
     * 处理 qwen3.5-ocr 输出格式：\begin{array}{l}\text{ 已知长方形...}\end{array}
     * 与 AiAnalysisServiceImpl.stripLatex 保持一致，避免复习卡片显示 LaTeX 源码
     */
    private String stripLatex(String text) {
        if (text == null) {
            return "";
        }
        String s = text;
        // 移除 ```latex 和 ``` 代码块标记
        s = s.replaceAll("```latex\\s*", "").replaceAll("```\\s*", "");
        s = s.replaceAll("\\\\begin\\{[^}]*\\}(?:\\{[^}]*\\})?", "");
        s = s.replaceAll("\\\\end\\{[^}]*\\}", "");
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
        s = s.replaceAll("\\\\\\\\", "\n");
        s = s.replaceAll("\\\\(quad|,|;|!|:)", " ");
        s = s.replaceAll("\\s+", " ").trim();
        return s;
    }
}
