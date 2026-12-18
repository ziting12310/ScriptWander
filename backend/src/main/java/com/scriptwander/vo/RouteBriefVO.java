package com.scriptwander.vo;

import com.scriptwander.entity.Route;
import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 路线摘要
 */
@Data
public class RouteBriefVO {

    private Long id;

    private String name;

    private Long workId;

    private String workTitle;

    private String summary;

    private Integer sourceType;

    private Integer stopCount;

    private String coverUrl;

    private Integer favoriteCount;

    /** 当前登录人是否收藏（匿名访问为 false） */
    private Boolean favorited;

    public static RouteBriefVO of(Route route, String workTitle) {
        RouteBriefVO vo = new RouteBriefVO();
        vo.fill(route, workTitle);
        return vo;
    }

    /**
     * 供子类复用字段填充
     */
    public void fill(Route route, String workTitle) {
        this.id = route.getId();
        this.name = route.getName();
        this.workId = route.getWorkId();
        this.workTitle = workTitle;
        this.summary = route.getSummary();
        this.sourceType = route.getSourceType();
        this.stopCount = route.getStopCount();
        this.coverUrl = route.getCoverUrl();
        this.favoriteCount = route.getFavoriteCount() == null ? 0 : route.getFavoriteCount();
        this.favorited = Boolean.FALSE;
    }
}
