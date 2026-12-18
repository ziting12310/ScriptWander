package com.scriptwander.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 路线（点位的有序编排层，本身不是打卡对象）
 */
@Data
@TableName("route")
public class Route {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private Long workId;

    private String summary;

    private String coverUrl;

    private Integer sourceType;

    private Long creatorId;

    private Integer status;

    private Integer stopCount;

    /** 收藏数（冗余，随收藏增减） */
    private Integer favoriteCount;

    private String reviewComment;

    private Long reviewerId;

    private LocalDateTime reviewedAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
