package com.errorbook.dto;

import com.errorbook.storage.CropArea;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 错题分析请求 DTO
 * <p>上传图片后调用 /questions/analyze 触发 OCR + AI 解析。</p>
 * <p>二期新增：cropArea 裁剪区域，仅裁剪区域送入 OCR，原始图片保留存档。</p>
 * <p>四期新增：userOcrText 用户编辑的 OCR 文本，用于 OCR 确认环节。</p>
 */
@Data
public class AnalyzeRequest {

    /** 存储返回的 fileKey（原始完整图片） */
    @NotBlank(message = "fileKey 不能为空")
    private String fileKey;

    /** 学科：语文/数学/英语/科学 */
    @NotBlank(message = "学科不能为空")
    private String subject;

    /** 场景：日常作业/单元试卷/随堂练习 */
    private String scenario;

    /** 裁剪区域（二期新增，null 表示不裁剪，整图送 OCR） */
    private CropArea cropArea;

    /** 是否显示思考过程（从个人空间设置传递） */
    private Boolean withThoughtProcess = false;

    /** 用户编辑的 OCR 文本（四期新增，用于 OCR 确认环节） */
    private String userOcrText;
}
