package com.scriptwander.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 打卡记录（仅锚定单点位，不与路线绑定）
 */
@Data
@TableName("checkin")
public class Checkin {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long locationId;

    private String content;

    private Integer status;

    /** 点赞数（冗余，随点赞增减） */
    private Integer likeCount;

    private LocalDateTime checkinTime;

    private LocalDateTime createdAt;
}
