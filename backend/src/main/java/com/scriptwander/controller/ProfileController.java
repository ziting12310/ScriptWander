package com.scriptwander.controller;

import com.scriptwander.common.PageQuery;
import com.scriptwander.common.PageResult;
import com.scriptwander.common.Result;
import com.scriptwander.service.AuthService;
import com.scriptwander.service.CheckinService;
import com.scriptwander.util.SecurityUtils;
import com.scriptwander.vo.MyCheckinVO;
import com.scriptwander.vo.UserStatsVO;
import com.scriptwander.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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

    @Operation(summary = "个人中心基本信息")
    @GetMapping
    public Result<UserVO> me() {
        return Result.ok(authService.getUserInfo(SecurityUtils.currentUserId()));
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

    @Operation(summary = "个人活跃度统计")
    @GetMapping("/stats")
    public Result<UserStatsVO> stats() {
        return Result.ok(checkinService.stats(SecurityUtils.currentUserId()));
    }
}
