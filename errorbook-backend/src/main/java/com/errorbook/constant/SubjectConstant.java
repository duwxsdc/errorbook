package com.errorbook.constant;

/**
 * 学科常量
 * <p>对应小学四学科：语文 / 数学 / 英语 / 科学。</p>
 */
public final class SubjectConstant {

    public static final String MATH = "数学";
    public static final String CHINESE = "语文";
    public static final String ENGLISH = "英语";
    public static final String SCIENCE = "科学";

    /** 全部学科（用于多维度统计并行查询） */
    public static final String[] ALL = {MATH, CHINESE, ENGLISH, SCIENCE};

    private SubjectConstant() {
    }
}
