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

    public static TagVO from(Tag tag) {
        TagVO vo = new TagVO();
        vo.id = tag.getId();
        vo.name = tag.getName();
        vo.category = tag.getCategory();
        return vo;
    }
}
