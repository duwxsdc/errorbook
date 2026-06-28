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
 * 复习任务实体
 * <p>艾宾浩斯复习曲线：1/3/7 天递进，关联一道错题。</p>
 */
@Data
@TableName("review_task")
public class ReviewTask {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联错题ID */
    private Long questionId;

    /** 学生ID（一期默认 1） */
    private Long userId;

    /** 本次应复习日期 */
    private LocalDate reviewDate;

    /** 已复习轮次 */
    private Integer reviewCount;

    /** 下次复习日期 */
    private LocalDate nextReviewDate;

    /** 优先级: 反复错题100>未掌握新错题70>普通50 */
    private Integer priority;

    /** 上次标记: UNDERSTOOD/STILL_NOT */
    private String lastResult;

    /** 状态: PENDING/DONE */
    private String status;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updateTime;

    @TableLogic
    private Integer deleted;
}
