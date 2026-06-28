package com.errorbook.dto;

import lombok.Data;

/**
 * 错题分页查询请求 DTO
 * <p>支持按学科，状态，关键词，时间范围筛选。</p>
 * <p>二期新增：showArchived 控制是否显示已归档错题（默认 false 仅显示未归档）。</p>
 */
@Data
public class QuestionQueryRequest {

    /** 学科（可空） */
    private String subject;

    /** 年级（可空） */
    private String grade;

    /** 状态码（可空） */
    private String statusCode;

    /** 关键词：匹配标题/OCR文本/知识点 */
    private String keyword;

    /** 月份筛选 yyyy-MM（可空） */
    private String month;

    /** 起始日期 yyyy-MM-dd（可空） */
    private String startDate;

    /** 结束日期 yyyy-MM-dd（可空） */
    private String endDate;

    /** 是否显示已归档错题（二期新增，默认 false：仅未归档；true：仅已归档） */
    private Boolean showArchived = false;

    /** 页码（从 1 开始） */
    private Integer page = 1;

    /** 每页大小 */
    private Integer size = 10;
}
