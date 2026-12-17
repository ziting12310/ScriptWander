package com.scriptwander.common;

import lombok.Data;

/**
 * 统一响应信封 { code, message, data }
 */
@Data
public class Result<T> {

    private int code;

    private String message;

    private T data;

    public static <T> Result<T> ok() {
        return ok(null);
    }

    public static <T> Result<T> ok(T data) {
        Result<T> result = new Result<>();
        result.code = ResultCode.SUCCESS.getCode();
        result.message = ResultCode.SUCCESS.getMessage();
        result.data = data;
        return result;
    }

    public static <T> Result<T> fail(ResultCode resultCode) {
        return fail(resultCode, resultCode.getMessage());
    }

    public static <T> Result<T> fail(ResultCode resultCode, String message) {
        Result<T> result = new Result<>();
        result.code = resultCode.getCode();
        result.message = message;
        return result;
    }

    public static <T> Result<T> fail(ResultCode resultCode, String message, T data) {
        Result<T> result = fail(resultCode, message);
        result.data = data;
        return result;
    }
}
