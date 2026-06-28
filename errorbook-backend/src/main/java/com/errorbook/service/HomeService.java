package com.errorbook.service;

import com.errorbook.vo.HomeSummaryVO;
import com.errorbook.vo.RecentActivityVO;

import java.util.List;

/**
 * 首页服务接口
 * <p>提供首页概览与最近活动数据。</p>
 */
public interface HomeService {

    /**
     * 获取首页概览：今日新增 / 待复习 / 已精通 / 今日日期
     */
    HomeSummaryVO getSummary();

    /**
     * 获取最近 3 条活动（按错题创建时间倒序）
     */
    List<RecentActivityVO> getRecentActivities();
}
