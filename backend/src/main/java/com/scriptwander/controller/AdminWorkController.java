package com.scriptwander.controller;

import com.scriptwander.common.PageResult;
import com.scriptwander.common.Result;
import com.scriptwander.dto.AdminWorkQuery;
import com.scriptwander.dto.ToggleStatusRequest;
import com.scriptwander.dto.WorkRequest;
import com.scriptwander.service.WorkService;
import com.scriptwander.util.SecurityUtils;
import com.scriptwander.vo.AdminWorkVO;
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
 * 作品管理接口（管理员）
 */
@Tag(name = "作品管理")
@RestController
@RequestMapping("/admin/works")
@RequiredArgsConstructor
public class AdminWorkController {

    private final WorkService workService;

    @Operation(summary = "作品列表（含下架，支持关键字与状态筛选）")
    @GetMapping
    public Result<PageResult<AdminWorkVO>> list(AdminWorkQuery query) {
        return Result.ok(workService.pageAdmin(query));
    }

    @Operation(summary = "新建作品")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Result<Long> create(@Valid @RequestBody WorkRequest request) {
        return Result.ok(workService.createWork(SecurityUtils.currentUserId(), request));
    }

    @Operation(summary = "编辑作品")
    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable Long id, @Valid @RequestBody WorkRequest request) {
        workService.updateWork(id, request);
        return Result.ok();
    }

    @Operation(summary = "作品上架 / 下架（1 / 0）")
    @PatchMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody ToggleStatusRequest request) {
        workService.updateWorkStatus(id, request.getStatus());
        return Result.ok();
    }
}
