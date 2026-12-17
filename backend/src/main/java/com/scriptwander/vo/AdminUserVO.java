package com.scriptwander.vo;

import com.scriptwander.entity.AppUser;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 用户管理列表项（含投稿与打卡计数）
 */
@Data
public class AdminUserVO {

    private Long id;

    private String username;

    private String email;

    private String role;

    private Integer status;

    private long submissionCount;

    private long checkinCount;

    private LocalDateTime createdAt;

    public static AdminUserVO of(AppUser user, long submissionCount, long checkinCount) {
        AdminUserVO vo = new AdminUserVO();
        vo.id = user.getId();
        vo.username = user.getUsername();
        vo.email = user.getEmail();
        vo.role = user.getRole();
        vo.status = user.getStatus();
        vo.submissionCount = submissionCount;
        vo.checkinCount = checkinCount;
        vo.createdAt = user.getCreatedAt();
        return vo;
    }
}
