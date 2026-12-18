package com.scriptwander.dto;

import com.scriptwander.common.PageQuery;
import lombok.Getter;
import lombok.Setter;

/**
 * 管理端点位列表查询参数（含下架点位）
 */
@Getter
@Setter
public class AdminLocationQuery extends PageQuery {

    private String keyword;

    private Integer status;

    private Long workId;
}
