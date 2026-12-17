package com.scriptwander.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 点位投稿
 */
@Data
@TableName("submission")
public class Submission {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long workId;

    private String name;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private String reason;

    private String description;

    private Integer status;

    private String reviewComment;

    private Long reviewerId;

    private LocalDateTime reviewedAt;

    private String idempotencyToken;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
