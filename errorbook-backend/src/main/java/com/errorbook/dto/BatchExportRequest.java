package com.errorbook.dto;

import jakarta.validation.constraints.NotEmpty;
import lombok.Data;

import java.util.List;

/**
 * 批量导出 PDF 请求 DTO
 */
@Data
public class BatchExportRequest {

    /** 待导出错题ID列表 */
    @NotEmpty(message = "ids 不能为空")
    private List<Long> ids;
}
