package com.scriptwander.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 月度打卡趋势点
 */
@Data
@AllArgsConstructor
public class CheckinTrendVO {

    /** 月份，格式 yyyy-MM */
    private String month;

    private long count;
}
