package com.scriptwander.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * 路线完成度（实时聚合，不持久化）
 */
@Data
@AllArgsConstructor
public class RouteProgressVO {

    private Long routeId;

    private int completed;

    private int total;

    private List<Long> doneLocationIds;
}
