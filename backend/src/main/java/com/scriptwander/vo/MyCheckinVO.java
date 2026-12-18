package com.scriptwander.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 我的打卡列表项（含点位与作品信息）
 */
@Data
public class MyCheckinVO {

    private Long id;

    private String content;

    private LocalDateTime checkinTime;

    private List<String> images;

    private Long locationId;

    private String locationName;

    private String workTitle;

    private Integer likeCount;

    /** 当前登录人是否点过赞；自己看自己的打卡时为 false */
    private Boolean liked;
}
