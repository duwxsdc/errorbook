package com.errorbook.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 批量删除错题请求 DTO
 */
@Data
public class BatchDeleteRequest {

    /** 待删除错题ID列表 */
    @NotEmpty(message = "ids 不能为空")
    private List<Long> ids;
}
