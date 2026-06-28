package com.errorbook.dto;

import lombok.Data;

/**
 * 更新错题备注请求 DTO
 */
@Data
public class UpdateRemarkRequest {

    /** 备注（允许空字符串清空） */
    private String remark;
}
