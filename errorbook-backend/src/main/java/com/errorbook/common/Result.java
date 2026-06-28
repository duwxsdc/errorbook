package com.errorbook.common;

import com.errorbook.context.RequestContext;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 统一返回体 Result&lt;T&gt;
 * <p>所有接口统一返回 {code, message, data, requestId} 结构。
 * code=200 成功，code=500 失败（HTTP 状态码保持 200，由 body.code 区分）。</p>
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Result<T> {

    /** 200 成功 / 500 失败 */
    private int code;

    /** 提示信息 */
    private String message;

    /** 业务数据 */
    private T data;

    /** 请求ID，从 RequestContext（ScopedValue）取，便于前后端联调定位 */
    private String requestId;

    /**
     * 成功返回
     */
    public static <T> Result<T> ok(T data) {
        return Result.<T>builder()
                .code(200)
                .message("success")
                .data(data)
                .requestId(currentRequestId())
                .build();
    }

    /**
     * 成功返回（自定义消息）
     */
    public static <T> Result<T> ok(T data, String message) {
        return Result.<T>builder()
                .code(200)
                .message(message)
                .data(data)
                .requestId(currentRequestId())
                .build();
    }

    /**
     * 失败返回
     */
    public static <T> Result<T> fail(String message) {
        return Result.<T>builder()
                .code(500)
                .message(message)
                .data(null)
                .requestId(currentRequestId())
                .build();
    }

    /**
     * 失败返回（自定义 code）
     */
    public static <T> Result<T> fail(int code, String message) {
        return Result.<T>builder()
                .code(code)
                .message(message)
                .data(null)
                .requestId(currentRequestId())
                .build();
    }

    /**
     * 安全获取当前 requestId（ScopedValue 未绑定时回退 unknown）
     */
    private static String currentRequestId() {
        return RequestContext.REQUEST_ID.orElse("unknown");
    }
}
