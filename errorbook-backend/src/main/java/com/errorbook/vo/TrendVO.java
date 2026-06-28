package com.errorbook.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 学习趋势 VO（近 7 天）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class TrendVO {

    /** 日期 yyyy-MM-dd */
    private String day;

    /** 当日数量 */
    private Long count;
}
