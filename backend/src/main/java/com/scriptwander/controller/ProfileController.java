package com.scriptwander.controller;

import com.scriptwander.common.Result;
import com.scriptwander.service.AuthService;
import com.scriptwander.util.SecurityUtils;
import com.scriptwander.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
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

    @Operation(summary = "个人中心基本信息")
    @GetMapping
    public Result<UserVO> me() {
        return Result.ok(authService.getUserInfo(SecurityUtils.currentUserId()));
    }
}
