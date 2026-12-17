package com.scriptwander.vo;

import com.scriptwander.entity.Location;
import lombok.Data;

import java.math.BigDecimal;
import java.util.List;

/**
 * 点位列表项
 */
@Data
public class LocationBriefVO {

    private Long id;

    private String name;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private String coverUrl;

    private Integer checkinCount;

    private List<WorkBriefVO> works;

    public static LocationBriefVO of(Location location) {
        LocationBriefVO vo = new LocationBriefVO();
        vo.id = location.getId();
        vo.name = location.getName();
        vo.latitude = location.getLatitude();
        vo.longitude = location.getLongitude();
        vo.coverUrl = location.getCoverUrl();
        vo.checkinCount = location.getCheckinCount();
        return vo;
    }
}
