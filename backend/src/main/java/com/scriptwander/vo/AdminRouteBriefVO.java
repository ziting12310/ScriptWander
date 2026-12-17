package com.scriptwander.vo;

import com.scriptwander.entity.Route;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 管理端路线列表项（含状态与创建人）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminRouteBriefVO extends RouteBriefVO {

    private Integer status;

    private String creatorName;

    private LocalDateTime createdAt;

    public static AdminRouteBriefVO of(Route route, String workTitle, String creatorName) {
        AdminRouteBriefVO vo = new AdminRouteBriefVO();
        vo.fill(route, workTitle);
        vo.setStatus(route.getStatus());
        vo.setCreatorName(creatorName);
        vo.setCreatedAt(route.getCreatedAt());
        return vo;
    }
}
