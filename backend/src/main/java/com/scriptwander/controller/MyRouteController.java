package com.scriptwander.controller;

import com.scriptwander.common.PageQuery;
import com.scriptwander.common.PageResult;
import com.scriptwander.common.Result;
import com.scriptwander.dto.MyRouteQuery;
import com.scriptwander.dto.RouteDraftRequest;
import com.scriptwander.service.RouteService;
import com.scriptwander.util.SecurityUtils;
import com.scriptwander.vo.MyRouteVO;
import com.scriptwander.vo.RouteBriefVO;
import com.scriptwander.vo.RouteCreatedVO;
import com.scriptwander.vo.RouteDraftDetailVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 我的路线（书友自建）
 */
@Tag(name = "我的路线")
@RestController
@RequestMapping("/me/routes")
@RequiredArgsConstructor
public class MyRouteController {

    private final RouteService routeService;

    @Operation(summary = "我的路线（含个人完成度）")
    @GetMapping
    public Result<PageResult<MyRouteVO>> mine(MyRouteQuery query) {
        return Result.ok(routeService.pageMine(SecurityUtils.currentUserId(), query));
    }

    @Operation(summary = "我浏览过的路线（按浏览时间倒序，供个人主页探访进度）")
    @GetMapping("/viewed")
    public Result<PageResult<RouteBriefVO>> viewed(PageQuery query) {
        return Result.ok(routeService.pageViewed(SecurityUtils.currentUserId(), query));
    }

    @Operation(summary = "我的路线草稿详情（编辑页回填）")
    @GetMapping("/drafts/{id}")
    public Result<RouteDraftDetailVO> draftDetail(@PathVariable Long id) {
        return Result.ok(routeService.draftDetail(SecurityUtils.currentUserId(), id));
    }

    @Operation(summary = "新建路线草稿")
    @PostMapping("/drafts")
    @ResponseStatus(HttpStatus.CREATED)
    public Result<RouteCreatedVO> createDraft(@Valid @RequestBody RouteDraftRequest request) {
        return Result.ok(routeService.createDraft(SecurityUtils.currentUserId(), request));
    }

    @Operation(summary = "编辑路线草稿")
    @PutMapping("/drafts/{id}")
    public Result<Void> updateDraft(@PathVariable Long id, @Valid @RequestBody RouteDraftRequest request) {
        routeService.updateDraft(SecurityUtils.currentUserId(), id, request);
        return Result.ok();
    }

    @Operation(summary = "提交路线审核（有效成员需 ≥2）")
    @PostMapping("/drafts/{id}/submit")
    public Result<RouteCreatedVO> submit(@PathVariable Long id) {
        return Result.ok(routeService.submitDraft(SecurityUtils.currentUserId(), id));
    }

    @Operation(summary = "撤回待审路线")
    @PostMapping("/drafts/{id}/withdraw")
    public Result<Void> withdraw(@PathVariable Long id) {
        routeService.withdrawDraft(SecurityUtils.currentUserId(), id);
        return Result.ok();
    }
}
