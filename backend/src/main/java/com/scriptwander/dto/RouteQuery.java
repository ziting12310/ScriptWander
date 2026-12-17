package com.scriptwander.dto;

import com.scriptwander.common.PageQuery;
import lombok.Getter;
import lombok.Setter;

/**
 * 路线列表查询参数
 */
@Getter
@Setter
public class RouteQuery extends PageQuery {

    private Long workId;

    private String keyword;

    /**
     * official 官方 / user 用户自建
     */
    private String sourceType;
}
