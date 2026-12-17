package com.scriptwander.controller;

import com.scriptwander.common.R;
import com.scriptwander.service.StatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 管理端统计
 */
@RestController
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/api/admin/stats/overview")
    public R<Map<String, Object>> overview() {
        return R.ok(statsService.overview());
    }

    @GetMapping("/api/admin/stats/checkins/trend")
    public R<List<Map<String, Object>>> trend(@RequestParam(defaultValue = "6") int months) {
        return R.ok(statsService.checkinTrend(months));
    }
}
