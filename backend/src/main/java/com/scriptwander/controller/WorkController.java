package com.scriptwander.controller;

import com.scriptwander.common.R;
import com.scriptwander.common.PageResult;
import com.scriptwander.common.UserContext;
import com.scriptwander.dto.StatusReq;
import com.scriptwander.dto.WorkDtos;
import com.scriptwander.service.WorkService;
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

import java.util.List;
import java.util.Map;

/**
 * 作品：用户端公开浏览 + 管理端维护
 */
@RestController
public class WorkController {

    private final WorkService workService;

    public WorkController(WorkService workService) {
        this.workService = workService;
    }

    @GetMapping("/api/works")
    public R<PageResult<Map<String, Object>>> page(@RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) String sort,
                                                   @RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "10") long size) {
        return R.ok(workService.page(keyword, sort, page, size));
    }

    @GetMapping("/api/works/hot")
    public R<List<Map<String, Object>>> hot(@RequestParam(defaultValue = "6") int limit) {
        return R.ok(workService.hot(limit));
    }

    @GetMapping("/api/works/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(workService.detail(id));
    }

    @PostMapping("/api/admin/works")
    public ResponseEntity<R<Map<String, Object>>> create(@Valid @RequestBody WorkDtos.WorkReq req) {
        Long id = workService.create(req, UserContext.requireUserId());
        return ResponseEntity.status(201).body(R.ok(Map.of("id", id)));
    }

    @GetMapping("/api/admin/works")
    public R<PageResult<Map<String, Object>>> adminPage(@RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) Integer status,
                                                        @RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "10") long size) {
        return R.ok(workService.adminPage(keyword, status, page, size));
    }

    @PutMapping("/api/admin/works/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody WorkDtos.WorkReq req) {
        workService.update(id, req);
        return R.ok();
    }

    @PatchMapping("/api/admin/works/{id}/status")
    public R<Void> changeStatus(@PathVariable Long id, @RequestBody StatusReq req) {
        workService.changeStatus(id, req.status());
        return R.ok();
    }
}
