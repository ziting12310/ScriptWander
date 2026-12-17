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

    public static RouteBriefVO of(Route route, String workTitle) {
        RouteBriefVO vo = new RouteBriefVO();
        vo.id = route.getId();
        vo.name = route.getName();
        vo.workId = route.getWorkId();
        vo.workTitle = workTitle;
        vo.summary = route.getSummary();
        vo.sourceType = route.getSourceType();
        vo.stopCount = route.getStopCount();
        vo.coverUrl = route.getCoverUrl();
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
    }
}
