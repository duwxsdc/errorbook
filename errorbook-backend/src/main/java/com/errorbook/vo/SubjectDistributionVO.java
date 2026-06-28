package com.errorbook.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 学科分布 VO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SubjectDistributionVO {

    /** 学科名称 */
    private String name;

    /** 错题数 */
    private Long count;
}
