package com.errorbook.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * AI 分析结果实体
 * <p>一道错题对应一条 AI 分析记录（知识点、错误根源、解题步骤JSON、易错提醒、使用模型）。</p>
 */
@Data
@TableName("error_ai_analysis")
public class ErrorAiAnalysis {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联错题ID */
    private Long questionId;

    /** 知识点名称 */
    private String knowledge;

    /** 知识点核心概念解释 */
    private String knowledgeConcept;

    /** 错误类型（粗心计算/概念不清/审题失误/思路缺失） */
    private String errorType;

    /** 错误根源 */
    private String errorRootCause;

    /** 错误详细分析 */
    private String errorAnalysis;

    /** 正确答案 */
    private String correctAnswer;

    /** 解题步骤JSON数组（存 JSON 字符串） */
    private String solveSteps;

    /** 易错提醒 */
    private String tip;

    /** 解题思路总结和方法归纳（举一反三指导） */
    private String summary;

    /** 类似练习题JSON数组 */
    private String similarQuestions;

    /** AI推理思考过程文本（开关开启时返回，前端"显示思考过程"区域展示） */
    private String thoughtProcess;

    /** 使用的AI模型（英文标识，如 DeepSeek-V3.2） */
    private String modelUsed;

    /** 当前使用AI模型中文名称（前端展示用，如"京东 DeepSeek-V3.2"） */
    private String modelDisplayName;

    /** OCR原始返回 */
    private String ocrRaw;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
