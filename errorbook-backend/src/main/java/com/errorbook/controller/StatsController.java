package com.errorbook.controller;

import com.errorbook.common.Result;
import com.errorbook.service.StatsService;
import com.errorbook.vo.StatsOverviewVO;
import com.errorbook.vo.SubjectDistributionVO;
import com.errorbook.vo.TrendVO;
import com.errorbook.vo.WeakPointVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 统计控制器
 * <p>对外暴露 GET /api/v1/stats/{overview,subject-distribution,weak-points,trend}。</p>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/stats")
@RequiredArgsConstructor
public class StatsController {

    private final StatsService statsService;

    /**
     * 统计概览：错题总数 / 已精通 / 掌握率 / 进步率
     */
    @GetMapping("/overview")
    public Result<StatsOverviewVO> overview() {
        return Result.ok(statsService.getOverview());
    }

    /**
     * 学科分布：4 学科错题数
     */
    @GetMapping("/subject-distribution")
    public Result<List<SubjectDistributionVO>> subjectDistribution() {
        return Result.ok(statsService.getSubjectDistribution());
    }

    /**
     * 薄弱知识点 TOP10
     */
    @GetMapping("/weak-points")
    public Result<List<WeakPointVO>> weakPoints() {
        return Result.ok(statsService.getWeakPoints());
    }

    /**
     * 近 7 天学习趋势
     */
    @GetMapping("/trend")
    public Result<List<TrendVO>> trend() {
        return Result.ok(statsService.getTrend());
    }
}
