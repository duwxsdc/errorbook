package com.errorbook.controller;

import com.errorbook.common.Result;
import com.errorbook.service.HomeService;
import com.errorbook.vo.HomeSummaryVO;
import com.errorbook.vo.RecentActivityVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 首页控制器
 * <p>对外暴露 GET /api/v1/home/summary、GET /api/v1/home/recent-activities。</p>
 */
@Slf4j
@RestController
@RequestMapping("/api/v1/home")
@RequiredArgsConstructor
public class HomeController {

    private final HomeService homeService;

    /**
     * 首页概览：今日新增 / 待复习 / 已精通
     */
    @GetMapping("/summary")
    public Result<HomeSummaryVO> summary() {
        return Result.ok(homeService.getSummary());
    }

    /**
     * 最近 3 条活动
     */
    @GetMapping("/recent-activities")
    public Result<List<RecentActivityVO>> recentActivities() {
        return Result.ok(homeService.getRecentActivities());
    }
}
