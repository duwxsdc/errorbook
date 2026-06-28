package com.errorbook.vo;

import lombok.Data;

/**
 * 统计概览 VO
 */
@Data
public class StatsOverviewVO {

    /** 已精通数 */
    private Long masteredCount;

    /** 错题总数 */
    private Long totalCount;

    /** 掌握率（百分比，0-100） */
    private Double masteryRate;

    /** 进步率（相对上周掌握数环比提升百分比） */
    private Double improvementRate;
}
