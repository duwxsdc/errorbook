package com.errorbook.vo;

import lombok.Data;

/**
 * 首页概览 VO
 */
@Data
public class HomeSummaryVO {

    /** 今日日期 yyyy.MM.dd */
    private String todayDate;

    /** 星期几（星期一） */
    private String weekday;

    /** 今日新增错题数 */
    private Long todayNewCount;

    /** 待复习数量 */
    private Long pendingReviewCount;

    /** 已精通总数 */
    private Long masteredCount;
}
