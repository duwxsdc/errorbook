package com.errorbook.dto;

import lombok.Data;

import java.util.List;

/**
 * 批量导出 PDF 请求 DTO
 */
@Data
public class BatchExportRequest {

    /** 待导出错题ID列表 */
    private List<Long> ids;
}
