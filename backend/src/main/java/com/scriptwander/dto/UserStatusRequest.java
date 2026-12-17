package com.scriptwander.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 用户状态变更（0 封禁 / 1 正常）
 */
@Data
public class UserStatusRequest {

    @NotNull(message = "状态不能为空")
    private Integer status;
}
