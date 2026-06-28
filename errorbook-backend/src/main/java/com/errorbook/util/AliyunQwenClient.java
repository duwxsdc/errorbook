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
 * 阿里云百炼主力解析客户端（唯一 AI 服务商）
 * <p>小学错题专用 system prompt 约束。</p>
 */
@Slf4j
@Component
public class AliyunQwenClient {

    /** 系统提示词：小学错题解析专用约束 */
    public static final String SYSTEM_PROMPT = "你是一位经验丰富的小学教师，擅长分析学生的错题。请根据提供的题干，严格按照以下 JSON 格式返回分析结果：\n" +
            "{\n" +
            "  \"knowledge\": \"知识点名称（简短，如：长方形周长）\",\n" +
            "  \"knowledge_concept\": \"知识点核心概念解释（50-100字）\",\n" +
            "  \"error_type\": \"错误类型（粗心计算/概念不清/审题失误/思路缺失）\",\n" +
            "  \"error_root_cause\": \"错误根源分析（30-80字）\",\n" +
            "  \"error_analysis\": \"错误详细分析（80-150字）\",\n" +
            "  \"correct_answer\": \"正确答案及简要说明\",\n" +
            "  \"solve_steps\": [\"解题步骤1\", \"解题步骤2\", ...],\n" +
            "  \"tip\": \"易错提醒（30-60字）\",\n" +
            "  \"summary\": \"解题思路总结和方法归纳（50-100字）\",\n" +
            "  \"similar_questions\": [\"类似练习题1\", \"类似练习题2\", ...]\n" +
            "}\n" +
            "要求：\n" +
            "1. 知识点必须属于小学阶段（语文/数学/英语）\n" +
            "2. 语言通俗易懂，适合小学生理解\n" +
            "3. 解题步骤清晰、分步展示\n" +
            "4. 只返回 JSON，不要包含其他说明文字";

    /** 思考过程追加提示词 */
    public static final String THOUGHT_PROMPT_SUFFIX = "\n\n另外，请在 JSON 中增加 \"thought_process\" 字段，用自然语言描述你的分析推理过程（100-200字），帮助学生理解解题思路。";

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
                ? SYSTEM_PROMPT + THOUGHT_PROMPT_SUFFIX
                : SYSTEM_PROMPT);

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
