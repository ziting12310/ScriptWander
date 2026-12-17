package com.scriptwander.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 我的路线（自建）：摘要 + 状态 + 审核意见 + 个人进度
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class MyRouteVO extends RouteBriefVO {

    private Integer status;

    private String reviewComment;

    private RouteProgressVO progress;
}
