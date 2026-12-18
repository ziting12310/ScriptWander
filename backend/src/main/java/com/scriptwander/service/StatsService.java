package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.scriptwander.common.PageQuery;
import com.scriptwander.entity.AppUser;
import com.scriptwander.entity.Checkin;
import com.scriptwander.entity.Location;
import com.scriptwander.entity.Route;
import com.scriptwander.entity.Submission;
import com.scriptwander.entity.Work;
import com.scriptwander.mapper.AppUserMapper;
import com.scriptwander.mapper.CheckinMapper;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.RouteMapper;
import com.scriptwander.mapper.SubmissionMapper;
import com.scriptwander.mapper.WorkMapper;
import com.scriptwander.vo.CheckinTrendVO;
import com.scriptwander.vo.StatsOverviewVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 后台统计：概览卡片与月度打卡趋势
 */
@Service
@RequiredArgsConstructor
public class StatsService {

    private static final int STATUS_ONLINE = 1;

    private static final int CHECKIN_NORMAL = 1;

    private static final int SUBMISSION_PENDING = 0;

    private static final int ROUTE_PENDING = 1;

    private static final int ROUTE_PUBLISHED = 2;

    private static final int SOURCE_USER = 2;

    private static final int TREND_MONTHS_DEFAULT = 6;

    private static final int TREND_MONTHS_MAX = 24;

    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final WorkMapper workMapper;

    private final LocationMapper locationMapper;

    private final AppUserMapper appUserMapper;

    private final CheckinMapper checkinMapper;

    private final SubmissionMapper submissionMapper;

    private final RouteMapper routeMapper;

    public StatsOverviewVO overview() {
        StatsOverviewVO vo = new StatsOverviewVO();
        vo.setWorkCount(workMapper.selectCount(null));
        vo.setLocationCount(locationMapper.selectCount(new LambdaQueryWrapper<Location>()
                .eq(Location::getStatus, STATUS_ONLINE)));
        vo.setUserCount(appUserMapper.selectCount(new LambdaQueryWrapper<AppUser>()));
        vo.setCheckinCount(checkinMapper.selectCount(new LambdaQueryWrapper<Checkin>()
                .eq(Checkin::getStatus, CHECKIN_NORMAL)));
        long pendingSubmissions = submissionMapper.selectCount(new LambdaQueryWrapper<Submission>()
                .eq(Submission::getStatus, SUBMISSION_PENDING));
        long pendingRoutes = routeMapper.selectCount(new LambdaQueryWrapper<Route>()
                .eq(Route::getStatus, ROUTE_PENDING)
                .eq(Route::getSourceType, SOURCE_USER));
        vo.setPendingSubmissionCount(pendingSubmissions);
        vo.setPendingRouteCount(pendingRoutes);
        vo.setPendingCount(pendingSubmissions + pendingRoutes);
        vo.setRouteCount(routeMapper.selectCount(new LambdaQueryWrapper<Route>()
                .eq(Route::getStatus, ROUTE_PUBLISHED)));
        return vo;
    }

    /**
     * 近 N 个月打卡趋势，缺失月份补 0
     */
    public List<CheckinTrendVO> checkinTrend(Integer months) {
        int size = PageQuery.limit(months, TREND_MONTHS_DEFAULT, TREND_MONTHS_MAX);
        YearMonth start = YearMonth.now().minusMonths(size - 1L);
        Map<String, Long> counts = new HashMap<>();
        for (Map<String, Object> row : checkinMapper.selectMaps(new QueryWrapper<Checkin>()
                .select("DATE_FORMAT(checkin_time, '%Y-%m') AS month", "COUNT(*) AS total")
                .eq("status", CHECKIN_NORMAL)
                .ge("checkin_time", start.atDay(1).atStartOfDay())
                .groupBy("month"))) {
            Object month = row.get("month");
            if (month == null) {
                continue;
            }
            Object total = row.get("total");
            counts.put(String.valueOf(month), total instanceof Number number ? number.longValue() : 0L);
        }
        List<CheckinTrendVO> trend = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            String month = start.plusMonths(i).format(MONTH_FORMAT);
            trend.add(new CheckinTrendVO(month, counts.getOrDefault(month, 0L)));
        }
        return trend;
    }
}
