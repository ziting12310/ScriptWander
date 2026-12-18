package com.scriptwander.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 点位详情：含作品归属与近期打卡
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class LocationDetailVO extends LocationBriefVO {

    private String reason;

    private String description;

    private Integer sourceType;

    /** 文脉标签（题材 / 朝代 / 体裁），前端可点击跳转地图筛选 */
    private List<TagVO> tags;

    private List<CheckinVO> recentCheckins;
}
