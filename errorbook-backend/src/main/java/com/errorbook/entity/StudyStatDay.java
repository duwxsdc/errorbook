package com.errorbook.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 每日学习统计实体
 * <p>按 (user_id, stat_date) 唯一，记录当日新增/已掌握/复习数。</p>
 */
@Data
@TableName("study_stat_day")
public class StudyStatDay {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 学生ID（一期默认 1） */
    private Long userId;

    /** 统计日期 */
    private LocalDate statDate;

    /** 当日新增错题 */
    private Integer newCount;

    /** 当日已掌握 */
    private Integer masteredCount;

    /** 当日复习数 */
    private Integer reviewCount;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
