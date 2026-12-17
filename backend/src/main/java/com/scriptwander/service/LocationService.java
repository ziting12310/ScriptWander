package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scriptwander.common.BizException;
import com.scriptwander.common.PageResult;
import com.scriptwander.dto.LocationDtos;
import com.scriptwander.entity.Checkin;
import com.scriptwander.entity.CheckinImage;
import com.scriptwander.entity.Location;
import com.scriptwander.entity.LocationWork;
import com.scriptwander.entity.User;
import com.scriptwander.entity.Work;
import com.scriptwander.mapper.CheckinImageMapper;
import com.scriptwander.mapper.CheckinMapper;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.LocationWorkMapper;
import com.scriptwander.mapper.UserMapper;
import com.scriptwander.mapper.WorkMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class LocationService {

    private final LocationMapper locationMapper;
    private final LocationWorkMapper locationWorkMapper;
    private final WorkMapper workMapper;
    private final CheckinMapper checkinMapper;
    private final CheckinImageMapper checkinImageMapper;
    private final UserMapper userMapper;

    public LocationService(LocationMapper locationMapper, LocationWorkMapper locationWorkMapper,
                           WorkMapper workMapper, CheckinMapper checkinMapper,
                           CheckinImageMapper checkinImageMapper, UserMapper userMapper) {
        this.locationMapper = locationMapper;
        this.locationWorkMapper = locationWorkMapper;
        this.workMapper = workMapper;
        this.checkinMapper = checkinMapper;
        this.checkinImageMapper = checkinImageMapper;
        this.userMapper = userMapper;
    }

    public PageResult<Map<String, Object>> page(Long workId, String keyword, String sort, long page, long size) {
        if (workId != null) {
            List<Location> all = locationMapper.selectOnlineByWork(workId);
            if (StringUtils.hasText(keyword)) {
                all = all.stream().filter(l -> contains(l.getName(), keyword) || contains(l.getDescription(), keyword)).toList();
            }
            int from = (int) Math.min((page - 1) * size, all.size());
            int to = (int) Math.min(from + size, all.size());
            List<Map<String, Object>> list = all.subList(from, to).stream().map(this::toSummary).toList();
            return PageResult.of(list, all.size(), page, size);
        }

        LambdaQueryWrapper<Location> wrapper = new LambdaQueryWrapper<Location>().eq(Location::getStatus, 1);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Location::getName, keyword).or().like(Location::getDescription, keyword));
        }
        if ("hot".equalsIgnoreCase(sort)) {
            wrapper.orderByDesc(Location::getCheckinCount).orderByDesc(Location::getHotness);
        } else {
            wrapper.orderByDesc(Location::getId);
        }
        Page<Location> p = locationMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(p.getRecords().stream().map(this::toSummary).toList(), p.getTotal(), page, size);
    }

    public Map<String, Object> detail(Long id) {
        Location location = locationMapper.selectById(id);
        if (location == null || location.getStatus() == null || location.getStatus() == 0) {
            throw BizException.notFound("点位不存在或已下架");
        }
        Map<String, Object> map = toSummary(location);
        map.put("reason", location.getReason());
        map.put("description", location.getDescription());
        map.put("submitterId", location.getSubmitterId());
        map.put("createdAt", location.getCreatedAt());

        List<Long> workIds = locationWorkMapper.selectList(
                        new LambdaQueryWrapper<LocationWork>().eq(LocationWork::getLocationId, id))
                .stream().map(LocationWork::getWorkId).toList();
        List<Map<String, Object>> works = new ArrayList<>();
        if (!workIds.isEmpty()) {
            for (Work work : workMapper.selectBatchIds(workIds)) {
                Map<String, Object> w = new LinkedHashMap<>();
                w.put("id", work.getId());
                w.put("title", work.getTitle());
                w.put("author", work.getAuthor());
                works.add(w);
            }
        }
        map.put("works", works);
        map.put("recentCheckins", recentCheckins(id, 5));
        return map;
    }

    public List<Map<String, Object>> map(Long workId, String bbox) {
        List<Location> locations;
        if (StringUtils.hasText(bbox)) {
            String[] parts = bbox.split(",");
            if (parts.length == 4) {
                double minLng = Double.parseDouble(parts[0]);
                double minLat = Double.parseDouble(parts[1]);
                double maxLng = Double.parseDouble(parts[2]);
                double maxLat = Double.parseDouble(parts[3]);
                locations = locationMapper.selectInBox(minLat, maxLat, minLng, maxLng);
            } else {
                throw BizException.badRequest("bbox 格式应为 minLng,minLat,maxLng,maxLat");
            }
        } else if (workId != null) {
            locations = locationMapper.selectOnlineByWork(workId);
        } else {
            locations = locationMapper.selectHot(500);
        }
        List<Map<String, Object>> list = new ArrayList<>();
        for (Location l : locations) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", l.getId());
            item.put("name", l.getName());
            item.put("latitude", l.getLatitude());
            item.put("longitude", l.getLongitude());
            item.put("checkinCount", l.getCheckinCount());
            item.put("sourceType", l.getSourceType());
            list.add(item);
        }
        return list;
    }

    public List<Map<String, Object>> hot(int limit) {
        return locationMapper.selectHot(limit).stream().map(this::toSummary).toList();
    }

    public PageResult<Map<String, Object>> checkins(Long locationId, long page, long size) {
        Location location = locationMapper.selectById(locationId);
        if (location == null) {
            throw BizException.notFound("点位不存在");
        }
        Page<Checkin> p = checkinMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Checkin>()
                        .eq(Checkin::getLocationId, locationId)
                        .eq(Checkin::getStatus, 1)
                        .orderByDesc(Checkin::getCheckinTime)
                        .orderByDesc(Checkin::getId));
        List<Map<String, Object>> list = p.getRecords().stream().map(this::toCheckinView).toList();
        return PageResult.of(list, p.getTotal(), page, size);
    }

    public PageResult<Map<String, Object>> adminPage(String keyword, Long workId, Integer status, long page, long size) {
        if (workId != null) {
            List<Location> all = locationMapper.selectOnlineByWork(workId);
            if (status != null) {
                all = all.stream().filter(l -> status.equals(l.getStatus())).toList();
            }
            if (StringUtils.hasText(keyword)) {
                all = all.stream().filter(l -> contains(l.getName(), keyword)).toList();
            }
            int from = (int) Math.min((page - 1) * size, all.size());
            int to = (int) Math.min(from + size, all.size());
            return PageResult.of(all.subList(from, to).stream().map(this::toSummary).toList(), all.size(), page, size);
        }
        LambdaQueryWrapper<Location> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Location::getName, keyword);
        }
        if (status != null) {
            wrapper.eq(Location::getStatus, status);
        }
        wrapper.orderByDesc(Location::getId);
        Page<Location> p = locationMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(p.getRecords().stream().map(this::toSummary).toList(), p.getTotal(), page, size);
    }

    public void update(Long id, LocationDtos.LocationUpdateReq req) {
        Location location = locationMapper.selectById(id);
        if (location == null) {
            throw BizException.notFound("点位不存在");
        }
        location.setName(req.name());
        location.setLatitude(req.latitude());
        location.setLongitude(req.longitude());
        location.setDescription(req.description());
        if (StringUtils.hasText(req.coverUrl())) {
            location.setCoverUrl(req.coverUrl());
        }
        locationMapper.updateById(location);
    }

    public void changeStatus(Long id, Integer status) {
        Location location = locationMapper.selectById(id);
        if (location == null) {
            throw BizException.notFound("点位不存在");
        }
        location.setStatus(status != null && status == 1 ? 1 : 0);
        locationMapper.updateById(location);
    }

    public void markOfficial(Long id) {
        Location location = locationMapper.selectById(id);
        if (location == null) {
            throw BizException.notFound("点位不存在");
        }
        location.setSourceType(2);
        locationMapper.updateById(location);
    }

    public List<Map<String, Object>> recentCheckins(Long locationId, int limit) {
        List<Checkin> checkins = checkinMapper.selectList(new LambdaQueryWrapper<Checkin>()
                .eq(Checkin::getLocationId, locationId)
                .eq(Checkin::getStatus, 1)
                .orderByDesc(Checkin::getCheckinTime)
                .orderByDesc(Checkin::getId)
                .last("LIMIT " + limit));
        return checkins.stream().map(this::toCheckinView).toList();
    }

    private Map<String, Object> toCheckinView(Checkin checkin) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", checkin.getId());
        map.put("content", checkin.getContent());
        map.put("checkinTime", checkin.getCheckinTime());
        map.put("locationId", checkin.getLocationId());
        User user = userMapper.selectById(checkin.getUserId());
        Map<String, Object> userMap = new LinkedHashMap<>();
        userMap.put("id", checkin.getUserId());
        userMap.put("username", user == null ? "已注销用户" : user.getUsername());
        userMap.put("avatarUrl", user == null ? null : user.getAvatarUrl());
        map.put("user", userMap);
        List<String> images = checkinImageMapper.selectList(new LambdaQueryWrapper<CheckinImage>()
                        .eq(CheckinImage::getCheckinId, checkin.getId())
                        .orderByAsc(CheckinImage::getSortOrder))
                .stream().map(CheckinImage::getUrl).toList();
        map.put("images", images);
        return map;
    }

    private Map<String, Object> toSummary(Location location) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", location.getId());
        map.put("name", location.getName());
        map.put("latitude", location.getLatitude());
        map.put("longitude", location.getLongitude());
        map.put("coverUrl", location.getCoverUrl());
        map.put("checkinCount", location.getCheckinCount());
        map.put("hotness", location.getHotness());
        map.put("sourceType", location.getSourceType());
        map.put("status", location.getStatus());
        map.put("works", worksOf(location.getId()));
        return map;
    }

    private List<Map<String, Object>> worksOf(Long locationId) {
        List<Long> workIds = locationWorkMapper.selectList(
                        new LambdaQueryWrapper<LocationWork>().eq(LocationWork::getLocationId, locationId))
                .stream().map(LocationWork::getWorkId).toList();
        if (workIds.isEmpty()) {
            return List.of();
        }
        List<Map<String, Object>> list = new ArrayList<>();
        for (Work work : workMapper.selectBatchIds(workIds)) {
            Map<String, Object> w = new LinkedHashMap<>();
            w.put("id", work.getId());
            w.put("title", work.getTitle());
            list.add(w);
        }
        return list;
    }

    private boolean contains(String text, String keyword) {
        return text != null && text.contains(keyword);
    }
}
