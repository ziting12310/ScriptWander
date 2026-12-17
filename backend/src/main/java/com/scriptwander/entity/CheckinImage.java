package com.scriptwander.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 打卡现场图
 */
@Data
@TableName("checkin_image")
public class CheckinImage {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long checkinId;

    private String url;

    private Integer sortOrder;

    private LocalDateTime createdAt;
}
