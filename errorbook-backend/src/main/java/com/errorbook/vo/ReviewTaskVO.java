package com.errorbook.vo;

import lombok.Data;

/**
 * 复习任务 VO
 * <p>组装 review_task + error_question + error_ai_analysis，用于今日复习列表展示。</p>
 */
@Data
public class ReviewTaskVO {

    private Long taskId;

    private Long questionId;

    /** 学科 */
    private String subject;

    /** 内容（取 question.ocrText 截断） */
    private String content;

    /** 知识点 */
    private String knowledge;

    /** 提示（易错提醒） */
    private String hint;

    /** 答案/解题步骤概要 */
    private String answer;

    /** 正确答案（完整） */
    private String correctAnswer;

    /** 错误分析 */
    private String errorAnalysis;

    /** 解题思路总结 */
    private String summary;

    /** 题目图片 URL */
    private String imageUrl;

    /** 优先级 */
    private Integer priority;

    /** 上次错误点（错误根源） */
    private String lastErrorPoint;
}
