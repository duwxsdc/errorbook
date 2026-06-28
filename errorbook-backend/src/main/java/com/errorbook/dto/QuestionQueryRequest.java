package com.errorbook.dto;

import lombok.Data;

/**
 * 错题分页查询请求 DTO
 * <p>支持按学科、状态、关键词、时间范围筛选。</p>
 */
@Data
public class QuestionQueryRequest {

    /** 学科（可空） */
    private String subject;

    /** 状态码（可空） */
    private String statusCode;

    /** 关键词：匹配标题/OCR文本/知识点 */
    private String keyword;

    /** 起始日期 yyyy-MM-dd（可空） */
    private String startDate;

    /** 结束日期 yyyy-MM-dd（可空） */
    private String endDate;

    /** 页码（从 1 开始） */
    private Integer page = 1;

    /** 每页大小 */
    private Integer size = 10;
}
