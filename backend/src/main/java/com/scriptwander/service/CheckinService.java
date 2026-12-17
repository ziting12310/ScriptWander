package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scriptwander.common.BizException;
import com.scriptwander.common.GeoUtils;
import com.scriptwander.common.LoginUser;
import com.scriptwander.common.PageResult;
import com.scriptwander.dto.CheckinDtos;
import com.scriptwander.entity.Checkin;
import com.scriptwander.entity.CheckinImage;
import com.scriptwander.entity.Location;
import com.scriptwander.entity.LocationWork;
import com.scriptwander.entity.Submission;
import com.scriptwander.entity.User;
import com.scriptwander.entity.Work;
import com.scriptwander.mapper.CheckinImageMapper;
import com.scriptwander.mapper.CheckinMapper;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.LocationWorkMapper;
import com.scriptwander.mapper.SubmissionMapper;
import com.scriptwander.mapper.UserMapper;
import com.scriptwander.mapper.WorkMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 打卡：提交、我的打卡、删除、个人统计、打卡前校验
 * <p>打卡必须锚定单个已上线点位，路线不作为打卡对象。</p>
 */
@Service
public class CheckinService {

    /**
     * 打卡地理围栏半径（米），与产品文档中的 500 米围栏保持一致
     */
    private static final double FENCE_METERS = 500.0;

    /**
     * 同一用户同一地点的最小打卡间隔（秒），防止误触重复提交
     */
    private static final long MIN_INTERVAL_SECONDS = 60;

    private final CheckinMapper checkinMapper;
    private final CheckinImageMapper checkinImageMapper;
    private final LocationMapper locationMapper;
    private final LocationWorkMapper locationWorkMapper;
    private final WorkMapper workMapper;
    private final SubmissionMapper submissionMapper;
    private final UserMapper userMapper;

    public CheckinService(CheckinMapper checkinMapper, CheckinImageMapper checkinImageMapper,
                          LocationMapper locationMapper, LocationWorkMapper locationWorkMapper,
                          WorkMapper workMapper, SubmissionMapper submissionMapper, UserMapper userMapper) {
        this.checkinMapper = checkinMapper;
        this.checkinImageMapper = checkinImageMapper;
        this.locationMapper = locationMapper;
        this.locationWorkMapper = locationWorkMapper;
        this.workMapper = workMapper;
        this.submissionMapper = submissionMapper;
        this.userMapper = userMapper;
    }

    @Transactional
    public Map<String, Object> create(Long locationId, CheckinDtos.CheckinReq req, LoginUser current) {
        Location location = locationMapper.selectById(locationId);
        if (location == null || location.getStatus() == null || location.getStatus() == 0) {
            throw BizException.notFound("点位不存在或已下架");
        }
        if (current.isAdmin()) {
            throw BizException.forbidden("管理员账号不支持打卡");
        }
        if (req.images() == null || req.images().isEmpty()) {
            throw BizException.badRequest("请至少上传 1 张现场照片");
        }
        Checkin recent = checkinMapper.selectOne(new LambdaQueryWrapper<Checkin>()
                .eq(Checkin::getUserId, current.id())
                .eq(Checkin::getLocationId, locationId)
                .ge(Checkin::getCheckinTime, LocalDateTime.now().minusSeconds(MIN_INTERVAL_SECONDS))
                .last("LIMIT 1"));
        if (recent != null) {
            throw BizException.tooManyRequests("打卡过于频繁，请稍后再试");
        }

        Checkin checkin = new Checkin();
        checkin.setUserId(current.id());
        checkin.setLocationId(locationId);
        checkin.setContent(req.content());
        checkin.setStatus(1);
        checkin.setCheckinTime(LocalDateTime.now());
        checkinMapper.insert(checkin);

        int order = 0;
        List<String> images = new ArrayList<>();
        for (String url : req.images()) {
            CheckinImage image = new CheckinImage();
            image.setCheckinId(checkin.getId());
            image.setUrl(url);
            image.setSortOrder(order++);
            checkinImageMapper.insert(image);
            images.add(url);
        }

        location.setCheckinCount((location.getCheckinCount() == null ? 0 : location.getCheckinCount()) + 1);
        location.setHotness((location.getHotness() == null ? 0 : location.getHotness()) + 1);
        locationMapper.updateById(location);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", checkin.getId());
        result.put("locationId", locationId);
        result.put("checkinTime", checkin.getCheckinTime());
        result.put("images", images);
        return result;
    }

    public PageResult<Map<String, Object>> mine(Long userId, long page, long size) {
        Page<Checkin> p = checkinMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Checkin>()
                        .eq(Checkin::getUserId, userId)
                        .eq(Checkin::getStatus, 1)
                        .orderByDesc(Checkin::getCheckinTime)
                        .orderByDesc(Checkin::getId));
        List<Map<String, Object>> list = p.getRecords().stream().map(this::toMineView).toList();
        return PageResult.of(list, p.getTotal(), page, size);
    }

    @Transactional
    public void delete(Long id, Long userId) {
        Checkin checkin = checkinMapper.selectById(id);
        if (checkin == null || checkin.getStatus() == null || checkin.getStatus() == 0) {
            throw BizException.notFound("打卡记录不存在");
        }
        if (!userId.equals(checkin.getUserId())) {
            throw BizException.forbidden("只能删除自己的打卡记录");
        }
        checkinImageMapper.delete(new LambdaQueryWrapper<CheckinImage>().eq(CheckinImage::getCheckinId, id));
        checkinMapper.deleteById(id);

        Location location = locationMapper.selectById(checkin.getLocationId());
        if (location != null) {
            int count = location.getCheckinCount() == null ? 0 : location.getCheckinCount();
            location.setCheckinCount(Math.max(0, count - 1));
            locationMapper.updateById(location);
        }
    }

    public Map<String, Object> stats(Long userId) {
        long submissionTotal = submissionMapper.selectCount(new LambdaQueryWrapper<Submission>()
                .eq(Submission::getUserId, userId));
        long submissionApproved = submissionMapper.selectCount(new LambdaQueryWrapper<Submission>()
                .eq(Submission::getUserId, userId).eq(Submission::getStatus, 1));
        List<Checkin> checkins = checkinMapper.selectList(new LambdaQueryWrapper<Checkin>()
                .eq(Checkin::getUserId, userId).eq(Checkin::getStatus, 1));

        Set<Long> locationIds = new HashSet<>();
        checkins.forEach(c -> locationIds.add(c.getLocationId()));
        Set<Long> workIds = new HashSet<>();
        if (!locationIds.isEmpty()) {
            locationWorkMapper.selectList(new LambdaQueryWrapper<LocationWork>()
                            .in(LocationWork::getLocationId, locationIds))
                    .forEach(lw -> workIds.add(lw.getWorkId()));
        }

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("submissionTotal", submissionTotal);
        map.put("submissionApproved", submissionApproved);
        map.put("checkinTotal", checkins.size());
        map.put("workCount", workIds.size());
        return map;
    }

    /**
     * 打卡前置校验：点位是否上线、是否处于围栏内（未传坐标时只校验上线状态）
     */
    public Map<String, Object> eligibility(Long locationId, Double latitude, Double longitude) {
        Location location = locationMapper.selectById(locationId);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("eligible", false);
        map.put("distance", null);
        if (location == null) {
            map.put("reason", "点位不存在");
            return map;
        }
        if (location.getStatus() == null || location.getStatus() == 0) {
            map.put("reason", "点位已下架，暂不可打卡");
            return map;
        }
        if (latitude == null || longitude == null) {
            map.put("eligible", true);
            map.put("reason", "点位已上线，可打卡");
            return map;
        }
        double distance = GeoUtils.distanceMeters(latitude, longitude,
                location.getLatitude().doubleValue(), location.getLongitude().doubleValue());
        map.put("distance", Math.round(distance * 10) / 10.0);
        if (distance > FENCE_METERS) {
            map.put("reason", "距离点位约 " + Math.round(distance) + " 米，超出 " + (int) FENCE_METERS + " 米围栏");
            return map;
        }
        map.put("eligible", true);
        map.put("reason", "已进入点位围栏，可打卡");
        return map;
    }

    private Map<String, Object> toMineView(Checkin checkin) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", checkin.getId());
        map.put("content", checkin.getContent());
        map.put("checkinTime", checkin.getCheckinTime());
        map.put("locationId", checkin.getLocationId());

        Location location = locationMapper.selectById(checkin.getLocationId());
        Map<String, Object> locationMap = new LinkedHashMap<>();
        locationMap.put("id", checkin.getLocationId());
        locationMap.put("name", location == null ? "点位已删除" : location.getName());
        locationMap.put("status", location == null ? 0 : location.getStatus());
        map.put("location", locationMap);
        map.put("locationName", locationMap.get("name"));

        List<LocationWork> links = locationWorkMapper.selectList(new LambdaQueryWrapper<LocationWork>()
                .eq(LocationWork::getLocationId, checkin.getLocationId())
                .orderByDesc(LocationWork::getIsPrimary));
        String workTitle = null;
        if (!links.isEmpty()) {
            Work work = workMapper.selectById(links.get(0).getWorkId());
            workTitle = work == null ? null : work.getTitle();
        }
        map.put("workTitle", workTitle);

        User user = userMapper.selectById(checkin.getUserId());
        Map<String, Object> userMap = new LinkedHashMap<>();
        userMap.put("id", checkin.getUserId());
        userMap.put("username", user == null ? "已注销用户" : user.getUsername());
        userMap.put("avatarUrl", user == null ? null : user.getAvatarUrl());
        map.put("user", userMap);

        map.put("images", checkinImageMapper.selectList(new LambdaQueryWrapper<CheckinImage>()
                        .eq(CheckinImage::getCheckinId, checkin.getId())
                        .orderByAsc(CheckinImage::getSortOrder))
                .stream().map(CheckinImage::getUrl).toList());
        return map;
    }
}
