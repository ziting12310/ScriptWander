package com.scriptwander.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 打卡创建结果
 */
@Data
@AllArgsConstructor
public class CheckinCreatedVO {

    private Long id;

    private Long locationId;

    private LocalDateTime checkinTime;

    private List<String> images;
}
