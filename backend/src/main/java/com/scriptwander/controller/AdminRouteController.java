package com.scriptwander.controller;

import com.scriptwander.common.PageQuery;
import com.scriptwander.common.PageResult;
import com.scriptwander.common.Result;
import com.scriptwander.dto.AdminRouteQuery;
import com.scriptwander.dto.OfficialRouteRequest;
import com.scriptwander.dto.ReviewCommentRequest;
import com.scriptwander.dto.RouteStatusRequest;
import com.scriptwander.service.RouteService;
import com.scriptwander.util.SecurityUtils;
import com.scriptwander.vo.AdminRouteBriefVO;
import com.scriptwander.vo.RouteCreatedVO;
import com.scriptwander.vo.RouteDraftDetailVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 路线管理接口（管理员）
 */
@Tag(name = "路线管理")
@RestController
@RequestMapping("/admin/routes")
@RequiredArgsConstructor
public class AdminRouteController {

    private final RouteService routeService;

    @Operation(summary = "官方路线列表（含下架，支持关键字与状态筛选）")
    @GetMapping
    public Result<PageResult<AdminRouteBriefVO>> list(AdminRouteQuery query) {
        return Result.ok(routeService.pageOfficial(query));
    }

    @Operation(summary = "路线详情（回填全部成员站点，含已下架点位）")
    @GetMapping("/{id}")
    public Result<RouteDraftDetailVO> detail(@PathVariable Long id) {
        return Result.ok(routeService.adminDetail(id));
    }

    @Operation(summary = "创建官方路线（直接发布）")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Result<RouteCreatedVO> create(@Valid @RequestBody OfficialRouteRequest request) {
        return Result.ok(routeService.createOfficial(SecurityUtils.currentUserId(), request));
    }

    @Operation(summary = "编辑官方路线")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody OfficialRouteRequest request) {
        routeService.updateOfficial(id, request);
        return Result.ok();
    }

    @Operation(summary = "官方路线上架 / 下架（2 / 5）")
    @PatchMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody RouteStatusRequest request) {
        routeService.updateOfficialStatus(id, request.getStatus());
        return Result.ok();
    }

    @Operation(summary = "待审自建路线")
    @GetMapping("/pending")
    public Result<PageResult<AdminRouteBriefVO>> pending(PageQuery query) {
        return Result.ok(routeService.pagePending(query));
    }

    @Operation(summary = "通过自建路线")
    @PostMapping("/{id}/approve")
    public Result<Void> approve(@PathVariable Long id,
                                @RequestBody(required = false) ReviewCommentRequest request) {
        routeService.approve(SecurityUtils.currentUserId(), id, request == null ? null : request.getComment());
        return Result.ok();
    }

    @Operation(summary = "拒绝自建路线（意见必填）")
    @PostMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, @Valid @RequestBody ReviewCommentRequest request) {
        routeService.reject(SecurityUtils.currentUserId(), id, request.getComment());
        return Result.ok();
    }
}
