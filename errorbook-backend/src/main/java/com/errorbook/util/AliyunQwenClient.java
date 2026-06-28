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
 * 阿里云百炼主力解析客户端
 * <p>作为主力模型，优先调用进行错题解析；京东云 DeepSeek 作为降级备用。</p>
 * <p>复用与 JD 相同的小学专用 system prompt 约束。</p>
 */
@Slf4j
@Component
public class AliyunQwenClient {

    @Value("${ai.aliyun-bailian.ocr-base-url}")
    private String baseUrl;

    @Value("${ai.aliyun-bailian.api-key}")
    private String apiKey;

    @Value("${ai.aliyun-bailian.backup-text-model}")
    private String model;

    @Value("${ai.aliyun-bailian.timeout-ms:30000}")
    private int timeoutMs;

    private final RestClient.Builder restClientBuilder;
    private RestClient client;

    public AliyunQwenClient(RestClient.Builder restClientBuilder) {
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
        log.info("[{}] AliyunQwenClient 初始化完成: model={}, baseUrl={}", RequestContext.REQUEST_ID.orElse("startup"), model, baseUrl);
    }

    /**
     * 调用 qwen3.7-plus-latest 解析错题（降级兜底，默认不返回思考过程）
     *
     * @param ocrText OCR 识别的题干文本
     * @param subject 学科
     * @return AI 返回的 JSON 字符串内容
     */
    public String analyze(String ocrText, String subject) {
        return analyze(ocrText, subject, false);
    }

    /**
     * 调用 qwen3.7-plus-latest 解析错题（二期新增 withThought 入参）
     *
     * @param ocrText    OCR 识别的题干文本
     * @param subject    学科
     * @param withThought 是否要求 AI 返回思考过程 thought_process 字段
     * @return AI 返回的 JSON 字符串内容
     */
    public String analyze(String ocrText, String subject, boolean withThought) {
        JSONObject sysMsg = new JSONObject();
        sysMsg.put("role", "system");
        sysMsg.put("content", withThought
                ? JdDeepSeekClient.SYSTEM_PROMPT + JdDeepSeekClient.THOUGHT_PROMPT_SUFFIX
                : JdDeepSeekClient.SYSTEM_PROMPT);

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

    private String callChatApi(String requestBody) {
        long start = System.currentTimeMillis();
        try {
            String resp = client.post()
                    .uri("/chat/completions")
                    .body(requestBody)
                    .retrieve()
                    .body(String.class);
            log.info("[{}] AliyunQwen 调用耗时 {}ms", RequestContext.REQUEST_ID.orElse("unknown"), System.currentTimeMillis() - start);
            return extractContent(resp);
        } catch (Exception e) {
            log.error("[{}] AliyunQwen 调用失败: {}", RequestContext.REQUEST_ID.orElse("unknown"), e.getMessage());
            throw new RuntimeException("Aliyun Qwen 调用失败: " + e.getMessage(), e);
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
        return AiModelConstant.QWEN_PLUS;
    }

    /**
     * 获取模型中文名称（二期新增，前端详情页角落标注展示用）
     */
    public String getModelDisplayName() {
        return AiModelConstant.DISPLAY_ALIYUN_QWEN;
    }
}
