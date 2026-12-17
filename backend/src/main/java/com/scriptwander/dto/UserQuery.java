package com.scriptwander.dto;

import com.scriptwander.common.PageQuery;
import lombok.Getter;
import lombok.Setter;

/**
 * 用户管理查询参数
 */
@Getter
@Setter
public class UserQuery extends PageQuery {

    private String keyword;

    private Integer status;
}
