package com.errorbook.constant;

/**
 * 错题状态常量
 * <p>对应 error_status 字典表四类状态码，全局统一引用，避免硬编码字符串。</p>
 */
public final class ErrorStatusConstant {

    /** 未掌握 */
    public static final String UNMASTERED = "UNMASTERED";
    /** 巩固中 */
    public static final String REVIEWING = "REVIEWING";
    /** 已精通 */
    public static final String MASTERED = "MASTERED";
    /** 反复错题 */
    public static final String REPEAT = "REPEAT";

    private ErrorStatusConstant() {
    }
}
