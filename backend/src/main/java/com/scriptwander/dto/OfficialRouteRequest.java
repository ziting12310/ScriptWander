package com.scriptwander.dto;

import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 官方路线创建 / 编辑入参
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class OfficialRouteRequest extends RouteDraftRequest {

    @Size(max = 255, message = "封面地址不能超过 255 字")
    private String coverUrl;
}
