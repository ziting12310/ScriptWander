package com.scriptwander.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 路线成员站点入参
 */
@Data
public class RouteStopRequest {

    @NotNull(message = "点位不能为空")
    private Long locationId;

    @NotNull(message = "站点顺序不能为空")
    @Min(value = 1, message = "站点顺序从 1 开始")
    private Integer order;

    @Size(max = 255, message = "站点备注不能超过 255 字")
    private String note;
}
