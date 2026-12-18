package com.scriptwander.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 上下架状态切换（作品 / 点位：1 上架 / 0 下架）
 */
@Data
public class ToggleStatusRequest {

    @NotNull(message = "状态不能为空")
    private Integer status;
}
