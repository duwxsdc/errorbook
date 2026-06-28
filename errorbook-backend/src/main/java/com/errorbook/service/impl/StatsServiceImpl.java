package com.errorbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.errorbook.common.BizException;
import com.errorbook.constant.ErrorStatusConstant;
import com.errorbook.constant.SubjectConstant;
import com.errorbook.context.RequestContext;
import com.errorbook.entity.ErrorAiAnalysis;
import com.errorbook.entity.ErrorQuestion;
import com.errorbook.mapper.ErrorAiAnalysisMapper;
import com.errorbook.mapper.ErrorQuestionMapper;
import com.errorbook.service.StatsService;
import com.errorbook.vo.StatsOverviewVO;
import com.errorbook.vo.SubjectDistributionVO;
import com.errorbook.vo.TrendVO;
import com.errorbook.vo.WeakPointVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.StructuredTaskScope;

/**
 * 统计服务实现
 * <p>覆盖概览 / 学科分布 / 薄弱知识点 / 学习趋势。
 * 薄弱知识点查询使用 StructuredTaskScope 并行查 4 学科。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StatsServiceImpl implements StatsService {

    private final ErrorQuestionMapper questionMapper;
    private final ErrorAiAnalysisMapper analysisMapper;

    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Override
    public StatsOverviewVO getOverview() {
        Long userId = RequestContext.USER_ID.orElse(1L);

        long total = questionMapper.selectCount(
                new LambdaQueryWrapper<ErrorQuestion>().eq(ErrorQuestion::getUserId, userId)
        );
        long mastered = questionMapper.selectCount(
                new LambdaQueryWrapper<ErrorQuestion>()
                        .eq(ErrorQuestion::getUserId, userId)
                        .eq(ErrorQuestion::getStatusCode, ErrorStatusConstant.MASTERED)
        );
        double masteryRate = total == 0 ? 0.0 : round2(mastered * 100.0 / total);

        // 进步率：本周（最近 7 天）新增已掌握数 vs 上周新增已掌握数
        LocalDate today = LocalDate.now();
        LocalDate thisWeekStart = today.minusDays(6);
        LocalDate lastWeekStart = today.minusDays(13);
        LocalDate lastWeekEnd = today.minusDays(7);

        long thisWeekMastered = questionMapper.selectCount(
                new LambdaQueryWrapper<ErrorQuestion>()
                        .eq(ErrorQuestion::getUserId, userId)
                        .eq(ErrorQuestion::getStatusCode, ErrorStatusConstant.MASTERED)
                        .between(ErrorQuestion::getErrorTime, thisWeekStart, today)
        );
        long lastWeekMastered = questionMapper.selectCount(
                new LambdaQueryWrapper<ErrorQuestion>()
                        .eq(ErrorQuestion::getUserId, userId)
                        .eq(ErrorQuestion::getStatusCode, ErrorStatusConstant.MASTERED)
                        .between(ErrorQuestion::getErrorTime, lastWeekStart, lastWeekEnd)
        );
        double improvementRate;
        if (lastWeekMastered == 0) {
            improvementRate = thisWeekMastered == 0 ? 0.0 : 100.0;
        } else {
            improvementRate = round2((thisWeekMastered - lastWeekMastered) * 100.0 / lastWeekMastered);
        }

        StatsOverviewVO vo = new StatsOverviewVO();
        vo.setTotalCount(total);
        vo.setMasteredCount(mastered);
        vo.setMasteryRate(masteryRate);
        vo.setImprovementRate(improvementRate);
        log.info("[{}] StatsService.getOverview total={} mastered={} rate={}%",
                RequestContext.REQUEST_ID.orElse("unknown"), total, mastered, masteryRate);
        return vo;
    }

    @Override
    public List<SubjectDistributionVO> getSubjectDistribution() {
        Long userId = RequestContext.USER_ID.orElse(1L);
        List<SubjectDistributionVO> result = new ArrayList<>(SubjectConstant.ALL.length);
        for (String subject : SubjectConstant.ALL) {
            long count = questionMapper.selectCount(
                    new LambdaQueryWrapper<ErrorQuestion>()
                            .eq(ErrorQuestion::getUserId, userId)
                            .eq(ErrorQuestion::getSubject, subject)
            );
            result.add(new SubjectDistributionVO(subject, count));
        }
        return result;
    }

    @Override
    public List<WeakPointVO> getWeakPoints() {
        Long userId = RequestContext.USER_ID.orElse(1L);

        // StructuredTaskScope 并行查 4 学科
        Map<String, StructuredTaskScope.Subtask<List<WeakPointVO>>> tasks = new HashMap<>();
        List<WeakPointVO> all = new ArrayList<>();
        try (var scope = new StructuredTaskScope.ShutdownOnFailure()) {
            for (String subject : SubjectConstant.ALL) {
                tasks.put(subject, scope.fork(() -> queryWeakPointsBySubject(userId, subject)));
            }
            scope.join();
            scope.throwIfFailed(ex -> new BizException("薄弱知识点查询失败: " + ex.getMessage()));
            for (String subject : SubjectConstant.ALL) {
                List<WeakPointVO> list = tasks.get(subject).get();
                if (list != null) {
                    all.addAll(list);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new BizException("薄弱知识点查询被中断");
        }

        // 合并后按出错次数倒序取 TOP10
        all.sort(Comparator.comparing(WeakPointVO::getCount, Comparator.nullsLast(Comparator.reverseOrder())));
        if (all.size() > 10) {
            return new ArrayList<>(all.subList(0, 10));
        }
        return all;
    }

    @Override
    public List<TrendVO> getTrend() {
        Long userId = RequestContext.USER_ID.orElse(1L);
        LocalDate today = LocalDate.now();
        List<TrendVO> result = new ArrayList<>(7);
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            LocalDate nextDay = day.plusDays(1);
            long count = questionMapper.selectCount(
                    new LambdaQueryWrapper<ErrorQuestion>()
                            .eq(ErrorQuestion::getUserId, userId)
                            .ge(ErrorQuestion::getErrorTime, day.atStartOfDay())
                            .lt(ErrorQuestion::getErrorTime, nextDay.atStartOfDay())
            );
            result.add(new TrendVO(day.format(DAY_FMT), count));
        }
        return result;
    }

    /**
     * 查询单学科薄弱知识点（按 knowledge 分组 count）
     */
    private List<WeakPointVO> queryWeakPointsBySubject(Long userId, String subject) {
        // 1. 查该用户该学科全部错题 ID
        List<ErrorQuestion> questions = questionMapper.selectList(
                new LambdaQueryWrapper<ErrorQuestion>()
                        .select(ErrorQuestion::getId)
                        .eq(ErrorQuestion::getUserId, userId)
                        .eq(ErrorQuestion::getSubject, subject)
        );
        if (questions == null || questions.isEmpty()) {
            return new ArrayList<>();
        }
        List<Long> ids = questions.stream().map(ErrorQuestion::getId).toList();

        // 2. 查关联 AI 分析
        List<ErrorAiAnalysis> analyses = analysisMapper.selectList(
                new LambdaQueryWrapper<ErrorAiAnalysis>().in(ErrorAiAnalysis::getQuestionId, ids)
        );
        if (analyses == null || analyses.isEmpty()) {
            return new ArrayList<>();
        }

        // 3. 按 knowledge 分组 count
        Map<String, Long> grouped = new HashMap<>();
        for (ErrorAiAnalysis a : analyses) {
            String k = a.getKnowledge();
            if (k == null || k.isBlank()) {
                continue;
            }
            k = k.trim();
            grouped.merge(k, 1L, Long::sum);
        }

        List<WeakPointVO> list = new ArrayList<>(grouped.size());
        for (Map.Entry<String, Long> e : grouped.entrySet()) {
            list.add(new WeakPointVO(e.getKey(), e.getValue(), subject));
        }
        return list;
    }

    private double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
