package com.scriptwander.controller;

import com.scriptwander.common.PageResult;
import com.scriptwander.common.R;
import com.scriptwander.common.UserContext;
import com.scriptwander.dto.ReviewDtos;
import com.scriptwander.dto.RouteDtos;
import com.scriptwander.dto.StatusReq;
import com.scriptwander.service.RouteService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 路线：公开浏览、进度聚合、书友自建与管理端维护。
 * <p>路线不是打卡对象，打卡仍只发生在单个点位上。</p>
 */
@RestController
public class RouteController {

    private final RouteService routeService;

    public RouteController(RouteService routeService) {
        this.routeService = routeService;
    }

    @GetMapping("/api/routes")
    public R<PageResult<Map<String, Object>>> page(@RequestParam(required = false) Long workId,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) String sourceType,
                                                   @RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "10") long size) {
        return R.ok(routeService.page(workId, keyword, sourceType, page, size));
    }

    @GetMapping("/api/routes/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        // 游客也可浏览，携带 token 时额外返回本人各站 checked 标记
        return R.ok(routeService.detail(id, UserContext.get()));
    }

    @GetMapping("/api/routes/{id}/progress")
    public R<Map<String, Object>> progress(@PathVariable Long id) {
        return R.ok(routeService.progress(id, UserContext.requireUserId()));
    }

    @GetMapping("/api/me/routes")
    public R<PageResult<Map<String, Object>>> myRoutes(@RequestParam(required = false) Integer status,
                                                       @RequestParam(defaultValue = "1") long page,
                                                       @RequestParam(defaultValue = "10") long size) {
        return R.ok(routeService.myRoutes(UserContext.requireUserId(), status, page, size));
    }

    @PostMapping("/api/me/routes/drafts")
    public ResponseEntity<R<Map<String, Object>>> createDraft(@Valid @RequestBody RouteDtos.RouteReq req) {
        Map<String, Object> result = routeService.createDraft(req, UserContext.requireUserId());
        return ResponseEntity.status(201).body(R.ok(result));
    }

    @PutMapping("/api/me/routes/drafts/{id}")
    public R<Void> updateDraft(@PathVariable Long id, @Valid @RequestBody RouteDtos.RouteReq req) {
        routeService.updateDraft(id, req, UserContext.requireUserId());
        return R.ok();
    }

    @PostMapping("/api/me/routes/drafts/{id}/submit")
    public R<Map<String, Object>> submitDraft(@PathVariable Long id) {
        return R.ok(routeService.submitDraft(id, UserContext.requireUserId()));
    }

    @PostMapping("/api/me/routes/drafts/{id}/withdraw")
    public R<Void> withdrawDraft(@PathVariable Long id) {
        routeService.withdrawDraft(id, UserContext.requireUserId());
        return R.ok();
    }

    @GetMapping("/api/admin/routes")
    public R<PageResult<Map<String, Object>>> adminPage(@RequestParam(required = false) Integer status,
                                                        @RequestParam(required = false) Long workId,
                                                        @RequestParam(required = false) String keyword,
                                                        @RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "10") long size) {
        return R.ok(routeService.adminPage(status, workId, keyword, page, size));
    }

    @PostMapping("/api/admin/routes")
    public ResponseEntity<R<Map<String, Object>>> adminCreate(@Valid @RequestBody RouteDtos.RouteReq req) {
        Long id = routeService.adminCreate(req, UserContext.requireUserId());
        return ResponseEntity.status(201).body(R.ok(Map.of("id", id)));
    }

    @PutMapping("/api/admin/routes/{id}")
    public R<Void> adminUpdate(@PathVariable Long id, @Valid @RequestBody RouteDtos.RouteReq req) {
        routeService.adminUpdate(id, req);
        return R.ok();
    }

    @PatchMapping("/api/admin/routes/{id}/status")
    public R<Void> adminChangeStatus(@PathVariable Long id, @RequestBody StatusReq req) {
        routeService.adminChangeStatus(id, req.status());
        return R.ok();
    }

    @GetMapping("/api/admin/routes/pending")
    public R<PageResult<Map<String, Object>>> pending(@RequestParam(defaultValue = "1") long page,
                                                      @RequestParam(defaultValue = "10") long size) {
        return R.ok(routeService.pending(page, size));
    }

    @PostMapping("/api/admin/routes/{id}/approve")
    public R<Void> approve(@PathVariable Long id, @RequestBody(required = false) ReviewDtos.RouteReviewReq req) {
        routeService.approve(id, req == null ? null : req.comment(), UserContext.requireUserId());
        return R.ok();
    }

    @PostMapping("/api/admin/routes/{id}/reject")
    public R<Void> reject(@PathVariable Long id, @RequestBody ReviewDtos.RouteReviewReq req) {
        routeService.reject(id, req.comment(), UserContext.requireUserId());
        return R.ok();
    }
}
