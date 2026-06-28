package com.errorbook.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 错题列表项 VO
 * <p>对应前端错题库列表展示字段。</p>
 * <p>二期新增：archived 归档状态、errorType 错误类型、createTime 完整时间（年-月-日 时:分:秒）。</p>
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

    /** 错误类型（二期新增：粗心计算/概念不清/审题失误/思路缺失） */
    private String errorType;

    /** 状态码 */
    private String statusCode;

    /** 状态名称 */
    private String statusName;

    /** 展示颜色 */
    private String color;

    /** 错题发生日期 */
    private LocalDate date;

    /** 是否归档：0未归档 / 1已归档（二期新增） */
    private Integer archived;

    /** 录入时间（完整 年-月-日 时:分:秒，二期新增，匹配原型时间格式） */
    private LocalDateTime createTime;

    /** 年级（四期新增） */
    private String grade;
}
