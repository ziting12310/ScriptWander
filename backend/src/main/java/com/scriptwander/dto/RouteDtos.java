package com.scriptwander.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public class RouteDtos {

    public record StopReq(
            @NotNull(message = "成员点位不能为空") Long locationId,
            Integer order,
            String note) {
    }

    public record RouteReq(
            @NotBlank(message = "路线名称不能为空") String name,
            @NotNull(message = "所属作品不能为空") Long workId,
            String summary,
            String coverUrl,
            List<StopReq> stops) {
    }
}
