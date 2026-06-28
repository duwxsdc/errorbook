package com.errorbook.vo;

import lombok.Data;

import java.time.LocalDate;

/**
 * 错题列表项 VO
 * <p>对应前端错题库列表展示字段。</p>
 */
@Data
public class QuestionListVO {

    private Long id;

    /** 标题 */
    private String title;

    /** 学科 */
    private String subject;

    /** 知识点（来自 AI 分析） */
    private String knowledge;

    /** 错误类型 */
    private String error;

    /** 状态码 */
    private String statusCode;

    /** 状态名称 */
    private String statusName;

    /** 展示颜色 */
    private String color;

    /** 日期 */
    private LocalDate date;
}
