package com.scriptwander.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 路线状态变更（官方：2 发布 / 5 下架）
 */
@Data
public class RouteStatusRequest {

    @NotNull(message = "状态不能为空")
    private Integer status;
}
