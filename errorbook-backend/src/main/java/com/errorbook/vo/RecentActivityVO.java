package com.errorbook.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 最近活动 VO（首页最近 3 条）
 */
@Data
public class RecentActivityVO {

    private Long id;

    /** 标题 */
    private String title;

    /** 学科 */
    private String subject;

    /** 状态码（前端用于熟练度标签） */
    private String statusCode;

    /** 标签（如：新增错题、已掌握、加入复习） */
    private String tag;

    /** 标签颜色 */
    private String color;

    /** 创建时间（完整时间戳） */
    private LocalDateTime createTime;
}
