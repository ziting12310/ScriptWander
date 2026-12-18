package com.scriptwander.vo;

import com.scriptwander.entity.Location;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 管理端点位列表项（含下属作品与状态）
 */
@Data
public class AdminLocationVO {

    private Long id;

    private String name;

    private BigDecimal latitude;

    private BigDecimal longitude;

    private String reason;

    private String description;

    private String coverUrl;

    /** 1 用户投稿 / 2 官方点位 */
    private Integer sourceType;

    private Integer status;

    private Integer checkinCount;

    private Long workId;

    private String workTitle;

    private long workCount;

    private LocalDateTime createdAt;

    public static AdminLocationVO of(Location location, Long workId, String workTitle, long workCount) {
        AdminLocationVO vo = new AdminLocationVO();
        vo.id = location.getId();
        vo.name = location.getName();
        vo.latitude = location.getLatitude();
        vo.longitude = location.getLongitude();
        vo.reason = location.getReason();
        vo.description = location.getDescription();
        vo.coverUrl = location.getCoverUrl();
        vo.sourceType = location.getSourceType();
        vo.status = location.getStatus();
        vo.checkinCount = location.getCheckinCount();
        vo.workId = workId;
        vo.workTitle = workTitle;
        vo.workCount = workCount;
        vo.createdAt = location.getCreatedAt();
        return vo;
    }
}
