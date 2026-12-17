package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scriptwander.entity.Checkin;
import com.scriptwander.entity.Location;
import com.scriptwander.entity.Route;
import com.scriptwander.entity.Submission;
import com.scriptwander.entity.User;
import com.scriptwander.entity.Work;
import com.scriptwander.mapper.CheckinMapper;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.RouteMapper;
import com.scriptwander.mapper.SubmissionMapper;
import com.scriptwander.mapper.UserMapper;
import com.scriptwander.mapper.WorkMapper;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理端统计：概览卡片与打卡趋势
 */
@Service
public class StatsService {

    private final WorkMapper workMapper;
    private final LocationMapper locationMapper;
    private final UserMapper userMapper;
    private final CheckinMapper checkinMapper;
    private final SubmissionMapper submissionMapper;
    private final RouteMapper routeMapper;

    public StatsService(WorkMapper workMapper, LocationMapper locationMapper, UserMapper userMapper,
                        CheckinMapper checkinMapper, SubmissionMapper submissionMapper, RouteMapper routeMapper) {
        this.workMapper = workMapper;
        this.locationMapper = locationMapper;
        this.userMapper = userMapper;
        this.checkinMapper = checkinMapper;
        this.submissionMapper = submissionMapper;
        this.routeMapper = routeMapper;
    }

    public Map<String, Object> overview() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("workCount", workMapper.selectCount(new LambdaQueryWrapper<Work>().eq(Work::getStatus, 1)));
        map.put("locationCount", locationMapper.selectCount(new LambdaQueryWrapper<Location>().eq(Location::getStatus, 1)));
        map.put("userCount", userMapper.selectCount(new LambdaQueryWrapper<User>()));
        map.put("checkinCount", checkinMapper.selectCount(new LambdaQueryWrapper<Checkin>().eq(Checkin::getStatus, 1)));
        map.put("pendingCount", submissionMapper.selectCount(new LambdaQueryWrapper<Submission>().eq(Submission::getStatus, 0)));
        map.put("routeCount", routeMapper.selectCount(new LambdaQueryWrapper<Route>().eq(Route::getStatus, 2)));
        return map;
    }

    public List<Map<String, Object>> checkinTrend(int months) {
        int safeMonths = months <= 0 ? 6 : Math.min(months, 24);
        return checkinMapper.selectMonthlyTrend(safeMonths);
    }
}
