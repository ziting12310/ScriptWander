package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.scriptwander.common.LoginUser;
import com.scriptwander.common.ResultCode;
import com.scriptwander.dto.ChangePasswordRequest;
import com.scriptwander.dto.LoginRequest;
import com.scriptwander.dto.RegisterRequest;
import com.scriptwander.entity.AppUser;
import com.scriptwander.exception.BusinessException;
import com.scriptwander.mapper.AppUserMapper;
import com.scriptwander.util.JwtUtil;
import com.scriptwander.vo.LoginVO;
import com.scriptwander.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * 认证业务：注册、登录、当前用户信息
 */
@Service
@RequiredArgsConstructor
public class AuthService {

    private static final String ROLE_READER = "READER";

    private static final int STATUS_NORMAL = 1;

    private final AppUserMapper appUserMapper;

    private final PasswordEncoder passwordEncoder;

    private final JwtUtil jwtUtil;

    @Transactional
    public Long register(RegisterRequest request) {
        if (appUserMapper.selectCount(new LambdaQueryWrapper<AppUser>()
                .eq(AppUser::getUsername, request.getUsername())) > 0) {
            throw new BusinessException(ResultCode.STATUS_CONFLICT, "用户名已存在");
        }
        if (appUserMapper.selectCount(new LambdaQueryWrapper<AppUser>()
                .eq(AppUser::getEmail, request.getEmail())) > 0) {
            throw new BusinessException(ResultCode.STATUS_CONFLICT, "邮箱已被注册");
        }
        AppUser user = new AppUser();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setEmail(request.getEmail());
        user.setRole(ROLE_READER);
        user.setStatus(STATUS_NORMAL);
        appUserMapper.insert(user);
        return user.getId();
    }

    public LoginVO login(LoginRequest request) {
        AppUser user = appUserMapper.selectOne(new LambdaQueryWrapper<AppUser>()
                .eq(AppUser::getUsername, request.getUsername()));
        if (user == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "用户名或密码错误");
        }
        if (!Integer.valueOf(STATUS_NORMAL).equals(user.getStatus())) {
            throw new BusinessException(ResultCode.UNAUTHORIZED, "账号已被封禁，请联系管理员");
        }
        user.setLastLoginAt(LocalDateTime.now());
        appUserMapper.update(null, new LambdaUpdateWrapper<AppUser>()
                .eq(AppUser::getId, user.getId())
                .set(AppUser::getLastLoginAt, LocalDateTime.now()));
        LoginUser loginUser = new LoginUser(user.getId(), user.getUsername(), user.getRole());
        return new LoginVO(jwtUtil.generate(loginUser), UserVO.from(user));
    }

    public UserVO getUserInfo(Long userId) {
        AppUser user = appUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        return UserVO.from(user);
    }

    /**
     * 已登录用户修改密码：记住旧密码即可，校验通过后更新为新密码
     */
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        AppUser user = appUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new BusinessException(ResultCode.BUSINESS_REJECT, "旧密码不正确");
        }
        if (request.getOldPassword().equals(request.getNewPassword())) {
            throw new BusinessException(ResultCode.BUSINESS_REJECT, "新密码不能与旧密码相同");
        }
        appUserMapper.update(null, new LambdaUpdateWrapper<AppUser>()
                .eq(AppUser::getId, userId)
                .set(AppUser::getPassword, passwordEncoder.encode(request.getNewPassword()))
                .set(AppUser::getUpdatedAt, LocalDateTime.now()));
    }
}
