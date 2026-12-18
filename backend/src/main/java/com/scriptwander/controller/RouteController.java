package com.scriptwander.controller;

import com.scriptwander.common.PageResult;
import com.scriptwander.common.Result;
import com.scriptwander.dto.RouteQuery;
import com.scriptwander.service.RouteService;
import com.scriptwander.util.SecurityUtils;
import com.scriptwander.vo.RouteBriefVO;
import com.scriptwander.vo.RouteDetailVO;
import com.scriptwander.vo.RouteProgressVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 路线公开接口
 */
@Tag(name = "路线")
@RestController
@RequestMapping("/routes")
@RequiredArgsConstructor
public class RouteController {

    private final RouteService routeService;

    @Operation(summary = "路线列表（仅已发布，官方优先；登录后返回 favorited）")
    @GetMapping
    public Result<PageResult<RouteBriefVO>> list(RouteQuery query) {
        return Result.ok(routeService.pagePublished(query, SecurityUtils.currentUserIdOrNull()));
    }

    @Operation(summary = "路线详情（匿名可访问，登录后返回 checked）")
    @GetMapping("/{id}")
    public Result<RouteDetailVO> detail(@PathVariable Long id) {
        return Result.ok(routeService.detail(id, SecurityUtils.currentUserIdOrNull()));
    }

    @Operation(summary = "路线完成度（登录，实时聚合打卡）")
    @GetMapping("/{id}/progress")
    public Result<RouteProgressVO> progress(@PathVariable Long id) {
        return Result.ok(routeService.progress(id, SecurityUtils.currentUserId()));
    }
}
