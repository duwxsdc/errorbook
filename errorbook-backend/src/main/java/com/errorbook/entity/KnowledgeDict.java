package com.errorbook.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 知识点字典实体
 * <p>按学科 / 年级 / 章节组织，用于 AI 解析时校验知识点合法性。</p>
 */
@Data
@TableName("knowledge_dict")
public class KnowledgeDict {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 学科 */
    private String subject;

    /** 知识点名称 */
    private String knowledgeName;

    /** 年级 */
    private String grade;

    /** 章节 */
    private String chapter;

    /** 父知识点ID，0 为顶级 */
    private Long parentId;
}
