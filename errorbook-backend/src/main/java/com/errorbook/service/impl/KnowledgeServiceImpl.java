package com.errorbook.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.errorbook.context.RequestContext;
import com.errorbook.entity.KnowledgeDict;
import com.errorbook.mapper.KnowledgeDictMapper;
import com.errorbook.service.KnowledgeService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * 知识点字典服务实现
 * <p>结果缓存到 Redis：全部列表缓存 1 小时，按学科列表缓存 1 小时。
 * 字典数据更新较少，采用懒加载 + 长 TTL 策略。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class KnowledgeServiceImpl implements KnowledgeService {

    private final KnowledgeDictMapper knowledgeMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    private static final String CACHE_KEY_ALL = "errorbook:knowledge:all";
    private static final String CACHE_KEY_SUBJECT_PREFIX = "errorbook:knowledge:subject:";
    private static final Duration CACHE_TTL = Duration.ofHours(1);

    @Override
    public List<KnowledgeDict> listAll() {
        try {
            Object cached = redisTemplate.opsForValue().get(CACHE_KEY_ALL);
            List<KnowledgeDict> result = castList(cached);
            if (result != null) {
                return result;
            }
        } catch (Exception e) {
            log.warn("[{}] Redis 缓存读取失败 all: {}", RequestContext.REQUEST_ID.orElse("unknown"), e.getMessage());
        }
        List<KnowledgeDict> all = knowledgeMapper.selectList(null);
        try {
            redisTemplate.opsForValue().set(CACHE_KEY_ALL, all, CACHE_TTL);
        } catch (Exception e) {
            log.warn("[{}] Redis 缓存写入失败 all: {}", RequestContext.REQUEST_ID.orElse("unknown"), e.getMessage());
        }
        return all;
    }

    @Override
    public List<KnowledgeDict> listBySubject(String subject) {
        if (subject == null || subject.isBlank()) {
            return listAll();
        }
        String key = CACHE_KEY_SUBJECT_PREFIX + subject;
        try {
            Object cached = redisTemplate.opsForValue().get(key);
            List<KnowledgeDict> result = castList(cached);
            if (result != null) {
                return result;
            }
        } catch (Exception e) {
            log.warn("[{}] Redis 缓存读取失败 {}: {}", RequestContext.REQUEST_ID.orElse("unknown"), subject, e.getMessage());
        }
        List<KnowledgeDict> list = knowledgeMapper.selectList(
                new LambdaQueryWrapper<KnowledgeDict>()
                        .eq(KnowledgeDict::getSubject, subject)
        );
        try {
            redisTemplate.opsForValue().set(key, list, CACHE_TTL);
        } catch (Exception e) {
            log.warn("[{}] Redis 缓存写入失败 {}: {}", RequestContext.REQUEST_ID.orElse("unknown"), subject, e.getMessage());
        }
        return list;
    }

    @Override
    public boolean isValid(String knowledge, String subject) {
        if (knowledge == null || knowledge.isBlank()) {
            return false;
        }
        List<KnowledgeDict> list = listBySubject(subject);
        if (list == null || list.isEmpty()) {
            return false;
        }
        String trimmed = knowledge.trim();
        for (KnowledgeDict k : list) {
            if (k != null && trimmed.equals(k.getKnowledgeName())) {
                return true;
            }
        }
        return false;
    }

    /**
     * 安全将缓存对象转为 List<KnowledgeDict>，类型不匹配返回 null
     */
    @SuppressWarnings("unchecked")
    private List<KnowledgeDict> castList(Object cached) {
        if (cached == null) {
            return null;
        }
        if (cached instanceof List<?> list) {
            if (list.isEmpty()) {
                return new ArrayList<>();
            }
            if (list.get(0) instanceof KnowledgeDict) {
                return (List<KnowledgeDict>) list;
            }
        }
        return null;
    }
}
