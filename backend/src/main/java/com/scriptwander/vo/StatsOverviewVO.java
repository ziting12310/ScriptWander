package com.scriptwander.vo;

import lombok.Data;

/**
 * 后台数据概览（api-spec 十、统计模块）
 */
@Data
public class StatsOverviewVO {

    /** 作品总数（含下架） */
    private long workCount;

    /** 上线点位数 */
    private long locationCount;

    /** 注册用户数 */
    private long userCount;

    /** 打卡总数（正常状态） */
    private long checkinCount;

    /** 待审核总数 = 待审投稿 + 待审自建路线 */
    private long pendingCount;

    /** 已发布路线数 */
    private long routeCount;

    /** 待审投稿数（概览卡片拆解用） */
    private long pendingSubmissionCount;

    /** 待审自建路线数（概览卡片拆解用） */
    private long pendingRouteCount;
}
