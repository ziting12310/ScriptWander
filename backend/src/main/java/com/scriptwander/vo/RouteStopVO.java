package com.scriptwander.vo;

import lombok.Data;

import java.math.BigDecimal;

/**
 * 路线成员站点
 */
@Data
public class RouteStopVO {

    private Integer order;

    private Long locationId;

    private String name;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private String note;

    private Boolean checked;

    /**
     * 仅「我的草稿详情」返回：成员点位已下架 / 不存在时为 true
     */
    private Boolean offline;
}
