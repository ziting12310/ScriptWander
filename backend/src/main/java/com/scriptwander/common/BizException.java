package com.scriptwander.common;

import org.springframework.http.HttpStatus;

/**
 * 业务异常，携带业务码与 HTTP 状态码
 */
public class BizException extends RuntimeException {

    private final int code;
    private final HttpStatus status;
    private final Object data;

    public BizException(int code, String message, HttpStatus status) {
        this(code, message, status, null);
    }

    public BizException(int code, String message, HttpStatus status, Object data) {
        super(message);
        this.code = code;
        this.status = status;
        this.data = data;
    }

    public static BizException badRequest(String message) {
        return new BizException(1001, message, HttpStatus.BAD_REQUEST);
    }

    public static BizException unauthorized(String message) {
        return new BizException(2001, message, HttpStatus.UNAUTHORIZED);
    }

    public static BizException forbidden(String message) {
        return new BizException(2002, message, HttpStatus.FORBIDDEN);
    }

    public static BizException notFound(String message) {
        return new BizException(4001, message, HttpStatus.NOT_FOUND);
    }

    public static BizException conflict(String message) {
        return new BizException(4002, message, HttpStatus.CONFLICT);
    }

    public static BizException unprocessable(String message) {
        return new BizException(3001, message, HttpStatus.UNPROCESSABLE_ENTITY);
    }

    /**
     * 需要随错误一起返回数据体的场景（如疑似重复点位返回 similar 列表）
     */
    public static BizException unprocessable(String message, Object data) {
        return new BizException(3001, message, HttpStatus.UNPROCESSABLE_ENTITY, data);
    }

    public static BizException tooManyRequests(String message) {
        return new BizException(4029, message, HttpStatus.TOO_MANY_REQUESTS);
    }

    public int getCode() {
        return code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public Object getData() {
        return data;
    }
}
