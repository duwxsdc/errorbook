package com.errorbook.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 错题实体
 * <p>核心业务表，记录学生一道错题及其 OCR 文本、学科、状态等。</p>
 * <p>注意：解题步骤 solve_steps 不在此表，存于 ErrorAiAnalysis。</p>
 */
@Data
@TableName("error_question")
public class ErrorQuestion {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 学生ID（一期默认 1） */
    private Long userId;

    /** 存储文件标识(本地相对路径/MinIO objectKey) */
    private String fileKey;

    /** 可访问URL(冗余,便于前端直显) */
    private String imageUrl;

    /** OCR识别题干文本 */
    private String ocrText;

    /** 错题标题(从内容提取或AI生成) */
    private String title;

    /** 学科: 语文/数学/英语/科学 */
    private String subject;

    /** 年级（创建时从用户配置继承） */
    private String grade;

    /** 场景: 日常作业/单元试卷/随堂练习 */
    private String scenario;

    /** 错误类型(粗心计算/概念不清/审题失误/思路缺失) */
    private String errorType;

    /** 状态码: UNMASTERED/REVIEWING/MASTERED/REPEAT */
    private String statusCode;

    /** 备注 */
    private String remark;

    /** 错题发生日期 */
    private LocalDate errorTime;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;

    /** 是否归档：0未归档 / 1已归档（归档后禁止删除，需先取消归档） */
    private Integer archived;
}
