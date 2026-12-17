package com.scriptwander.exception;

import com.scriptwander.common.ResultCode;
import lombok.Getter;

/**
 * 业务异常：携带业务码与可选数据（如疑似重复列表、幂等首次结果）
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ResultCode resultCode;

    private final Object data;

    public BusinessException(ResultCode resultCode) {
        this(resultCode, resultCode.getMessage(), null);
    }

    public BusinessException(ResultCode resultCode, String message) {
        this(resultCode, message, null);
    }

    public BusinessException(ResultCode resultCode, String message, Object data) {
        super(message);
        this.resultCode = resultCode;
        this.data = data;
    }
}
