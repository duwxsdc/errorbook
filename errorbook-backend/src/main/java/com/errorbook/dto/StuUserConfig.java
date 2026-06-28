package com.errorbook.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * 学生用户个性化配置 DTO
 * <p>对应 stu_user.user_config JSON 字段，存储名言设置、AI思考开关等个性化配置。</p>
 * <p>二期新增，全局生效，前端 Pinia store 与 MySpaceController 共用此结构。</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StuUserConfig {

    /** 名言总开关：是否在页面展示名言 */
    private Boolean showMotto = true;

    /** 名言模式：随机(网络名人名言) / 自定义 */
    private String mottoMode = "随机";

    /** 自定义短句数组（最多3条） */
    private List<String> customMottos = new ArrayList<>();

    /** 名言字体大小：小字 / 适中 */
    private String mottoFontSize = "适中";

    /** 名言文字对齐：居左 / 居中 */
    private String mottoTextAlign = "居中";

    /** 爸爸提示字体大小：小 / 中 / 大 */
    private String dadTipFontSize = "中";

    /** AI思考过程全局总开关 */
    private Boolean showAiThought = false;

    /** OCR文本确认开关：是否需要在AI分析前由用户确认/编辑OCR识别结果 */
    private Boolean requireOcrConfirm = true;
}
