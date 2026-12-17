package com.scriptwander.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("route_stop")
public class RouteStop {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long routeId;
    private Long locationId;
    private Integer stopOrder;
    private String note;
    private LocalDateTime createdAt;
}
