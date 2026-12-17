package com.scriptwander.controller;

import com.scriptwander.common.PageResult;
import com.scriptwander.common.Result;
import com.scriptwander.dto.UserQuery;
import com.scriptwander.dto.UserStatusRequest;
import com.scriptwander.service.UserService;
import com.scriptwander.util.SecurityUtils;
import com.scriptwander.vo.AdminUserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 用户管理接口（管理员）
 */
@Tag(name = "用户管理")
@RestController
@RequestMapping("/admin/users")
@RequiredArgsConstructor
public class AdminUserController {

    private final UserService userService;

    @Operation(summary = "用户列表（含投稿与打卡数）")
    @GetMapping
    public Result<PageResult<AdminUserVO>> list(UserQuery query) {
        return Result.ok(userService.page(query));
    }

    @Operation(summary = "封禁 / 解禁用户（0 / 1）")
    @PatchMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody UserStatusRequest request) {
        userService.updateStatus(SecurityUtils.currentUserId(), id, request.getStatus());
        return Result.ok();
    }
}
