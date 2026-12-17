package com.scriptwander.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 个人资料更新入参
 */
@Data
public class ProfileUpdateRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 4, max = 20, message = "用户名长度需为 4-20 位")
    private String username;

    @Email(message = "邮箱格式不正确")
    @Size(max = 100, message = "邮箱不能超过 100 字")
    private String email;

    @Size(max = 255, message = "头像地址不能超过 255 字")
    private String avatarUrl;
}
