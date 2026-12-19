package com.scriptwander.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 点位（投稿审核通过后生成，或管理员直接创建）
 */
@Data
@TableName("location")
public class Location {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    /**
     * 所在城市 / 地区（筛选维度之一）
     */
    private String city;

    /**
     * 所属省份 / 直辖市（城市筛选按省份两级分组）
     */
    private String province;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private String reason;

    private String description;

    private String coverUrl;

    private Integer sourceType;

    private Long submitterId;

    private Long submissionId;

    private Integer status;

    private Integer checkinCount;

    private Integer hotness;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
