package com.errorbook.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 错题分析结果 VO（返回新创建的 questionId）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AnalyzeResultVO {

    /** 新建错题ID */
    private Long questionId;
}
