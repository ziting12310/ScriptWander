package com.scriptwander.vo;

import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 打卡记录（点位详情 / 我的打卡）
 */
@Data
public class CheckinVO {

    private Long id;

    private String content;

    private LocalDateTime checkinTime;

    private List<String> images;

    private CheckinUserVO user;
}
