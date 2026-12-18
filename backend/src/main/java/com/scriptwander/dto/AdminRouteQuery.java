package com.scriptwander.dto;

import com.scriptwander.common.PageQuery;
import lombok.Getter;
import lombok.Setter;

/**
 * 管理端路线列表查询参数
 */
@Getter
@Setter
public class AdminRouteQuery extends PageQuery {

    private String keyword;

    /**
     * 2 已发布 / 5 已下架；为空则全部
     */
    private Integer status;
}
