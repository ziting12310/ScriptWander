package com.scriptwander.config;

import jakarta.annotation.PostConstruct;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * JWT 配置：密钥与有效期
 */
@Data
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {

    /** HS256 建议至少 32 字节；过短或未解析的占位符一律拒绝启动 */
    private static final int MIN_SECRET_LENGTH = 32;

    private String secret;

    private long expireMinutes = 120L;

    /**
     * 密钥缺失时直接启动失败，而不是退化成可预测的签名 key。
     *
     * 注意：@ConfigurationProperties 绑定不会因占位符无法解析而报错，
     * 未配置 JWT_SECRET 时 secret 会变成字面量 "${JWT_SECRET}"，必须显式拦下。
     */
    @PostConstruct
    void validateSecret() {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException(
                    "jwt.secret 未配置：请通过环境变量 JWT_SECRET 提供至少 " + MIN_SECRET_LENGTH + " 位的随机密钥");
        }
        if (secret.contains("${") || secret.contains("}")) {
            throw new IllegalStateException(
                    "jwt.secret 未能解析（当前值仍是占位符）：请检查环境变量 JWT_SECRET 是否已设置");
        }
        if (secret.length() < MIN_SECRET_LENGTH) {
            throw new IllegalStateException(
                    "jwt.secret 长度不足 " + MIN_SECRET_LENGTH + " 位，请更换更强的密钥");
        }
    }
}
