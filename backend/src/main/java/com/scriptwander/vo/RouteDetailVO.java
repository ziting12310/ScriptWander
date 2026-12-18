package com.scriptwander.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 路线详情：按 stop_order 升序的站点
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RouteDetailVO extends RouteBriefVO {

    private List<RouteStopVO> stops;

    /** 自建路线作者（官方路线为空），用于跳转书友公开主页 */
    private Long creatorId;

    private String creatorName;
}
