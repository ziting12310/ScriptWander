package com.scriptwander.vo;

import com.scriptwander.entity.AppUser;
import lombok.Data;

/**
 * 用户信息（对外输出，不含密码）
 */
@Data
public class UserVO {

    private Long id;

    private String username;

    private String email;

    private String avatarUrl;

    private String role;

    public static UserVO from(AppUser user) {
        UserVO vo = new UserVO();
        vo.id = user.getId();
        vo.username = user.getUsername();
        vo.email = user.getEmail();
        vo.avatarUrl = user.getAvatarUrl();
        vo.role = user.getRole();
        return vo;
    }
}
