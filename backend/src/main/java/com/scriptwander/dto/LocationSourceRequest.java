package com.scriptwander.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 点位来源变更（1 用户投稿 / 2 官方点位）
 */
@Data
public class LocationSourceRequest {

    @NotNull(message = "来源类型不能为空")
    private Integer sourceType;
}
