package com.scriptwander.dto;

import com.scriptwander.common.PageQuery;
import lombok.Getter;
import lombok.Setter;

/**
 * 我的路线查询参数
 */
@Getter
@Setter
public class MyRouteQuery extends PageQuery {

    private Integer status;
}
