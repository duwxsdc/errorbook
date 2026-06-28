package com.errorbook.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 薄弱知识点 VO（按知识点聚合 TOP10）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class WeakPointVO {

    /** 知识点名称 */
    private String name;

    /** 出错次数 */
    private Long count;

    /** 学科 */
    private String subject;
}
