package com.errorbook.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 更新错题状态请求 DTO
 */
@Data
public class UpdateStatusRequest {

    /** 状态码：UNMASTERED/REVIEWING/MASTERED/REPEAT */
    @NotBlank(message = "状态码不能为空")
    private String statusCode;
}
