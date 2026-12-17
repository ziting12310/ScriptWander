package com.scriptwander.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 作品摘要（点位 / 路线内嵌）
 */
@Data
@AllArgsConstructor
public class WorkBriefVO {

    private Long id;

    private String title;

    private String author;
}
