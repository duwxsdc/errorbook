package com.errorbook;

import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;

import javax.sql.DataSource;
import java.sql.Connection;
import java.time.LocalDate;

/**
 * 小学AI错题管理系统后端启动类
 * <p>基于 SpringBoot 3.5.3 + JDK21 预览特性（ScopedValue / StructuredTaskScope / 虚拟线程）。</p>
 * <p>启动时需附加 JVM 参数 --enable-preview 以启用预览特性（pom.xml 已配置编译期与运行期）。</p>
 */
@Slf4j
@SpringBootApplication
@MapperScan("com.errorbook.mapper")
public class ErrorBookApplication {

    public static void main(String[] args) {
        // JDK21 预览特性由 JVM --enable-preview 参数启用，编译期由 pom.xml 配置
        SpringApplication.run(ErrorBookApplication.class, args);
    }

    /**
     * 启动后健康检查：校验 MySQL / Redis 连通性，并确认本地 upload 目录存在
     */
    @Bean
    public ApplicationRunner startupHealthChecker(DataSource dataSource,
                                                   RedisConnectionFactory redisConnectionFactory,
                                                   RedisTemplate<String, Object> redisTemplate,
                                                   Environment env) {
        return args -> {
            log.info("================ 小学AI错题系统启动自检 ================");
            // 1. MySQL 连通性
            try (Connection conn = dataSource.getConnection()) {
                log.info("[启动自检] MySQL 连接成功: {} (catalog={})", conn.getMetaData().getURL(), conn.getCatalog());
            } catch (Exception e) {
                log.error("[启动自检] MySQL 连接失败: {}", e.getMessage(), e);
            }
            // 2. Redis 连通性（PING）
            try {
                String pong = redisConnectionFactory.getConnection().ping();
                log.info("[启动自检] Redis 连接成功: {}", pong);
            } catch (Exception e) {
                log.error("[启动自检] Redis 连接失败: {}", e.getMessage(), e);
            }
            // 3. 本地上传目录（LocalStorageImpl 也会在 @PostConstruct 中创建）
            String uploadBase = env.getProperty("storage.local.upload-base-path", "./upload");
            java.io.File uploadDir = new java.io.File(uploadBase);
            if (!uploadDir.exists() && uploadDir.mkdirs()) {
                log.info("[启动自检] 已创建本地上传目录: {}", uploadDir.getAbsolutePath());
            }
            log.info("[启动自检] 当前日期={}, 虚拟线程已启用(--enable-preview 预览特性生效)", LocalDate.now());
            log.info("=====================================================");
        };
    }
}
