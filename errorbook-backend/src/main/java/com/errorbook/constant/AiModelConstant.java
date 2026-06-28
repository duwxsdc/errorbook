package com.errorbook.constant;

/**
 * AI 模型常量
 * <p>记录各 AI 平台模型标识，用于 error_ai_analysis.model_used 字段溯源。</p>
 */
public final class AiModelConstant {

    /** 阿里云百炼 OCR 模型（唯一 OCR 模型，不可替换） */
    public static final String QWEN_VL_OCR = "qwen-vl-ocr";
    /** 京东 Coding Plan DeepSeek-V3.2 降级备用解析模型 */
    public static final String DEEPSEEK_V3_2 = "DeepSeek-V3.2";
    /** 阿里云百炼主力文本解析模型 */
    public static final String QWEN_PLUS = "qwen3.7-plus-latest";

    /** 平台标识 */
    public static final String PLATFORM_JD = "jd-coding";
    public static final String PLATFORM_ALIYUN = "aliyun-bailian";

    /** 模型中文名称（前端详情页角落标注展示用，匹配原型文案） */
    public static final String DISPLAY_JD_DEEPSEEK = "京东 DeepSeek-V3.2";
    public static final String DISPLAY_ALIYUN_QWEN = "阿里云百炼";
    public static final String DISPLAY_FALLBACK = "兜底解析（双平台不可用）";

    private AiModelConstant() {
    }
}
