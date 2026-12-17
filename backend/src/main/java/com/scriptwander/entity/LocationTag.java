package com.scriptwander.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

/**
 * 点位-标签关联
 */
@Data
@TableName("location_tag")
public class LocationTag {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long locationId;

    private Long tagId;
}
