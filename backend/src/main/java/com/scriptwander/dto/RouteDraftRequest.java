package com.scriptwander.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;

/**
 * 路线草稿 / 官方路线保存入参
 */
@Data
public class RouteDraftRequest {

    @NotBlank(message = "路线名称不能为空")
    @Size(max = 128, message = "路线名称不能超过 128 字")
    private String name;

    @NotNull(message = "作品不能为空")
    private Long workId;

    @Size(max = 500, message = "路线简介不能超过 500 字")
    private String summary;

    @NotEmpty(message = "路线至少需要 1 个成员点位")
    @Valid
    private List<RouteStopRequest> stops;
}
