package com.errorbook.common;

import com.errorbook.context.RequestContext;
import jakarta.validation.ConstraintViolationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.NoHandlerFoundException;

import java.util.stream.Collectors;

/**
 * 全局异常处理器
 * <p>统一捕获各类异常并转为 Result.fail 返回前端，HTTP 状态码保持 200（由 body.code 区分）。</p>
 * <p>所有异常打印均携带 requestId，便于链路定位。</p>
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    private String rid() {
        return RequestContext.REQUEST_ID.orElse("unknown");
    }

    /**
     * 业务异常
     */
    @ExceptionHandler(BizException.class)
    public Result<Void> handleBiz(BizException e) {
        log.warn("[{}] 业务异常: {}", rid(), e.getMessage());
        return Result.fail(e.getCode(), e.getMessage());
    }

    /**
     * 参数校验异常（@RequestBody @Valid）
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public Result<Void> handleValid(MethodArgumentNotValidException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ":" + fe.getDefaultMessage())
                .collect(Collectors.joining("; "));
        log.warn("[{}] 参数校验失败: {}", rid(), msg);
        return Result.fail(400, msg);
    }

    /**
     * 参数绑定异常
     */
    @ExceptionHandler(BindException.class)
    public Result<Void> handleBind(BindException e) {
        String msg = e.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining("; "));
        log.warn("[{}] 参数绑定失败: {}", rid(), msg);
        return Result.fail(400, msg);
    }

    /**
     * 约束校验异常（@RequestParam @Validated）
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public Result<Void> handleConstraint(ConstraintViolationException e) {
        log.warn("[{}] 约束校验失败: {}", rid(), e.getMessage());
        return Result.fail(400, e.getMessage());
    }

    /**
     * 上传文件超限
     */
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Result<Void>> handleMaxUpload(MaxUploadSizeExceededException e) {
        log.warn("[{}] 上传文件超限: {}", rid(), e.getMessage());
        return ResponseEntity.status(HttpStatus.PAYLOAD_TOO_LARGE)
                .body(Result.fail(413, "上传文件超过限制(单文件20MB/总100MB)"));
    }

    /**
     * 上传请求格式异常（multipart 损坏或解析期 IO 错误，非超限）
     */
    @ExceptionHandler(MultipartException.class)
    public Result<Void> handleMultipart(MultipartException e) {
        log.warn("[{}] 上传请求格式异常: {}", rid(), e.getMessage());
        return Result.fail(400, "上传请求格式异常，请检查文件或网络后重试");
    }

    /**
     * 路由不存在（404）
     */
    @ExceptionHandler(NoHandlerFoundException.class)
    public Result<Void> handleNotFound(NoHandlerFoundException e) {
        log.warn("[{}] 路由不存在: {} {}", rid(), e.getHttpMethod(), e.getRequestURL());
        return Result.fail(404, "请求的资源不存在");
    }

    /**
     * 兜底异常
     */
    @ExceptionHandler(Exception.class)
    public Result<Void> handleAll(Exception e) {
        log.error("[{}] 系统异常: {}", rid(), e.getMessage(), e);
        return Result.fail("系统繁忙，请稍后重试");
    }
}
