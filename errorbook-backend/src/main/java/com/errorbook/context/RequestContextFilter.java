package com.errorbook.context;

import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.UUID;

/**
 * 请求上下文过滤器
 * <p>在请求最外层用 ScopedValue.where(...).run(...) 绑定 requestId / userId，
 * 使整个调用链（含子虚拟线程、StructuredTaskScope 子任务）都能读取到上下文。</p>
 * <p>优先级最高，确保后续 Filter / 拦截器 / 控制器均在 ScopedValue 作用域内执行。</p>
 */
@Slf4j
@Component("errorbookTraceContextFilter")
@Order(Ordered.HIGHEST_PRECEDENCE)
public class RequestContextFilter implements Filter {

    /** 一期单用户固定 userId=1 */
    private static final Long PHASE1_USER_ID = 1L;

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        // 优先取上游传入的 X-Request-Id，否则生成 32 位无横线 UUID
        String requestId = request.getHeader("X-Request-Id");
        if (requestId == null || requestId.isBlank()) {
            requestId = UUID.randomUUID().toString().replace("-", "");
        }
        // 链路起点：upload / question / review / stats / file ...
        String tracePath = request.getMethod() + " " + request.getRequestURI();

        final String rid = requestId;
        final String tp = tracePath;
        // ScopedValue.where 链式绑定后在 run 内执行后续过滤链
        ScopedValue.where(RequestContext.REQUEST_ID, rid)
                .where(RequestContext.USER_ID, PHASE1_USER_ID)
                .where(RequestContext.TRACE_PATH, tp)
                .run(() -> {
                    try {
                        chain.doFilter(req, res);
                    } catch (IOException | ServletException e) {
                        throw new RuntimeException(e);
                    }
                });
    }
}
