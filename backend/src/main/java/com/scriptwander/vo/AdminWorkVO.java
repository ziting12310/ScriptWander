package com.scriptwander.vo;

import com.scriptwander.entity.Work;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDateTime;

/**
 * 管理端作品列表项（含状态与创建时间）
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminWorkVO extends WorkVO {

    private Integer status;

    private LocalDateTime createdAt;

    public static AdminWorkVO of(Work work, long locationCount) {
        AdminWorkVO vo = new AdminWorkVO();
        vo.setId(work.getId());
        vo.setTitle(work.getTitle());
        vo.setAuthor(work.getAuthor());
        vo.setCoverUrl(work.getCoverUrl());
        vo.setSummary(work.getSummary());
        vo.setGenre(work.getGenre());
        vo.setLocationCount(locationCount);
        vo.setStatus(work.getStatus());
        vo.setCreatedAt(work.getCreatedAt());
        return vo;
    }
}
