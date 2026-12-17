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
}
