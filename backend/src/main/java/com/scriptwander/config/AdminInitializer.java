package com.scriptwander.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scriptwander.entity.AppUser;
import com.scriptwander.mapper.AppUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

/**
 * 首次启动初始化管理员账号（库中无 ADMIN 时创建）。
 *
 * 初始账号与密码不写死在代码里，统一取自配置：
 *   app.admin.init-username（默认 admin）
 *   app.admin.init-password（默认空：未配置则不创建，避免生产环境出现弱口令账号）
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminInitializer implements ApplicationRunner {

    private static final String ADMIN_EMAIL = "admin@scriptwander.local";

    private final AppUserMapper appUserMapper;

    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.init-username:admin}")
    private String adminUsername;

    @Value("${app.admin.init-password:}")
    private String adminPassword;

    @Override
    public void run(ApplicationArguments args) {
        if (appUserMapper.selectCount(new LambdaQueryWrapper<AppUser>()
                .eq(AppUser::getRole, "ADMIN")) > 0) {
            return;
        }
        if (!StringUtils.hasText(adminPassword)) {
            log.info("库中暂无管理员账号，且未配置 ADMIN_INIT_PASSWORD，已跳过管理员初始化；"
                    + "如需创建，请设置该环境变量后重启服务");
            return;
        }
        AppUser admin = new AppUser();
        admin.setUsername(StringUtils.hasText(adminUsername) ? adminUsername.trim() : "admin");
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setEmail(ADMIN_EMAIL);
        admin.setRole("ADMIN");
        admin.setStatus(1);
        appUserMapper.insert(admin);
        log.warn("已初始化管理员账号 {}，请登录后立即修改初始密码（初始密码取自 ADMIN_INIT_PASSWORD，不会写入日志）",
                admin.getUsername());
    }
}
