package com.scriptwander.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 书友主页留言（C 档）
 */
@Data
@TableName("user_message")
public class UserMessage {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 留言板主人 */
    private Long targetUserId;

    /** 留言人 */
    private Long authorId;

    private String content;

    /** 1 正常 / 0 隐藏 */
    private Integer status;

    private LocalDateTime createdAt;
}
