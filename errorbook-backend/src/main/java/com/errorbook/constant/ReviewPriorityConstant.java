package com.errorbook.constant;

/**
 * 复习优先级常量
 * <p>对应 review_task.priority：反复错题 100 > 未掌握新错题 70 > 普通 50。</p>
 */
public final class ReviewPriorityConstant {

    /** 反复错题最高优先级 */
    public static final int REPEAT = 100;
    /** 未掌握新错题（首次复习） */
    public static final int NEW_UNMASTERED = 70;
    /** 普通优先级 */
    public static final int NORMAL = 50;

    private ReviewPriorityConstant() {
    }
}
