package com.errorbook.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 错题详情 VO
 * <p>组装 error_question + error_ai_analysis + error_status 字典信息。</p>
 * <p>二期新增：archived 归档状态、createTime 完整时间、thoughtProcess 思考过程、modelDisplayName 模型中文名。</p>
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

    /** 是否归档：0未归档 / 1已归档（二期新增） */
    private Integer archived;

    /** 录入时间（完整 年-月-日 时:分:秒，二期新增） */
    private LocalDateTime createTime;

    /** AI 分析结果（无分析时为 null） */
    private Analysis analysis;

    /**
     * AI 分析结果内嵌结构（增强版：支持知识点概念、错误分析、举一反三、练习题推荐）
     */
    @Data
    public static class Analysis {
        /** 知识点 */
        private String knowledge;
        /** 知识点核心概念解释 */
        private String knowledgeConcept;
        /** 错误类型 */
        private String errorType;
        /** 错误根源 */
        private String errorRootCause;
        /** 错误详细分析 */
        private String errorAnalysis;
        /** 正确答案 */
        private String correctAnswer;
        /** 解题步骤（已由 JSON 字符串解析为数组） */
        private List<String> solveSteps;
        /** 易错提醒 */
        private String tip;
        /** 解题思路总结和方法归纳（举一反三指导） */
        private String summary;
        /** 类似练习题列表 */
        private List<SimilarQuestion> similarQuestions;
        /** AI 推理思考过程文本（开关开启时返回，二期新增） */
        private String thoughtProcess;
        /** 使用的AI模型（英文标识） */
        private String modelUsed;
        /** 当前使用AI模型中文名称（前端展示用，二期新增） */
        private String modelDisplayName;
    }

    /**
     * 类似练习题结构
     */
    @Data
    public static class SimilarQuestion {
        private String question;
        private String answer;
    }
}
