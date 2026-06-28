package com.errorbook.vo;

import lombok.Data;

/**
 * 我的空间页面 VO（二期新增）
 * <p>组装学生信息 + 错题统计 + 个性化配置，对应 MySpace.vue 页面。</p>
 */
@Data
public class MySpaceVO {

    /** 学生ID */
    private Long id;

    /** 学生姓名 */
    private String name;

    /** 年级 */
    private String grade;

    /** 头像URL */
    private String avatarUrl;

    /** 总错题数 */
    private Integer totalQuestions;

    /** 待复习数 */
    private Integer pendingReview;

    /** 已掌握数 */
    private Integer masteredCount;

    /** 个性化配置（名言 + AI思考开关） */
    private com.errorbook.dto.StuUserConfig userConfig;
}
