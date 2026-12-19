package com.scriptwander.vo;

import com.scriptwander.entity.Tag;
import lombok.Data;

/**
 * 标签
 */
@Data
public class TagVO {

    private Long id;

    private String name;

    private String category;

    /** 关联的上线点位数，用于筛选项按热度排序（详情页内的标签不填） */
    private Long count;

    public static TagVO from(Tag tag) {
        TagVO vo = new TagVO();
        vo.id = tag.getId();
        vo.name = tag.getName();
        vo.category = tag.getCategory();
        return vo;
    }
}
