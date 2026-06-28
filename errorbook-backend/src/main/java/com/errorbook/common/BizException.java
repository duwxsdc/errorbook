package com.errorbook.common;

import lombok.Getter;

/**
 * 业务异常
 * <p>用于在 service 层主动抛出可预期的业务错误（如：错题不存在、AI解析失败、参数非法等），
 * 由 GlobalExceptionHandler 捕获后转为统一 Result.fail 返回前端。</p>
 */
@Getter
public class BizException extends RuntimeException {

    /** 错误码（默认 500） */
    private final int code;

    public BizException(String message) {
        super(message);
        this.code = 500;
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BizException(String message, Throwable cause) {
        super(message, cause);
        this.code = 500;
    }
}
