package com.scriptwander.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 留言列表项：含留言人摘要与「当前查看人能否删除」
 */
@Data
public class UserMessageVO {

    private Long id;

    private String content;

    private LocalDateTime createdAt;

    /** 留言人摘要（复用打卡人结构：id / username / avatarUrl） */
    private CheckinUserVO author;

    /** 当前登录人可删除：本人留言，或本人是该留言板主人 */
    private Boolean canDelete;
}
