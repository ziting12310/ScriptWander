package com.scriptwander.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 个人活跃度统计
 */
@Data
@AllArgsConstructor
public class UserStatsVO {

    private long submissionTotal;

    private long submissionApproved;

    private long checkinTotal;

    private long workCount;
}
