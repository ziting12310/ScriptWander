package com.scriptwander.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 管理端打卡列表项：含作者、点位、作品与隐藏状态，供违规内容处理使用
 */
@Data
public class AdminCheckinVO {

    private Long id;

    private String content;

    private List<String> images;

    private LocalDateTime checkinTime;

    private Integer likeCount;

    /** 1 正常 / 0 已隐藏 */
    private Integer status;

    private Long userId;

    private String username;

    private Long locationId;

    private String locationName;

    private String workTitle;
}
