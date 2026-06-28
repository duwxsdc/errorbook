package com.errorbook.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 标记复习结果请求 DTO
 */
@Data
public class MarkReviewRequest {

    /** 复习结果：UNDERSTOOD 已掌握 / STILL_NOT 仍不会 */
    @NotBlank(message = "复习结果不能为空")
    private String result;
}
