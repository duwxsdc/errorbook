package com.errorbook.util;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import com.errorbook.constant.AiModelConstant;
import com.errorbook.context.RequestContext;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * 京东 Coding Plan DeepSeek-V3.2 主力解析客户端
 * <p>OpenAI 兼容接口，传入 OCR 题干 + 学科，由 system prompt 约束输出纯 JSON 分析结果。</p>
 * <p>失败时由 AiAnalysisService 降级到 AliyunQwenClient。</p>
 */
@Slf4j
@Component
public class JdDeepSeekClient {

    /** 小学专用 system prompt 约束（写死常量，禁止超纲、跳步、非JSON输出） */
    public static final String SYSTEM_PROMPT = """
            你是一位资深的小学教育专家，专门为人教版小学1-6年级学生解析错题。请严格遵循以下规则：
            1. 严格遵循人教版小学1-6年级课标，语言简单易懂，禁止超纲、奥数拓展。
            2. 数学步骤拆分至最小计算单元，禁止跳步。
            3. 仅输出纯JSON字符串，无任何前言、后缀、Markdown、解释文字。
            4. JSON固定字段格式：{"knowledge":"知识点名称","error_type":"错误类型(粗心计算/概念不清/审题失误/思路缺失)","error_root_cause":"错误根源","solve_steps":["步骤1","步骤2"],"tip":"易错提醒"}
            """;

    @Value("${ai.jd-coding.base-url}")
    private String baseUrl;

    @Value("${ai.jd-coding.api-key}")
    private String apiKey;

    @Value("${ai.jd-coding.main-model}")
    private String model;

    @Value("${ai.jd-coding.timeout-ms:30000}")
    private int timeoutMs;

    private final RestClient.Builder restClientBuilder;
    private RestClient client;

    public JdDeepSeekClient(RestClient.Builder restClientBuilder) {
        this.restClientBuilder = restClientBuilder;
    }

    @PostConstruct
    public void init() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(timeoutMs);
        factory.setReadTimeout(timeoutMs);
        this.client = restClientBuilder
                .requestFactory(factory)
                .baseUrl(baseUrl)
                .defaultHeader("Authorization", "Bearer " + apiKey)
                .defaultHeader("Content-Type", "application/json")
                .build();
        log.info("[{}] JdDeepSeekClient 初始化完成: model={}, baseUrl={}", RequestContext.REQUEST_ID.orElse("startup"), model, baseUrl);
    }

    /**
     * 调用 DeepSeek-V3.2 解析错题
     *
     * @param ocrText OCR 识别的题干文本
     * @param subject 学科
     * @return AI 返回的 JSON 字符串内容（未解析，由 service 校验）
     */
    public String analyze(String ocrText, String subject) {
        JSONObject sysMsg = new JSONObject();
        sysMsg.put("role", "system");
        sysMsg.put("content", SYSTEM_PROMPT);

        JSONObject userMsg = new JSONObject();
        userMsg.put("role", "user");
        userMsg.put("content", "学科: " + subject + "\n题干: " + (ocrText == null ? "" : ocrText));

        JSONArray messages = new JSONArray();
        messages.add(sysMsg);
        messages.add(userMsg);

        JSONObject body = new JSONObject();
        body.put("model", model);
        body.put("messages", messages);

        return callChatApi(body.toJSONString());
    }

    /**
     * 调用 chat/completions 并提取 content
     */
    private String callChatApi(String requestBody) {
        long start = System.currentTimeMillis();
        try {
            String resp = client.post()
                    .uri("/chat/completions")
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);
            log.info("[{}] JdDeepSeek 调用耗时 {}ms", RequestContext.REQUEST_ID.orElse("unknown"), System.currentTimeMillis() - start);
            return extractContent(resp);
        } catch (Exception e) {
            log.error("[{}] JdDeepSeek 调用失败: {}", RequestContext.REQUEST_ID.orElse("unknown"), e.getMessage());
            throw new RuntimeException("JD DeepSeek 调用失败: " + e.getMessage(), e);
        }
    }

    private String extractContent(String resp) {
        if (resp == null || resp.isBlank()) {
            return "";
        }
        JSONObject obj = JSON.parseObject(resp);
        JSONArray choices = obj.getJSONArray("choices");
        if (choices == null || choices.isEmpty()) {
            return "";
        }
        JSONObject message = choices.getJSONObject(0).getJSONObject("message");
        return message == null ? "" : message.getString("content");
    }

    public String getModel() {
        return AiModelConstant.DEEPSEEK_V3_2;
    }
}
