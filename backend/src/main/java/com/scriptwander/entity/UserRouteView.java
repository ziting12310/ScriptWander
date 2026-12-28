package com.scriptwander.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 路线浏览记录（同一书友同一路线只留一行，viewedAt 为最近浏览时间）
 */
@Data
@TableName("user_route_view")
public class UserRouteView {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private Long routeId;

    private LocalDateTime viewedAt;
}
