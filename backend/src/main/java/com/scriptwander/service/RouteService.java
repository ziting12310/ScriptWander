package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scriptwander.common.BizException;
import com.scriptwander.common.LoginUser;
import com.scriptwander.common.PageResult;
import com.scriptwander.dto.RouteDtos;
import com.scriptwander.entity.Location;
import com.scriptwander.entity.Route;
import com.scriptwander.entity.RouteStop;
import com.scriptwander.entity.User;
import com.scriptwander.entity.Work;
import com.scriptwander.mapper.CheckinMapper;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.RouteMapper;
import com.scriptwander.mapper.RouteStopMapper;
import com.scriptwander.mapper.UserMapper;
import com.scriptwander.mapper.WorkMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 路线：点位的有序编排层，本身不是打卡对象。
 * <p>路线进度 x / N 由景点位已有的打卡记录实时聚合，N 自动剔除已下架成员。</p>
 */
@Service
public class RouteService {

    private static final int STATUS_DRAFT = 0;
    private static final int STATUS_PENDING = 1;
    private static final int STATUS_PUBLISHED = 2;
    private static final int STATUS_REJECTED = 3;
    private static final int STATUS_WITHDRAWN = 4;
    private static final int STATUS_OFFLINE = 5;
    private static final int SOURCE_OFFICIAL = 1;
    private static final int SOURCE_USER = 2;

    private final RouteMapper routeMapper;
    private final RouteStopMapper routeStopMapper;
    private final LocationMapper locationMapper;
    private final WorkMapper workMapper;
    private final CheckinMapper checkinMapper;
    private final UserMapper userMapper;

    public RouteService(RouteMapper routeMapper, RouteStopMapper routeStopMapper, LocationMapper locationMapper,
                        WorkMapper workMapper, CheckinMapper checkinMapper, UserMapper userMapper) {
        this.routeMapper = routeMapper;
        this.routeStopMapper = routeStopMapper;
        this.locationMapper = locationMapper;
        this.workMapper = workMapper;
        this.checkinMapper = checkinMapper;
        this.userMapper = userMapper;
    }

    /**
     * 已发布路线列表，官方路线排在前面
     */
    public PageResult<Map<String, Object>> page(Long workId, String keyword, String sourceType, long page, long size) {
        LambdaQueryWrapper<Route> wrapper = new LambdaQueryWrapper<Route>().eq(Route::getStatus, STATUS_PUBLISHED);
        if (workId != null) {
            wrapper.eq(Route::getWorkId, workId);
        }
        if ("official".equalsIgnoreCase(sourceType)) {
            wrapper.eq(Route::getSourceType, SOURCE_OFFICIAL);
        } else if ("user".equalsIgnoreCase(sourceType)) {
            wrapper.eq(Route::getSourceType, SOURCE_USER);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Route::getName, keyword).or().like(Route::getSummary, keyword));
        }
        wrapper.orderByAsc(Route::getSourceType).orderByDesc(Route::getId);
        Page<Route> p = routeMapper.selectPage(new Page<>(page, size), wrapper);
        List<Map<String, Object>> list = p.getRecords().stream().map(r -> toSummary(r, null)).toList();
        return PageResult.of(list, p.getTotal(), page, size);
    }

    /**
     * 路线详情：按 stop_order 升序返回成员；checked 仅登录用户返回本人是否已打卡该站
     */
    public Map<String, Object> detail(Long id, LoginUser current) {
        Route route = routeMapper.selectById(id);
        if (route == null) {
            throw BizException.notFound("路线不存在");
        }
        boolean visible = route.getStatus() != null && route.getStatus() == STATUS_PUBLISHED;
        if (!visible && (current == null || (!current.isAdmin() && !current.id().equals(route.getCreatorId())))) {
            throw BizException.notFound("路线不存在或未发布");
        }

        Set<Long> checkedIds = current == null ? Set.of()
                : new HashSet<>(checkinMapper.selectCheckedLocationIds(current.id()));
        List<RouteStop> stops = stopsOf(id);
        List<Long> locationIds = stops.stream().map(RouteStop::getLocationId).toList();
        Map<Long, Location> locationMap = locationsOf(locationIds);

        List<Map<String, Object>> stopViews = new ArrayList<>();
        for (RouteStop stop : stops) {
            Location location = locationMap.get(stop.getLocationId());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("order", stop.getStopOrder());
            item.put("locationId", stop.getLocationId());
            item.put("name", location == null ? "点位已删除" : location.getName());
            item.put("latitude", location == null ? null : location.getLatitude());
            item.put("longitude", location == null ? null : location.getLongitude());
            item.put("note", stop.getNote());
            item.put("checked", checkedIds.contains(stop.getLocationId()));
            item.put("offline", location == null || location.getStatus() == null || location.getStatus() == 0);
            stopViews.add(item);
        }

        Map<String, Object> map = toSummary(route, current == null ? null : current.id());
        map.put("stops", stopViews);
        return map;
    }

    /**
     * 本人完成度：completed / total，total 自动剔除已下架成员
     */
    public Map<String, Object> progress(Long routeId, Long userId) {
        Route route = routeMapper.selectById(routeId);
        if (route == null || route.getStatus() == null || route.getStatus() == 0) {
            throw BizException.notFound("路线不存在或未发布");
        }
        List<Long> locationIds = stopsOf(routeId).stream().map(RouteStop::getLocationId).toList();
        Map<Long, Location> locationMap = locationsOf(locationIds);
        Set<Long> checked = new HashSet<>(checkinMapper.selectCheckedLocationIds(userId));

        List<Long> validIds = locationIds.stream().filter(lid -> isOnline(locationMap.get(lid))).toList();
        List<Long> doneIds = validIds.stream().filter(checked::contains).toList();

        Map<String, Object> map = new LinkedHashMap<>();
        map.put("routeId", routeId);
        map.put("completed", doneIds.size());
        map.put("total", validIds.size());
        map.put("doneLocationIds", doneIds);
        return map;
    }

    /**
     * 个人中心"我的路线"：本人创建的草稿与自建路线，附带本人完成度
     */
    public PageResult<Map<String, Object>> myRoutes(Long userId, Integer status, long page, long size) {
        LambdaQueryWrapper<Route> wrapper = new LambdaQueryWrapper<Route>().eq(Route::getCreatorId, userId);
        if (status != null) {
            wrapper.eq(Route::getStatus, status);
        }
        wrapper.orderByDesc(Route::getId);
        Page<Route> p = routeMapper.selectPage(new Page<>(page, size), wrapper);
        List<Map<String, Object>> list = p.getRecords().stream()
                .map(r -> toSummary(r, userId))
                .toList();
        return PageResult.of(list, p.getTotal(), page, size);
    }

    @Transactional
    public Map<String, Object> createDraft(RouteDtos.RouteReq req, Long userId) {
        requireWork(req.workId());
        List<RouteDtos.StopReq> stopReqs = normalize(req.stops());

        Route route = new Route();
        route.setName(req.name());
        route.setWorkId(req.workId());
        route.setSummary(req.summary());
        route.setCoverUrl(req.coverUrl());
        route.setSourceType(SOURCE_USER);
        route.setCreatorId(userId);
        route.setStatus(STATUS_DRAFT);
        route.setStopCount(stopReqs.size());
        routeMapper.insert(route);
        saveStops(route.getId(), stopReqs);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", route.getId());
        result.put("status", route.getStatus());
        return result;
    }

    @Transactional
    public void updateDraft(Long id, RouteDtos.RouteReq req, Long userId) {
        Route route = requireOwnRoute(id, userId);
        if (route.getStatus() != STATUS_DRAFT && route.getStatus() != STATUS_REJECTED
                && route.getStatus() != STATUS_WITHDRAWN) {
            throw BizException.badRequest("已提交审核或已发布的路线不可编辑");
        }
        requireWork(req.workId());
        List<RouteDtos.StopReq> stopReqs = normalize(req.stops());

        route.setName(req.name());
        route.setWorkId(req.workId());
        route.setSummary(req.summary());
        route.setCoverUrl(req.coverUrl());
        route.setStopCount(stopReqs.size());
        route.setStatus(STATUS_DRAFT);
        routeMapper.updateById(route);

        routeStopMapper.delete(new LambdaQueryWrapper<RouteStop>().eq(RouteStop::getRouteId, id));
        saveStops(id, stopReqs);
    }

    public Map<String, Object> submitDraft(Long id, Long userId) {
        Route route = requireOwnRoute(id, userId);
        if (route.getStatus() != STATUS_DRAFT && route.getStatus() != STATUS_REJECTED
                && route.getStatus() != STATUS_WITHDRAWN) {
            throw BizException.conflict("当前状态不可提交审核");
        }
        long valid = validStopCount(id);
        if (valid < 2) {
            throw BizException.badRequest("有效成员少于 2 个，无法提交发布");
        }
        route.setStatus(STATUS_PENDING);
        route.setReviewComment(null);
        route.setReviewerId(null);
        route.setReviewedAt(null);
        routeMapper.updateById(route);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", route.getId());
        result.put("status", route.getStatus());
        return result;
    }

    public void withdrawDraft(Long id, Long userId) {
        Route route = requireOwnRoute(id, userId);
        if (route.getStatus() == null || route.getStatus() != STATUS_PENDING) {
            throw BizException.conflict("仅待审核的路线可以撤回");
        }
        route.setStatus(STATUS_WITHDRAWN);
        routeMapper.updateById(route);
    }

    /**
     * 管理端：直接创建官方路线并发布，不经过审核队列
     */
    @Transactional
    public Long adminCreate(RouteDtos.RouteReq req, Long adminId) {
        requireWork(req.workId());
        List<RouteDtos.StopReq> stopReqs = normalize(req.stops());

        Route route = new Route();
        route.setName(req.name());
        route.setWorkId(req.workId());
        route.setSummary(req.summary());
        route.setCoverUrl(req.coverUrl());
        route.setSourceType(SOURCE_OFFICIAL);
        route.setCreatorId(adminId);
        route.setStatus(STATUS_PUBLISHED);
        route.setStopCount(stopReqs.size());
        routeMapper.insert(route);
        saveStops(route.getId(), stopReqs);
        return route.getId();
    }

    @Transactional
    public void adminUpdate(Long id, RouteDtos.RouteReq req) {
        Route route = routeMapper.selectById(id);
        if (route == null) {
            throw BizException.notFound("路线不存在");
        }
        requireWork(req.workId());
        List<RouteDtos.StopReq> stopReqs = normalize(req.stops());

        route.setName(req.name());
        route.setWorkId(req.workId());
        route.setSummary(req.summary());
        route.setCoverUrl(req.coverUrl());
        route.setStopCount(stopReqs.size());
        routeMapper.updateById(route);

        routeStopMapper.delete(new LambdaQueryWrapper<RouteStop>().eq(RouteStop::getRouteId, id));
        saveStops(id, stopReqs);
    }

    public void adminChangeStatus(Long id, Integer status) {
        Route route = routeMapper.selectById(id);
        if (route == null) {
            throw BizException.notFound("路线不存在");
        }
        if (status == null || (status != STATUS_PUBLISHED && status != STATUS_OFFLINE)) {
            throw BizException.badRequest("路线状态仅支持 2 已发布或 5 已下架");
        }
        route.setStatus(status);
        routeMapper.updateById(route);
    }

    public PageResult<Map<String, Object>> pending(long page, long size) {
        Page<Route> p = routeMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Route>()
                        .eq(Route::getStatus, STATUS_PENDING)
                        .eq(Route::getSourceType, SOURCE_USER)
                        .orderByAsc(Route::getUpdatedAt));
        List<Map<String, Object>> list = p.getRecords().stream().map(r -> toSummary(r, null)).toList();
        return PageResult.of(list, p.getTotal(), page, size);
    }

    public void approve(Long id, String comment, Long adminId) {
        Route route = routeMapper.selectById(id);
        if (route == null) {
            throw BizException.notFound("路线不存在");
        }
        if (route.getStatus() == null || route.getStatus() != STATUS_PENDING) {
            throw BizException.conflict("该路线不在待审核状态");
        }
        if (validStopCount(id) < 2) {
            throw BizException.conflict("有效成员少于 2 个，无法通过审核");
        }
        route.setStatus(STATUS_PUBLISHED);
        route.setReviewComment(comment);
        route.setReviewerId(adminId);
        route.setReviewedAt(LocalDateTime.now());
        routeMapper.updateById(route);
    }

    public void reject(Long id, String comment, Long adminId) {
        if (!StringUtils.hasText(comment)) {
            throw BizException.badRequest("拒绝时必须填写审核意见");
        }
        Route route = routeMapper.selectById(id);
        if (route == null) {
            throw BizException.notFound("路线不存在");
        }
        if (route.getStatus() == null || route.getStatus() != STATUS_PENDING) {
            throw BizException.conflict("该路线不在待审核状态");
        }
        route.setStatus(STATUS_REJECTED);
        route.setReviewComment(comment);
        route.setReviewerId(adminId);
        route.setReviewedAt(LocalDateTime.now());
        routeMapper.updateById(route);
    }

    /**
     * 管理端路线列表（含草稿、下架等全部状态）
     */
    public PageResult<Map<String, Object>> adminPage(Integer status, Long workId, String keyword, long page, long size) {
        LambdaQueryWrapper<Route> wrapper = new LambdaQueryWrapper<>();
        if (status != null) {
            wrapper.eq(Route::getStatus, status);
        }
        if (workId != null) {
            wrapper.eq(Route::getWorkId, workId);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Route::getName, keyword);
        }
        wrapper.orderByDesc(Route::getId);
        Page<Route> p = routeMapper.selectPage(new Page<>(page, size), wrapper);
        List<Map<String, Object>> list = p.getRecords().stream().map(r -> toSummary(r, null)).toList();
        return PageResult.of(list, p.getTotal(), page, size);
    }

    /**
     * 排序并校验成员：仅允许已上线点位、不可重复，order 归一化为 1..n
     */
    private List<RouteDtos.StopReq> normalize(List<RouteDtos.StopReq> stops) {
        if (stops == null || stops.isEmpty()) {
            throw BizException.badRequest("路线至少需要 2 个点位");
        }
        if (stops.size() > 20) {
            throw BizException.badRequest("单条路线最多 20 个点位");
        }
        List<RouteDtos.StopReq> sorted = new ArrayList<>(stops);
        sorted.sort(Comparator.comparingInt(s -> s.order() == null ? 0 : s.order()));

        Set<Long> seen = new HashSet<>();
        List<RouteDtos.StopReq> result = new ArrayList<>();
        int order = 1;
        for (RouteDtos.StopReq stop : sorted) {
            if (stop.locationId() == null) {
                throw BizException.badRequest("成员点位不能为空");
            }
            Location location = locationMapper.selectById(stop.locationId());
            if (location == null) {
                throw BizException.badRequest("路线中的点位不存在");
            }
            if (location.getStatus() == null || location.getStatus() == 0) {
                throw BizException.badRequest("点位「" + location.getName() + "」未上线，不能加入路线");
            }
            if (!seen.add(stop.locationId())) {
                throw BizException.badRequest("路线内不能重复加入同一点位");
            }
            result.add(new RouteDtos.StopReq(stop.locationId(), order++, stop.note()));
        }
        if (result.size() < 2) {
            throw BizException.badRequest("路线至少需要 2 个点位");
        }
        return result;
    }

    private void saveStops(Long routeId, List<RouteDtos.StopReq> stops) {
        for (RouteDtos.StopReq stop : stops) {
            RouteStop entity = new RouteStop();
            entity.setRouteId(routeId);
            entity.setLocationId(stop.locationId());
            entity.setStopOrder(stop.order());
            entity.setNote(stop.note());
            routeStopMapper.insert(entity);
        }
    }

    private long validStopCount(Long routeId) {
        List<Long> locationIds = stopsOf(routeId).stream().map(RouteStop::getLocationId).toList();
        Map<Long, Location> locationMap = locationsOf(locationIds);
        return locationIds.stream().filter(id -> isOnline(locationMap.get(id))).count();
    }

    private List<RouteStop> stopsOf(Long routeId) {
        return routeStopMapper.selectList(new LambdaQueryWrapper<RouteStop>()
                .eq(RouteStop::getRouteId, routeId)
                .orderByAsc(RouteStop::getStopOrder));
    }

    private Map<Long, Location> locationsOf(List<Long> locationIds) {
        Map<Long, Location> map = new HashMap<>();
        if (locationIds.isEmpty()) {
            return map;
        }
        for (Location location : locationMapper.selectBatchIds(locationIds)) {
            map.put(location.getId(), location);
        }
        return map;
    }

    private boolean isOnline(Location location) {
        return location != null && location.getStatus() != null && location.getStatus() == 1;
    }

    private void requireWork(Long workId) {
        Work work = workMapper.selectById(workId);
        if (work == null || work.getStatus() == null || work.getStatus() == 0) {
            throw BizException.badRequest("作品不存在或已下架");
        }
    }

    private Route requireOwnRoute(Long id, Long userId) {
        Route route = routeMapper.selectById(id);
        if (route == null) {
            throw BizException.notFound("路线不存在");
        }
        if (!userId.equals(route.getCreatorId())) {
            throw BizException.forbidden("只能操作自己创建的路线");
        }
        return route;
    }

    private String workTitle(Long workId) {
        Work work = workMapper.selectById(workId);
        return work == null ? "未知作品" : work.getTitle();
    }

    /**
     * @param viewerId 传入当前用户时附带本人完成度，游客传 null
     */
    private Map<String, Object> toSummary(Route route, Long viewerId) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", route.getId());
        map.put("name", route.getName());
        map.put("workId", route.getWorkId());
        map.put("workTitle", workTitle(route.getWorkId()));
        map.put("summary", route.getSummary());
        map.put("sourceType", route.getSourceType());
        map.put("coverUrl", route.getCoverUrl());
        map.put("stopCount", route.getStopCount());
        map.put("status", route.getStatus());
        map.put("reviewComment", route.getReviewComment());
        map.put("createdAt", route.getCreatedAt());
        if (route.getCreatorId() != null) {
            User creator = userMapper.selectById(route.getCreatorId());
            map.put("creatorName", creator == null ? null : creator.getUsername());
        }
        if (viewerId != null) {
            map.put("progress", progressOf(route, viewerId));
        }
        return map;
    }

    private Map<String, Object> progressOf(Route route, Long userId) {
        List<Long> locationIds = stopsOf(route.getId()).stream().map(RouteStop::getLocationId).toList();
        Map<Long, Location> locationMap = locationsOf(locationIds);
        Set<Long> checked = new HashSet<>(checkinMapper.selectCheckedLocationIds(userId));
        List<Long> valid = locationIds.stream().filter(id -> isOnline(locationMap.get(id))).toList();
        long completed = valid.stream().filter(checked::contains).count();

        Map<String, Object> progress = new LinkedHashMap<>();
        progress.put("completed", completed);
        progress.put("total", valid.size());
        return progress;
    }
}
