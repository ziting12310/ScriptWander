package com.scriptwander.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 打卡前置校验结果
 */
@Data
@AllArgsConstructor
public class CheckinEligibilityVO {

    private boolean eligible;

    private String reason;

    /**
     * 与点位距离（米），未提供坐标时为 null
     */
    private Double distance;
}
