package com.errorbook.config;

import com.errorbook.context.RequestContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置类
 * <p>注册访问日志拦截器，在请求边界打印耗时与 requestId，便于链路追踪。</p>
 */
@Slf4j
@Configuration
public class WebConfig implements WebMvcConfigurer {

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 拦截所有 /api/** 与 /file/** 请求，记录访问日志
        registry.addInterceptor(new AccessLogInterceptor())
                .addPathPatterns("/api/**", "/file/**");
    }

    /**
     * 访问日志拦截器：在 RequestContext（ScopedValue）作用域内打印 requestId + 耗时
     */
    static class AccessLogInterceptor implements HandlerInterceptor {
        @Override
        public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
            request.setAttribute("startTime", System.currentTimeMillis());
            return true;
        }

        @Override
        public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
            Object st = request.getAttribute("startTime");
            long cost = st == null ? -1 : System.currentTimeMillis() - (Long) st;
            String requestId = RequestContext.REQUEST_ID.orElse("unknown");
            if (ex == null) {
                log.info("[{}] {} {} -> {} ({}ms)", requestId, request.getMethod(), request.getRequestURI(), response.getStatus(), cost);
            } else {
                log.warn("[{}] {} {} 异常 ({}ms): {}", requestId, request.getMethod(), request.getRequestURI(), cost, ex.toString());
            }
        }
    }
}
