package com.scriptwander.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scriptwander.entity.AppUser;
import com.scriptwander.mapper.AppUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * 首次启动初始化管理员账号（库中无 ADMIN 时创建）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    private static final String ADMIN_USERNAME = "admin";

    private static final String ADMIN_PASSWORD = "123456";

    private static final String ADMIN_EMAIL = "admin@scriptwander.local";

    private final AppUserMapper appUserMapper;

    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(ApplicationArguments args) {
        if (appUserMapper.selectCount(new LambdaQueryWrapper<AppUser>()
                .eq(AppUser::getRole, "ADMIN")) > 0) {
            return;
        }
        AppUser admin = new AppUser();
        admin.setUsername(ADMIN_USERNAME);
        admin.setPassword(passwordEncoder.encode(ADMIN_PASSWORD));
        admin.setEmail(ADMIN_EMAIL);
        admin.setRole("ADMIN");
        admin.setStatus(1);
        appUserMapper.insert(admin);
        log.warn("已初始化管理员账号 {} / {}，请登录后尽快修改密码", ADMIN_USERNAME, ADMIN_PASSWORD);
    }
}
