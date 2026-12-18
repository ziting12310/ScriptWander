package com.scriptwander.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 书友公开主页资料卡（B 档）：只暴露对外可见字段，不含邮箱、角色、封禁状态
 */
@Data
public class UserProfileVO {

    private Long id;

    private String username;

    private String avatarUrl;

    /** 注册时间 */
    private LocalDateTime createdAt;

    /** 公开打卡数（status=1） */
    private Long checkinCount;

    /** 收到的点赞总数（本人打卡 like_count 之和） */
    private Long likeReceived;

    /** 收藏的路线数（含已下架，与「我的收藏」总数口径一致） */
    private Long favoriteCount;

    /** 已发布的自建路线数 */
    private Long routeCount;

    /** 主页收到的留言数（C 档） */
    private Long messageCount;
}
