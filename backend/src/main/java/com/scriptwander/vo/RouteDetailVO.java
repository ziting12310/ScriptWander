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
}
