package com.scriptwander.dto;

import com.scriptwander.common.PageQuery;
import lombok.Getter;
import lombok.Setter;

/**
 * 管理端作品列表查询参数（含下架作品）
 */
@Getter
@Setter
public class AdminWorkQuery extends PageQuery {

    private String keyword;

    private Integer status;
}
