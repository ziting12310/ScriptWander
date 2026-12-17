package com.scriptwander.exception;

import com.scriptwander.common.ResultCode;
import lombok.Getter;

/**
 * 业务异常：携带业务码，由全局异常处理转为统一响应
 */
@Getter
public class BusinessException extends RuntimeException {

    private final ResultCode resultCode;

    public BusinessException(ResultCode resultCode) {
        super(resultCode.getMessage());
        this.resultCode = resultCode;
    }

    public BusinessException(ResultCode resultCode, String message) {
        super(message);
        this.resultCode = resultCode;
    }
}
