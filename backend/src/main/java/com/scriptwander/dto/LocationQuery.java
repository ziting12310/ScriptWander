package com.scriptwander.dto;

import com.scriptwander.common.PageQuery;
import lombok.Getter;
import lombok.Setter;

import java.util.List;

/**
 * 点位列表 / 地图查询参数
 */
@Getter
@Setter
public class LocationQuery extends PageQuery {

    private Long workId;

    private String keyword;

    private Long tagId;

    private List<Long> tags;

    private String city;

    /**
     * bbox=minLng,minLat,maxLng,maxLat
     */
    private String bbox;

    /**
     * hot 热门 / new 最新
     */
    private String sort;
}
