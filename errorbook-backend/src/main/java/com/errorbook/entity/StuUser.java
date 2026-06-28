package com.errorbook.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学生用户实体（一期单用户：id=1, name=小明, grade=三年级）
 */
@Data
@TableName("stu_user")
public class StuUser {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 学生姓名 */
    private String name;

    /** 年级 */
    private String grade;

    /** 头像URL */
    private String avatarUrl;

    /** 用户个性化配置JSON：名言设置、AI思考开关等（ StuUserConfig 解析） */
    private String userConfig;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    /** 逻辑删除：0 未删 / 1 已删 */
    @TableLogic
    private Integer deleted;
}
