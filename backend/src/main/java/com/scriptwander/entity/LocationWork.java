package com.scriptwander.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("location_work")
public class LocationWork {

    @TableId(type = IdType.AUTO)
    private Long id;
    private Long locationId;
    private Long workId;
    private Integer isPrimary;
    private LocalDateTime createdAt;
}
