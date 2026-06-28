package com.errorbook.vo;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 错题详情 VO
 * <p>组装 error_question + error_ai_analysis + error_status 字典信息。</p>
 */
@Data
public class QuestionDetailVO {

    private Long id;

    /** 错题图片可访问URL */
    private String imageUrl;

    /** OCR 题干文本 */
    private String ocrText;

    /** 标题 */
    private String title;

    /** 学科 */
    private String subject;

    /** 场景 */
    private String scenario;

    /** 错误类型 */
    private String errorType;

    /** 状态码 */
    private String statusCode;

    /** 状态名称（字典翻译） */
    private String statusName;

    /** 展示颜色 */
    private String color;

    /** 备注 */
    private String remark;

    /** 错题发生日期 */
    private LocalDate errorTime;

    /** AI 分析结果（无分析时为 null） */
    private Analysis analysis;

    /**
     * AI 分析结果内嵌结构
     */
    @Data
    public static class Analysis {
        /** 知识点 */
        private String knowledge;
        /** 错误类型 */
        private String errorType;
        /** 错误根源 */
        private String errorRootCause;
        /** 解题步骤（已由 JSON 字符串解析为数组） */
        private List<String> solveSteps;
        /** 易错提醒 */
        private String tip;
        /** 使用的AI模型 */
        private String modelUsed;
    }
}
