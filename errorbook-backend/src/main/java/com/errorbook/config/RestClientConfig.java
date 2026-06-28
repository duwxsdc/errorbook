package com.errorbook.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Scope;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * RestClient 配置类
 * <p>提供 prototype 作用域的 RestClient.Builder，供各 AI 客户端（QwenOcrClient / JdDeepSeekClient / AliyunQwenClient）
 * 各自注入并按需定制 baseUrl / header / 超时。</p>
 * <p>统一使用 Spring6 RestClient，禁用 OkHttp / RestTemplate。</p>
 */
@Configuration
public class RestClientConfig {

    /**
     * prototype 作用域：每次注入得到独立 Builder，避免多 AI 客户端共享同一 Builder 造成 baseUrl 互相覆盖
     */
    @Bean
    @Scope("prototype")
    public RestClient.Builder restClientBuilder() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        // 默认连接 10s / 读取 30s，AI 客户端可在 init 中按自身 timeout-ms 覆盖
        factory.setConnectTimeout(10_000);
        factory.setReadTimeout(30_000);
        return RestClient.builder().requestFactory(factory);
    }
}
