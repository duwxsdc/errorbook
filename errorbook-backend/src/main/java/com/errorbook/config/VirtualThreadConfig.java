package com.errorbook.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.AsyncTaskExecutor;
import org.springframework.core.task.SimpleAsyncTaskExecutor;

/**
 * 虚拟线程配置类
 * <p>HTTP 请求的虚拟线程由 spring.threads.virtual.enabled=true 自动启用（Tomcat 自动使用虚拟线程）。</p>
 * <p>此处额外提供一个基于虚拟线程的 AsyncTaskExecutor，供 @Async / 显式异步任务使用，
 * 全程禁用 ThreadPoolExecutor / Executors.newFixedThreadPool 等老式线程池。</p>
 */
@Configuration
public class VirtualThreadConfig {

    /**
     * 虚拟线程异步执行器：每个任务在独立虚拟线程上运行，不占用平台线程
     */
    @Bean("virtualThreadTaskExecutor")
    public AsyncTaskExecutor virtualThreadTaskExecutor() {
        SimpleAsyncTaskExecutor executor = new SimpleAsyncTaskExecutor("errorbook-vt-");
        // 关键：启用虚拟线程（JDK21）
        executor.setVirtualThreads(true);
        return executor;
    }
}
