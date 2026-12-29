package com.scriptwander.controller;

import com.scriptwander.common.PageQuery;
import com.scriptwander.common.PageResult;
import com.scriptwander.common.Result;
import com.scriptwander.dto.ChangePasswordRequest;
import com.scriptwander.dto.ProfileUpdateRequest;
import com.scriptwander.service.AuthService;
import com.scriptwander.service.CheckinService;
import com.scriptwander.service.RouteService;
import com.scriptwander.service.UserService;
import com.scriptwander.util.SecurityUtils;
import com.scriptwander.vo.MyCheckinVO;
import com.scriptwander.vo.RouteBriefVO;
import com.scriptwander.vo.UserStatsVO;
import com.scriptwander.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 个人中心：/me 下接口，后续块在此扩展我的投稿 / 打卡 / 路线
 */
@Tag(name = "个人中心")
@RestController
@RequestMapping("/me")
@RequiredArgsConstructor
public class ProfileController {

    private final AuthService authService;

    private final CheckinService checkinService;

    private final UserService userService;

    private final RouteService routeService;

    @Operation(summary = "个人中心基本信息")
    @GetMapping
    public Result<UserVO> me() {
        return Result.ok(authService.getUserInfo(SecurityUtils.currentUserId()));
    }

    @Operation(summary = "更新个人资料")
    @PutMapping
    public Result<UserVO> updateProfile(@Valid @RequestBody ProfileUpdateRequest request) {
        return Result.ok(userService.updateProfile(SecurityUtils.currentUserId(), request));
    }

    @Operation(summary = "修改密码（校验旧密码）")
    @PutMapping("/password")
    public Result<Void> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(SecurityUtils.currentUserId(), request);
        return Result.ok();
    }

    @Operation(summary = "我的打卡")
    @GetMapping("/checkins")
    public Result<PageResult<MyCheckinVO>> myCheckins(PageQuery query) {
        return Result.ok(checkinService.pageMine(SecurityUtils.currentUserId(), query));
    }

    @Operation(summary = "删除我的打卡记录")
    @DeleteMapping("/checkins/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCheckin(@PathVariable Long id) {
        checkinService.delete(SecurityUtils.currentUserId(), id);
    }

    @Operation(summary = "我的收藏（路线，按收藏时间倒序）")
    @GetMapping("/favorites")
    public Result<PageResult<RouteBriefVO>> myFavorites(PageQuery query) {
        return Result.ok(routeService.pageFavorites(SecurityUtils.currentUserId(),
                SecurityUtils.currentUserIdOrNull(), query));
    }

    @Operation(summary = "个人活跃度统计")
    @GetMapping("/stats")
    public Result<UserStatsVO> stats() {
        return Result.ok(checkinService.stats(SecurityUtils.currentUserId()));
    }
}
