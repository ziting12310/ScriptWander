package com.scriptwander.dto;

import com.scriptwander.common.PageQuery;
import lombok.Getter;
import lombok.Setter;

/**
 * 作品列表查询参数
 */
@Getter
@Setter
public class WorkQuery extends PageQuery {

    private String keyword;

    /**
     * latest 最新 / hot 热门（按点位打卡总量）
     */
    private String sort;
}
