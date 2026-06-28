package com.errorbook.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 错题状态字典实体
 * <p>UNMASTERED 未掌握 / REVIEWING 巩固中 / MASTERED 已精通 / REPEAT 反复错题。</p>
 */
@Data
@TableName("error_status")
public class ErrorStatus {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 状态码 */
    private String statusCode;

    /** 状态名称 */
    private String statusName;

    /** 展示颜色 */
    private String color;

    /** 排序 */
    private Integer sort;
}
