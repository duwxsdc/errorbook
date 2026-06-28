package com.errorbook.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 批量更新状态请求 DTO
 */
@Data
public class BatchStatusRequest {

    /** 错题ID列表 */
    @NotEmpty(message = "ids 不能为空")
    private List<Long> ids;

    /** 目标状态码 */
    @NotBlank(message = "状态码不能为空")
    private String statusCode;
}
