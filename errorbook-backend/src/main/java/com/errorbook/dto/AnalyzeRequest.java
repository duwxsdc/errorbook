package com.errorbook.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 错题分析请求 DTO
 * <p>上传图片后调用 /questions/analyze 触发 OCR + AI 解析。</p>
 */
@Data
public class AnalyzeRequest {

    /** 存储返回的 fileKey */
    @NotBlank(message = "fileKey 不能为空")
    private String fileKey;

    /** 学科：语文/数学/英语/科学 */
    @NotBlank(message = "学科不能为空")
    private String subject;

    /** 场景：日常作业/单元试卷/随堂练习 */
    private String scenario;
}
