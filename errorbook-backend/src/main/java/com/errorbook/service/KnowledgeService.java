package com.errorbook.service;

import com.errorbook.entity.KnowledgeDict;

import java.util.List;

/**
 * 知识点字典服务接口
 * <p>提供知识点列表查询与合法性校验，结果缓存到 Redis。</p>
 */
public interface KnowledgeService {

    /**
     * 加载全部知识点字典
     */
    List<KnowledgeDict> listAll();

    /**
     * 按学科加载知识点字典
     *
     * @param subject 学科（语文/数学/英语/科学）
     * @return 知识点列表
     */
    List<KnowledgeDict> listBySubject(String subject);

    /**
     * 校验知识点是否在字典内
     *
     * @param knowledge 知识点名称
     * @param subject   学科
     * @return true 合法 / false 不在字典
     */
    boolean isValid(String knowledge, String subject);
}
