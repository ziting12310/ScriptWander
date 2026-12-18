package com.scriptwander.controller;

import com.scriptwander.common.PageResult;
import com.scriptwander.common.Result;
import com.scriptwander.dto.AdminLocationQuery;
import com.scriptwander.dto.LocationSourceRequest;
import com.scriptwander.dto.LocationUpdateRequest;
import com.scriptwander.dto.ToggleStatusRequest;
import com.scriptwander.service.LocationService;
import com.scriptwander.vo.AdminLocationVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 点位管理接口（管理员）
 */
@Tag(name = "点位管理")
@RestController
@RequestMapping("/admin/locations")
@RequiredArgsConstructor
public class AdminLocationController {

    private final LocationService locationService;

    @Operation(summary = "点位列表（含下架，支持关键字 / 状态 / 作品筛选）")
    @GetMapping
    public Result<PageResult<AdminLocationVO>> list(AdminLocationQuery query) {
        return Result.ok(locationService.pageAdmin(query));
    }

    @Operation(summary = "编辑点位基础信息")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody LocationUpdateRequest request) {
        locationService.updateInfo(id, request);
        return Result.ok();
    }

    @Operation(summary = "点位上架 / 下架（1 / 0）")
    @PatchMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody ToggleStatusRequest request) {
        locationService.updateStatus(id, request.getStatus());
        return Result.ok();
    }

    @Operation(summary = "标记官方 / 取消官方（2 / 1）")
    @PatchMapping("/{id}/source-type")
    public Result<Void> updateSourceType(@PathVariable Long id,
                                         @Valid @RequestBody LocationSourceRequest request) {
        locationService.updateSourceType(id, request.getSourceType());
        return Result.ok();
    }
}
