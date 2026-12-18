package com.scriptwander.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 我的路线草稿详情：摘要 + 全部成员站点 + 审核状态（供草稿编辑页回填）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class RouteDraftDetailVO extends RouteDetailVO {

    private Integer status;

    private String reviewComment;
}
