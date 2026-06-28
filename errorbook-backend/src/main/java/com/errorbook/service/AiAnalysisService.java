package com.errorbook.service;

/**
 * AI 分析编排服务接口
 * <p>核心编排：StructuredTaskScope 并行执行 OCR + 知识点字典加载 → JD DeepSeek 解析 →
 * 校验知识点合法性 → 失败降级 Aliyun Qwen → 兜底 best-effort 接受 → 入库分析结果 + 创建复习任务。</p>
 */
public interface AiAnalysisService {

    /**
     * 对指定错题执行完整 AI 分析流程
     *
     * @param questionId 错题ID
     */
    void analyzeQuestion(Long questionId);
}
