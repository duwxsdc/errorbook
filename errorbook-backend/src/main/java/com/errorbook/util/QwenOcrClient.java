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

import java.util.Base64;

/**
 * 阿里云百炼 OCR 客户端（qwen-vl-ocr，唯一 OCR 模型，不可替换）
 * <p>调用 OpenAI 兼容接口 /chat/completions，传入图片URL或 base64 data URI，
 * 返回识别出的题干文本（含 LaTeX 公式）。</p>
 * <p>HTTP 阻塞调用运行在虚拟线程上（请求线程为虚拟线程），不占用平台线程。</p>
 */
@Slf4j
@Component
public class QwenOcrClient {

    @Value("${ai.aliyun-bailian.ocr-base-url}")
    private String baseUrl;

    @Value("${ai.aliyun-bailian.api-key}")
    private String apiKey;

    @Value("${ai.aliyun-bailian.ocr-model}")
    private String model;

    @Value("${ai.aliyun-bailian.timeout-ms:30000}")
    private int timeoutMs;

    private final RestClient.Builder restClientBuilder;
    private RestClient client;

    public QwenOcrClient(RestClient.Builder restClientBuilder) {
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
        log.info("[{}] QwenOcrClient 初始化完成: model={}, baseUrl={}", RequestContext.REQUEST_ID.orElse("startup"), model, baseUrl);
    }

    /**
     * 识别图片（传入 URL 或 data URI）
     *
     * @param imageUrl 图片URL或 data:image/...;base64,... 格式
     * @return OCR 识别文本；失败抛 RuntimeException
     */
    public String recognize(String imageUrl) {
        JSONArray content = new JSONArray();
        JSONObject textPart = new JSONObject();
        textPart.put("type", "text");
        textPart.put("text", "识别图片中所有文字和数学公式，保留LaTeX");
        content.add(textPart);
        JSONObject imgPart = new JSONObject();
        imgPart.put("type", "image_url");
        JSONObject imgUrl = new JSONObject();
        imgUrl.put("url", imageUrl);
        imgPart.put("image_url", imgUrl);
        content.add(imgPart);

        JSONObject userMsg = new JSONObject();
        userMsg.put("role", "user");
        userMsg.put("content", content);

        JSONArray messages = new JSONArray();
        messages.add(userMsg);

        JSONObject body = new JSONObject();
        body.put("model", model);
        body.put("messages", messages);

        return callOcrApi(body.toJSONString());
    }

    /**
     * 识别图片字节（自动构建 base64 data URI）
     *
     * @param imageBytes 图片字节
     * @param contentType 内容类型（如 image/jpeg）
     * @return OCR 识别文本
     */
    public String recognize(byte[] imageBytes, String contentType) {
        String ct = (contentType == null || contentType.isBlank()) ? "image/jpeg" : contentType;
        String dataUri = "data:" + ct + ";base64," + Base64.getEncoder().encodeToString(imageBytes);
        return recognize(dataUri);
    }

    /**
     * 调用 OCR 接口并提取 content
     * <p>用 byte[] 接收响应体再转 String，兼容 qwen-vl-ocr 返回 application/json
     * 与 qwen3.5-ocr 返回 application/octet-stream 两种 content-type。</p>
     */
    private String callOcrApi(String requestBody) {
        long start = System.currentTimeMillis();
        try {
            byte[] respBytes = client.post()
                    .uri("/chat/completions")
                    .body(requestBody)
                    .retrieve()
                    .body(byte[].class);
            String resp = respBytes == null ? "" : new String(respBytes, java.nio.charset.StandardCharsets.UTF_8);
            log.info("[{}] QwenOcr 调用耗时 {}ms", RequestContext.REQUEST_ID.orElse("unknown"), System.currentTimeMillis() - start);
            return extractContent(resp);
        } catch (Exception e) {
            log.error("[{}] QwenOcr 调用失败: {}", RequestContext.REQUEST_ID.orElse("unknown"), e.getMessage());
            throw new RuntimeException("OCR 调用失败: " + e.getMessage(), e);
        }
    }

    /**
     * 从 OpenAI 兼容响应中提取 choices[0].message.content
     */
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
        if (message == null) {
            return "";
        }
        return message.getString("content");
    }

    public String getModel() {
        return AiModelConstant.QWEN_VL_OCR;
    }
}
