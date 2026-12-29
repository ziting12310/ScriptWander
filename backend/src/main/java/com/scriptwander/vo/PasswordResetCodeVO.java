package com.scriptwander.vo;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 重置密码验证码发送结果：debugCode 仅在开发环境且未配置邮件服务时返回
 */
@Data
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PasswordResetCodeVO {

    private long expiresInSeconds;

    private long cooldownSeconds;

    private String debugCode;
}