package com.scriptwander.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class LocationDtos {

    public record LocationUpdateReq(
            @NotBlank(message = "点位名称不能为空") String name,
            @NotNull(message = "纬度不能为空") BigDecimal latitude,
            @NotNull(message = "经度不能为空") BigDecimal longitude,
            String description,
            String coverUrl) {
    }
}
