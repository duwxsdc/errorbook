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

    /** 错误根源 */
    private String errorRootCause;

    /** 解题步骤JSON数组（存 JSON 字符串） */
    private String solveSteps;

    /** 易错提醒 */
    private String tip;

    /** 使用的AI模型 */
    private String modelUsed;

    /** OCR原始返回 */
    private String ocrRaw;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
