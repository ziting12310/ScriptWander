package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.scriptwander.common.ResultCode;
import com.scriptwander.dto.PasswordResetCodeRequest;
import com.scriptwander.dto.PasswordResetConfirmRequest;
import com.scriptwander.entity.AppUser;
import com.scriptwander.exception.BusinessException;
import com.scriptwander.mapper.AppUserMapper;
import com.scriptwander.vo.PasswordResetCodeVO;
import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 书友自助重置密码：注册邮箱验证码校验（仅 READER 账号）
 *
 * 流程：发送 6 位验证码到注册邮箱 → 校验用户名 + 邮箱 + 验证码 → 更新 BCrypt 密码。
 * 未配置 SMTP 时，仅开发环境可开启 expose-code 把验证码回传前端 / 打印日志用于本地联调。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PasswordResetService {

    private static final String ROLE_READER = "READER";

    private static final int CODE_TTL_MINUTES_DEFAULT = 10;

    private final AppUserMapper appUserMapper;

    private final PasswordEncoder passwordEncoder;

    private final SecureRandom random = new SecureRandom();

    /** key = username 小写；验证码只存内存，10 分钟过期，重启即清空 */
    private final Map<String, ResetCode> codes = new ConcurrentHashMap<>();

    @Value("${app.password-reset.code-ttl-minutes:10}")
    private long codeTtlMinutes;

    @Value("${app.password-reset.resend-cooldown-seconds:60}")
    private long resendCooldownSeconds;

    @Value("${app.password-reset.max-attempts:5}")
    private int maxAttempts;

    /** 未配置 SMTP 时是否把验证码直接回传前端（仅 dev 开启，prod 必须为 false） */
    @Value("${app.password-reset.expose-code:false}")
    private boolean exposeCode;

    @Value("${app.password-reset.mail.host:}")
    private String mailHost;

    @Value("${app.password-reset.mail.port:465}")
    private int mailPort;

    @Value("${app.password-reset.mail.username:}")
    private String mailUsername;

    @Value("${app.password-reset.mail.password:}")
    private String mailPassword;

    @Value("${app.password-reset.mail.from:}")
    private String mailFrom;

    @Value("${app.password-reset.mail.ssl:true}")
    private boolean mailSsl;

    @Value("${app.password-reset.mail.starttls:false}")
    private boolean mailStarttls;

    /**
     * 发送邮箱验证码：先校验用户名与注册邮箱是否匹配，不匹配直接拒绝
     */
    public PasswordResetCodeVO sendCode(PasswordResetCodeRequest request) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim();
        AppUser user = requireReaderByUsernameAndEmail(username, email);
        String key = username.toLowerCase(Locale.ROOT);
        LocalDateTime now = LocalDateTime.now();

        ResetCode existing = codes.get(key);
        if (existing != null) {
            LocalDateTime nextAllowed = existing.sentAt.plusSeconds(resendCooldownSeconds);
            if (nextAllowed.isAfter(now)) {
                long wait = Math.max(1, Duration.between(now, nextAllowed).getSeconds() + 1);
                throw new BusinessException(ResultCode.TOO_MANY_REQUESTS, "验证码发送过于频繁，请 " + wait + " 秒后再试");
            }
        }

        String code = String.format("%06d", random.nextInt(1_000_000));
        String debugCode = null;
        if (isMailConfigured()) {
            try {
                sendMail(user.getEmail().trim(), username, code);
            } catch (Exception e) {
                log.error("密码重置验证码邮件发送失败: {}", e.getMessage(), e);
                throw new BusinessException(ResultCode.SERVER_ERROR, "验证码邮件发送失败，请稍后重试");
            }
        } else if (exposeCode) {
            debugCode = code;
            log.info("[密码重置] 未配置 SMTP，开发模式验证码 username={} email={} code={}", username, email, code);
        } else {
            throw new BusinessException(ResultCode.SERVER_ERROR, "系统尚未配置邮件服务，请联系管理员");
        }

        long ttlMinutes = codeTtlMinutes > 0 ? codeTtlMinutes : CODE_TTL_MINUTES_DEFAULT;
        codes.put(key, new ResetCode(code, email, now.plusMinutes(ttlMinutes), now));
        return new PasswordResetCodeVO(ttlMinutes * 60, resendCooldownSeconds, debugCode);
    }

    /**
     * 校验验证码并重置密码：必须用户名与邮箱匹配且验证码正确
     */
    @Transactional
    public void confirmReset(PasswordResetConfirmRequest request) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim();
        AppUser user = requireReaderByUsernameAndEmail(username, email);
        String key = username.toLowerCase(Locale.ROOT);
        ResetCode entry = codes.get(key);
        LocalDateTime now = LocalDateTime.now();

        if (entry == null || !entry.email.equalsIgnoreCase(email)) {
            throw new BusinessException(ResultCode.BUSINESS_REJECT, "请先获取邮箱验证码");
        }
        if (entry.expiresAt.isBefore(now)) {
            codes.remove(key);
            throw new BusinessException(ResultCode.BUSINESS_REJECT, "验证码已过期，请重新获取");
        }
        if (entry.attempts >= maxAttempts) {
            codes.remove(key);
            throw new BusinessException(ResultCode.BUSINESS_REJECT, "验证码错误次数过多，请重新获取");
        }
        if (!entry.code.equals(request.getCode().trim())) {
            entry.attempts += 1;
            throw new BusinessException(ResultCode.BUSINESS_REJECT, "验证码错误，请核对后重试");
        }

        appUserMapper.update(null, new LambdaUpdateWrapper<AppUser>()
                .eq(AppUser::getId, user.getId())
                .set(AppUser::getPassword, passwordEncoder.encode(request.getNewPassword())));
        codes.remove(key);
        log.info("[密码重置] 书友 {} 已通过邮箱验证重置密码", username);
    }

    private AppUser requireReaderByUsernameAndEmail(String username, String email) {
        AppUser user = appUserMapper.selectOne(new LambdaQueryWrapper<AppUser>()
                .eq(AppUser::getUsername, username));
        if (user == null || !ROLE_READER.equals(user.getRole())
                || user.getEmail() == null || !user.getEmail().trim().equalsIgnoreCase(email)) {
            // 统一提示，不泄露账号是否存在、角色或邮箱
            throw new BusinessException(ResultCode.BUSINESS_REJECT, "用户名与邮箱不匹配，请检查后重试");
        }
        return user;
    }

    private boolean isMailConfigured() {
        return mailHost != null && !mailHost.isBlank()
                && mailFrom != null && !mailFrom.isBlank()
                && mailUsername != null && !mailUsername.isBlank();
    }

    private void sendMail(String to, String username, String code) throws Exception {
        Properties props = new Properties();
        props.put("mail.smtp.host", mailHost.trim());
        props.put("mail.smtp.port", String.valueOf(mailPort));
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.connectiontimeout", "8000");
        props.put("mail.smtp.timeout", "8000");
        props.put("mail.smtp.writetimeout", "8000");
        if (mailSsl) {
            props.put("mail.smtp.ssl.enable", "true");
        } else if (mailStarttls) {
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.starttls.required", "true");
        }
        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(mailUsername.trim(), mailPassword);
            }
        });
        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress(mailFrom.trim()));
        message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to));
        message.setSubject("纸间行迹 · 重置密码验证码", "UTF-8");
        message.setText("你好，" + username + "：\n\n"
                + "你正在重置纸间行迹账号密码，验证码为：" + code + "，"
                + codeTtlMinutes + " 分钟内有效。\n"
                + "如非本人操作，请忽略本邮件，账号密码不会被修改。", "UTF-8");
        Transport.send(message);
    }

    private static final class ResetCode {

        private final String code;

        private final String email;

        private final LocalDateTime expiresAt;

        private final LocalDateTime sentAt;

        private int attempts;

        private ResetCode(String code, String email, LocalDateTime expiresAt, LocalDateTime sentAt) {
            this.code = code;
            this.email = email;
            this.expiresAt = expiresAt;
            this.sentAt = sentAt;
        }
    }
}