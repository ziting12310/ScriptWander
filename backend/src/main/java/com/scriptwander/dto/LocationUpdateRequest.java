package com.scriptwander.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 管理端点位信息编辑入参
 */
@Data
public class LocationUpdateRequest {

    @NotBlank(message = "点位名称不能为空")
    @Size(max = 64, message = "点位名称不能超过 64 字")
    private String name;

    @NotNull(message = "纬度不能为空")
    @DecimalMin(value = "-90", message = "纬度范围应为 -90 ~ 90")
    @DecimalMax(value = "90", message = "纬度范围应为 -90 ~ 90")
    private BigDecimal latitude;

    @NotNull(message = "经度不能为空")
    @DecimalMin(value = "-180", message = "经度范围应为 -180 ~ 180")
    @DecimalMax(value = "180", message = "经度范围应为 -180 ~ 180")
    private BigDecimal longitude;

    @NotBlank(message = "书中依据不能为空")
    @Size(max = 500, message = "书中依据不能超过 500 字")
    private String reason;

    @Size(max = 2000, message = "描述不能超过 2000 字")
    private String description;

    @Size(max = 255, message = "封面地址不能超过 255 字")
    private String coverUrl;
}
