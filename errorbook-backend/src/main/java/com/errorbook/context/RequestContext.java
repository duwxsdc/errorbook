package com.errorbook.context;

/**
 * 请求上下文（JDK21 预览特性 ScopedValue）
 * <p>替代 ThreadLocal 在虚拟线程间传递 requestId / userId / tracePath，
 * ScopedValue 不可变且作用域受限，避免 ThreadLocal 在虚拟线程下的内存泄漏与继承问题。</p>
 * <p>需 JVM 参数 --enable-preview。</p>
 */
public final class RequestContext {

    /** 请求ID（贯穿整条链路，用于日志关联） */
    public static final ScopedValue<String> REQUEST_ID = ScopedValue.newInstance();

    /** 当前用户ID（一期单用户固定为 1，由 RequestContextFilter 绑定） */
    public static final ScopedValue<Long> USER_ID = ScopedValue.newInstance();

    /** 链路路径（如 upload→analyze→ocr→ai，便于追踪） */
    public static final ScopedValue<String> TRACE_PATH = ScopedValue.newInstance();

    private RequestContext() {
    }
}
