package com.scriptwander.controller;

import com.scriptwander.common.R;
import com.scriptwander.common.UserContext;
import com.scriptwander.dto.AuthDtos;
import com.scriptwander.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 认证与当前登录人
 */
@RestController
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/api/auth/register")
    public ResponseEntity<R<Map<String, Object>>> register(@Valid @RequestBody AuthDtos.RegisterReq req) {
        Long userId = authService.register(req);
        return ResponseEntity.status(201).body(R.ok(Map.of("userId", userId)));
    }

    @PostMapping("/api/auth/login")
    public R<Map<String, Object>> login(@Valid @RequestBody AuthDtos.LoginReq req) {
        return R.ok(authService.login(req));
    }

    @PostMapping("/api/auth/logout")
    public ResponseEntity<Void> logout() {
        // 无状态 JWT，登录态由前端清除 token 即可
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/auth/me")
    public R<Map<String, Object>> me() {
        return R.ok(authService.me(UserContext.requireUserId()));
    }

    @GetMapping("/api/me")
    public R<Map<String, Object>> profile() {
        return R.ok(authService.me(UserContext.requireUserId()));
    }
}
