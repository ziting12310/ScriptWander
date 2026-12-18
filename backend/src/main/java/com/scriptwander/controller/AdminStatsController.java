package com.scriptwander.controller;

import com.scriptwander.common.Result;
import com.scriptwander.service.StatsService;
import com.scriptwander.vo.CheckinTrendVO;
import com.scriptwander.vo.StatsOverviewVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 统计接口（管理员）
 */
@Tag(name = "统计")
@RestController
@RequestMapping("/admin/stats")
@RequiredArgsConstructor
public class AdminStatsController {

    private final StatsService statsService;

    @Operation(summary = "后台概览卡片")
    @GetMapping("/overview")
    public Result<StatsOverviewVO> overview() {
        return Result.ok(statsService.overview());
    }

    @Operation(summary = "月度打卡趋势（默认近 6 个月）")
    @GetMapping("/checkins/trend")
    public Result<List<CheckinTrendVO>> checkinTrend(@RequestParam(required = false) Integer months) {
        return Result.ok(statsService.checkinTrend(months));
    }
}
