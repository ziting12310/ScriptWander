package com.scriptwander.controller;

import com.scriptwander.common.Result;
import com.scriptwander.dto.LoginRequest;
import com.scriptwander.dto.PasswordResetCodeRequest;
import com.scriptwander.dto.PasswordResetConfirmRequest;
import com.scriptwander.dto.RegisterRequest;
import com.scriptwander.service.AuthService;
import com.scriptwander.service.PasswordResetService;
import com.scriptwander.util.SecurityUtils;
import com.scriptwander.vo.LoginVO;
import com.scriptwander.vo.PasswordResetCodeVO;
import com.scriptwander.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口
 */
@Tag(name = "认证")
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    private final PasswordResetService passwordResetService;

    @Operation(summary = "注册书友账号")
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public Result<Long> register(@Valid @RequestBody RegisterRequest request) {
        return Result.ok(authService.register(request));
    }

    @Operation(summary = "登录")
    @PostMapping("/login")
    public Result<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        return Result.ok(authService.login(request));
    }

    @Operation(summary = "书友忘记密码：向注册邮箱发送验证码")
    @PostMapping("/password-reset/send-code")
    public Result<PasswordResetCodeVO> sendPasswordResetCode(@Valid @RequestBody PasswordResetCodeRequest request) {
        return Result.ok(passwordResetService.sendCode(request));
    }

    @Operation(summary = "书友忘记密码：校验验证码并重置密码")
    @PostMapping("/password-reset/confirm")
    public Result<Void> resetPassword(@Valid @RequestBody PasswordResetConfirmRequest request) {
        passwordResetService.confirmReset(request);
        return Result.ok();
    }

    @Operation(summary = "退出登录（前端清除 token）")
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout() {
    }

    @Operation(summary = "获取当前登录人")
    @GetMapping("/me")
    public Result<UserVO> me() {
        return Result.ok(authService.getUserInfo(SecurityUtils.currentUserId()));
    }
}
