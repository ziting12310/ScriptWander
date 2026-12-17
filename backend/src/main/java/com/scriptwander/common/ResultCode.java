package com.scriptwander.common;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * 业务码与 HTTP 状态码，依据 docs/02-design/api-spec.md 1.3
 */
@Getter
public enum ResultCode {

    SUCCESS(0, HttpStatus.OK, "ok"),
    PARAM_INVALID(1001, HttpStatus.BAD_REQUEST, "参数校验失败"),
    FILE_TOO_LARGE(1002, HttpStatus.PAYLOAD_TOO_LARGE, "文件过大"),
    UNAUTHORIZED(2001, HttpStatus.UNAUTHORIZED, "未登录或登录已失效"),
    FORBIDDEN(2002, HttpStatus.FORBIDDEN, "无权限访问"),
    BUSINESS_REJECT(3001, HttpStatus.UNPROCESSABLE_ENTITY, "业务规则不通过"),
    TOO_MANY_REQUESTS(3002, HttpStatus.TOO_MANY_REQUESTS, "请求过于频繁"),
    NOT_FOUND(4001, HttpStatus.NOT_FOUND, "资源不存在"),
    STATUS_CONFLICT(4002, HttpStatus.CONFLICT, "状态冲突"),
    IDEMPOTENT_DUPLICATE(4003, HttpStatus.CONFLICT, "重复提交"),
    METHOD_NOT_ALLOWED(4004, HttpStatus.METHOD_NOT_ALLOWED, "请求方法不支持"),
    UNSUPPORTED_MEDIA_TYPE(4005, HttpStatus.UNSUPPORTED_MEDIA_TYPE, "不支持的媒体类型"),
    SERVER_ERROR(9001, HttpStatus.INTERNAL_SERVER_ERROR, "服务端异常");

    private final int code;

    private final HttpStatus httpStatus;

    private final String message;

    ResultCode(int code, HttpStatus httpStatus, String message) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.message = message;
    }
}
