package com.scriptwander.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 地图标记点
 */
@Data
public class LocationMapVO {

    private Long id;

    private String name;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private Integer checkinCount;

    private Integer sourceType;

    private List<String> tags;
}
