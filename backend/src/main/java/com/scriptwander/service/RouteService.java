package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scriptwander.common.PageQuery;
import com.scriptwander.common.PageResult;
import com.scriptwander.common.ResultCode;
import com.scriptwander.dto.AdminRouteQuery;
import com.scriptwander.dto.MyRouteQuery;
import com.scriptwander.dto.OfficialRouteRequest;
import com.scriptwander.dto.RouteDraftRequest;
import com.scriptwander.dto.RouteQuery;
import com.scriptwander.dto.RouteStopRequest;
import com.scriptwander.entity.AppUser;
import com.scriptwander.entity.Checkin;
import com.scriptwander.entity.Location;
import com.scriptwander.entity.Route;
import com.scriptwander.entity.RouteStop;
import com.scriptwander.entity.UserFavorite;
import com.scriptwander.entity.UserRouteView;
import com.scriptwander.entity.Work;
import com.scriptwander.exception.BusinessException;
import com.scriptwander.mapper.AppUserMapper;
import com.scriptwander.mapper.CheckinMapper;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.RouteMapper;
import com.scriptwander.mapper.RouteStopMapper;
import com.scriptwander.mapper.UserRouteViewMapper;
import com.scriptwander.mapper.WorkMapper;
import com.scriptwander.vo.AdminRouteBriefVO;
import com.scriptwander.vo.MyRouteVO;
import com.scriptwander.vo.RouteBriefVO;
import com.scriptwander.vo.RouteCreatedVO;
import com.scriptwander.vo.RouteDetailVO;
import com.scriptwander.vo.RouteDraftDetailVO;
import com.scriptwander.vo.RouteProgressVO;
import com.scriptwander.vo.RouteStopVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 路线业务：路线是点位的有序编排层，本身不是打卡对象；完成度实时聚合
 */
@Service
@RequiredArgsConstructor
public class RouteService {

    private static final int STATUS_DRAFT = 0;

    private static final int STATUS_PENDING = 1;

    private static final int STATUS_PUBLISHED = 2;

    private static final int STATUS_REJECTED = 3;

    private static final int STATUS_WITHDRAWN = 4;

    private static final int STATUS_OFFLINE = 5;

    private static final int SOURCE_OFFICIAL = 1;

    private static final int SOURCE_USER = 2;

    private static final int LOCATION_ONLINE = 1;

    private static final int CHECKIN_NORMAL = 1;

    private static final int WORK_ONLINE = 1;

    private static final int MIN_PUBLISH_STOPS = 2;

    private static final int MAX_STOPS = 20;

    private final RouteMapper routeMapper;

    private final RouteStopMapper routeStopMapper;

    private final LocationMapper locationMapper;

    private final WorkMapper workMapper;

    private final CheckinMapper checkinMapper;

    private final AppUserMapper appUserMapper;

    private final UserRouteViewMapper userRouteViewMapper;

    private final InteractionService interactionService;

    private static final String ROLE_ADMIN = "ADMIN";

    public PageResult<RouteBriefVO> pagePublished(RouteQuery query, Long userId) {
        Integer sourceType = resolveSourceType(query.getSourceType());
        Page<Route> page = routeMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                new LambdaQueryWrapper<Route>()
                        .eq(Route::getStatus, STATUS_PUBLISHED)
                        .eq(query.getWorkId() != null, Route::getWorkId, query.getWorkId())
                        .like(StringUtils.hasText(query.getKeyword()), Route::getName, query.getKeyword())
                        .eq(sourceType != null, Route::getSourceType, sourceType)
                        .orderByAsc(Route::getSourceType)
                        .orderByDesc(Route::getCreatedAt)
                        .orderByDesc(Route::getId));
        Map<Long, String> workTitles = workTitles(page.getRecords().stream()
                .map(Route::getWorkId).distinct().toList());
        List<RouteBriefVO> list = page.getRecords().stream()
                .map(route -> RouteBriefVO.of(route, workTitles.get(route.getWorkId())))
                .toList();
        Set<Long> favorited = interactionService.favoritedRouteIds(userId,
                list.stream().map(RouteBriefVO::getId).toList());
        list.forEach(vo -> vo.setFavorited(favorited.contains(vo.getId())));
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 某位书友的收藏列表（B 档公开主页 / 个人中心共用）
     * <p>按收藏时间倒序，已下架路线不展示（总数仍按真实收藏计）；favorited 按查看人计算</p>
     */
    public PageResult<RouteBriefVO> pageFavorites(Long ownerId, Long viewerId, PageQuery query) {
        List<UserFavorite> favorites = interactionService.favoritesOf(ownerId);
        int total = favorites.size();
        int size = (int) Math.max(query.getSize(), 1);
        int current = (int) Math.max(query.getPage(), 1);
        int from = Math.min((current - 1) * size, total);
        int to = Math.min(from + size, total);
        List<Long> ids = favorites.subList(from, to).stream().map(UserFavorite::getRouteId).toList();
        if (ids.isEmpty()) {
            return PageResult.of(List.of(), total, current, size);
        }
        Map<Long, Route> routes = routeMapper.selectBatchIds(ids).stream()
                .filter(route -> Integer.valueOf(STATUS_PUBLISHED).equals(route.getStatus()))
                .collect(Collectors.toMap(Route::getId, route -> route));
        Map<Long, String> workTitles = workTitles(routes.values().stream()
                .map(Route::getWorkId).distinct().toList());
        Set<Long> favoritedIds = interactionService.favoritedRouteIds(viewerId, ids);
        List<RouteBriefVO> list = ids.stream()
                .map(routes::get)
                .filter(Objects::nonNull)
                .map(route -> {
                    RouteBriefVO vo = RouteBriefVO.of(route, workTitles.get(route.getWorkId()));
                    vo.setFavorited(favoritedIds.contains(route.getId()));
                    return vo;
                })
                .toList();
        return PageResult.of(list, total, current, size);
    }

    /**
     * 我浏览过的路线（个人主页「探访进度」数据源，按最近浏览时间倒序）
     * <p>只返回仍处于已发布状态的路线，已下架的不再展示；总数仍按浏览记录计</p>
     */
    public PageResult<RouteBriefVO> pageViewed(Long userId, PageQuery query) {
        List<UserRouteView> views = userRouteViewMapper.selectList(new LambdaQueryWrapper<UserRouteView>()
                .eq(UserRouteView::getUserId, userId)
                .orderByDesc(UserRouteView::getViewedAt)
                .orderByDesc(UserRouteView::getId));
        int total = views.size();
        int size = (int) Math.max(query.getSize(), 1);
        int current = (int) Math.max(query.getPage(), 1);
        int from = Math.min((current - 1) * size, total);
        int to = Math.min(from + size, total);
        List<Long> ids = views.subList(from, to).stream().map(UserRouteView::getRouteId).toList();
        if (ids.isEmpty()) {
            return PageResult.of(List.of(), total, current, size);
        }
        Map<Long, Route> routes = routeMapper.selectBatchIds(ids).stream()
                .filter(route -> Integer.valueOf(STATUS_PUBLISHED).equals(route.getStatus()))
                .collect(Collectors.toMap(Route::getId, route -> route));
        Map<Long, String> workTitles = workTitles(routes.values().stream()
                .map(Route::getWorkId).distinct().toList());
        Set<Long> favoritedIds = interactionService.favoritedRouteIds(userId, ids);
        List<RouteBriefVO> list = ids.stream()
                .map(routes::get)
                .filter(Objects::nonNull)
                .map(route -> {
                    RouteBriefVO vo = RouteBriefVO.of(route, workTitles.get(route.getWorkId()));
                    vo.setFavorited(favoritedIds.contains(route.getId()));
                    return vo;
                })
                .toList();
        return PageResult.of(list, total, current, size);
    }

    /**
     * 记录浏览：同一书友同一路线只保留一行，重复浏览刷新最近浏览时间
     */
    private void recordView(Long userId, Long routeId) {
        LocalDateTime now = LocalDateTime.now();
        UserRouteView existed = userRouteViewMapper.selectOne(new LambdaQueryWrapper<UserRouteView>()
                .eq(UserRouteView::getUserId, userId)
                .eq(UserRouteView::getRouteId, routeId));
        if (existed == null) {
            UserRouteView view = new UserRouteView();
            view.setUserId(userId);
            view.setRouteId(routeId);
            view.setViewedAt(now);
            userRouteViewMapper.insert(view);
            return;
        }
        UserRouteView update = new UserRouteView();
        update.setId(existed.getId());
        update.setViewedAt(now);
        userRouteViewMapper.updateById(update);
    }

    /**
     * 某位书友已发布的自建路线（B 档公开主页）
     */
    public PageResult<RouteBriefVO> pageByCreator(Long creatorId, Long viewerId, PageQuery query) {
        Page<Route> page = routeMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                new LambdaQueryWrapper<Route>()
                        .eq(Route::getStatus, STATUS_PUBLISHED)
                        .eq(Route::getSourceType, SOURCE_USER)
                        .eq(Route::getCreatorId, creatorId)
                        .orderByDesc(Route::getCreatedAt)
                        .orderByDesc(Route::getId));
        Map<Long, String> workTitles = workTitles(page.getRecords().stream()
                .map(Route::getWorkId).distinct().toList());
        List<RouteBriefVO> list = page.getRecords().stream()
                .map(route -> RouteBriefVO.of(route, workTitles.get(route.getWorkId())))
                .toList();
        Set<Long> favoritedIds = interactionService.favoritedRouteIds(viewerId,
                list.stream().map(RouteBriefVO::getId).toList());
        list.forEach(vo -> vo.setFavorited(favoritedIds.contains(vo.getId())));
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    public RouteDetailVO detail(Long id, Long userId) {
        Route route = requirePublished(id);
        if (userId != null) {
            recordView(userId, id);
        }
        RouteDetailVO vo = new RouteDetailVO();
        vo.fill(route, workTitleOf(route.getWorkId()));
        vo.setFavorited(userId != null
                && interactionService.favoritedRouteIds(userId, List.of(id)).contains(id));
        if (route.getCreatorId() != null) {
            AppUser creator = appUserMapper.selectById(route.getCreatorId());
            if (creator != null) {
                vo.setCreatorId(creator.getId());
                vo.setCreatorName(creator.getUsername());
            }
        }
        List<RouteStop> stops = stopsOf(id);
        Map<Long, Location> locations = onlineLocations(stops);
        Set<Long> checked = checkedLocationIds(userId, locations.keySet());
        List<RouteStopVO> stopVOs = new ArrayList<>();
        for (RouteStop stop : stops) {
            Location location = locations.get(stop.getLocationId());
            if (location == null) {
                continue;
            }
            RouteStopVO stopVO = new RouteStopVO();
            stopVO.setOrder(stop.getStopOrder());
            stopVO.setLocationId(location.getId());
            stopVO.setName(location.getName());
            stopVO.setLatitude(location.getLatitude());
            stopVO.setLongitude(location.getLongitude());
            stopVO.setNote(stop.getNote());
            stopVO.setChecked(checked.contains(location.getId()));
            stopVOs.add(stopVO);
        }
        vo.setStops(stopVOs);
        vo.setStopCount(stopVOs.size());
        return vo;
    }

    public RouteProgressVO progress(Long id, Long userId) {
        requirePublished(id);
        return progressOf(id, userId);
    }

    public PageResult<MyRouteVO> pageMine(Long userId, MyRouteQuery query) {
        Page<Route> page = routeMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                new LambdaQueryWrapper<Route>()
                        .eq(Route::getCreatorId, userId)
                        .eq(Route::getSourceType, SOURCE_USER)
                        .eq(query.getStatus() != null, Route::getStatus, query.getStatus())
                        .orderByDesc(Route::getCreatedAt)
                        .orderByDesc(Route::getId));
        Map<Long, String> workTitles = workTitles(page.getRecords().stream()
                .map(Route::getWorkId).distinct().toList());
        List<MyRouteVO> list = page.getRecords().stream().map(route -> {
            MyRouteVO vo = new MyRouteVO();
            vo.fill(route, workTitles.get(route.getWorkId()));
            vo.setStatus(route.getStatus());
            vo.setReviewComment(route.getReviewComment());
            vo.setProgress(progressOf(route.getId(), userId));
            return vo;
        }).toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 我的路线草稿详情：供草稿编辑页回填（含全部成员站点，已下架点位标记 offline）
     */
    public RouteDraftDetailVO draftDetail(Long userId, Long id) {
        Route route = routeMapper.selectById(id);
        if (route == null || !isUserRoute(route) || !userId.equals(route.getCreatorId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "路线不存在");
        }
        RouteDraftDetailVO vo = new RouteDraftDetailVO();
        vo.fill(route, workTitleOf(route.getWorkId()));
        vo.setStatus(route.getStatus());
        vo.setReviewComment(route.getReviewComment());
        List<RouteStop> stops = stopsOf(id);
        Map<Long, Location> locations = locationsOf(stops);
        List<RouteStopVO> stopVOs = new ArrayList<>();
        for (RouteStop stop : stops) {
            Location location = locations.get(stop.getLocationId());
            RouteStopVO stopVO = new RouteStopVO();
            stopVO.setOrder(stop.getStopOrder());
            stopVO.setLocationId(stop.getLocationId());
            stopVO.setNote(stop.getNote());
            stopVO.setChecked(false);
            if (location != null) {
                stopVO.setName(location.getName());
                stopVO.setLatitude(location.getLatitude());
                stopVO.setLongitude(location.getLongitude());
            }
            stopVO.setOffline(location == null
                    || !Integer.valueOf(LOCATION_ONLINE).equals(location.getStatus()));
            stopVOs.add(stopVO);
        }
        vo.setStops(stopVOs);
        vo.setStopCount(stopVOs.size());
        return vo;
    }

    @Transactional
    public RouteCreatedVO createDraft(Long userId, RouteDraftRequest request) {
        // 角色边界：自建路线属书友产出，管理员请使用后台的官方路线创建
        AppUser creator = appUserMapper.selectById(userId);
        if (creator == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        if (ROLE_ADMIN.equals(creator.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "管理员不参与自建路线，请使用书友账号");
        }
        requireOnlineWork(request.getWorkId());
        validateStops(request.getStops(), false);
        LocalDateTime now = LocalDateTime.now();
        Route route = new Route();
        route.setName(request.getName().trim());
        route.setWorkId(request.getWorkId());
        route.setSummary(request.getSummary());
        route.setSourceType(SOURCE_USER);
        route.setCreatorId(userId);
        route.setStatus(STATUS_DRAFT);
        route.setStopCount(request.getStops().size());
        route.setCreatedAt(now);
        route.setUpdatedAt(now);
        routeMapper.insert(route);
        saveStops(route.getId(), request.getStops(), now);
        return new RouteCreatedVO(route.getId(), route.getStatus());
    }

    @Transactional
    public void updateDraft(Long userId, Long id, RouteDraftRequest request) {
        Route route = requireOwnDraft(userId, id);
        requireOnlineWork(request.getWorkId());
        validateStops(request.getStops(), false);
        LocalDateTime now = LocalDateTime.now();
        route.setName(request.getName().trim());
        route.setWorkId(request.getWorkId());
        route.setSummary(request.getSummary());
        route.setStopCount(request.getStops().size());
        route.setUpdatedAt(now);
        routeMapper.updateById(route);
        routeStopMapper.delete(new LambdaQueryWrapper<RouteStop>().eq(RouteStop::getRouteId, id));
        saveStops(id, request.getStops(), now);
    }

    @Transactional
    public RouteCreatedVO submitDraft(Long userId, Long id) {
        Route route = requireOwnDraft(userId, id);
        int effectiveStops = effectiveStopCount(id);
        if (effectiveStops < MIN_PUBLISH_STOPS) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "路线至少需要 2 个有效成员点位");
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = routeMapper.update(null, new LambdaUpdateWrapper<Route>()
                .eq(Route::getId, id)
                .eq(Route::getStatus, STATUS_DRAFT)
                .set(Route::getStatus, STATUS_PENDING)
                .set(Route::getStopCount, effectiveStops)
                .set(Route::getUpdatedAt, now));
        if (updated == 0) {
            throw new BusinessException(ResultCode.STATUS_CONFLICT, "路线状态已变更，请刷新后重试");
        }
        return new RouteCreatedVO(id, STATUS_PENDING);
    }

    @Transactional
    public void withdrawDraft(Long userId, Long id) {
        Route route = routeMapper.selectById(id);
        if (route == null || !isUserRoute(route) || !userId.equals(route.getCreatorId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "路线不存在");
        }
        if (!Integer.valueOf(STATUS_PENDING).equals(route.getStatus())) {
            throw new BusinessException(ResultCode.STATUS_CONFLICT, "仅待审核的路线可撤回");
        }
        routeMapper.update(null, new LambdaUpdateWrapper<Route>()
                .eq(Route::getId, id)
                .eq(Route::getStatus, STATUS_PENDING)
                .set(Route::getStatus, STATUS_WITHDRAWN)
                .set(Route::getUpdatedAt, LocalDateTime.now()));
    }

    @Transactional
    public RouteCreatedVO createOfficial(Long adminId, OfficialRouteRequest request) {
        requireOnlineWork(request.getWorkId());
        validateStops(request.getStops(), true);
        LocalDateTime now = LocalDateTime.now();
        Route route = new Route();
        route.setName(request.getName().trim());
        route.setWorkId(request.getWorkId());
        route.setSummary(request.getSummary());
        route.setCoverUrl(request.getCoverUrl());
        route.setSourceType(SOURCE_OFFICIAL);
        route.setCreatorId(adminId);
        route.setStatus(STATUS_PUBLISHED);
        route.setStopCount(request.getStops().size());
        route.setCreatedAt(now);
        route.setUpdatedAt(now);
        routeMapper.insert(route);
        saveStops(route.getId(), request.getStops(), now);
        return new RouteCreatedVO(route.getId(), route.getStatus());
    }

    @Transactional
    public void updateOfficial(Long id, OfficialRouteRequest request) {
        Route route = requireOfficial(id);
        requireOnlineWork(request.getWorkId());
        validateStops(request.getStops(), true);
        LocalDateTime now = LocalDateTime.now();
        route.setName(request.getName().trim());
        route.setWorkId(request.getWorkId());
        route.setSummary(request.getSummary());
        route.setCoverUrl(request.getCoverUrl());
        route.setStopCount(request.getStops().size());
        route.setUpdatedAt(now);
        routeMapper.updateById(route);
        routeStopMapper.delete(new LambdaQueryWrapper<RouteStop>().eq(RouteStop::getRouteId, id));
        saveStops(id, request.getStops(), now);
    }

    @Transactional
    public void updateOfficialStatus(Long id, Integer status) {
        if (!Integer.valueOf(STATUS_PUBLISHED).equals(status) && !Integer.valueOf(STATUS_OFFLINE).equals(status)) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "状态仅支持 2 发布 / 5 下架");
        }
        requireOfficial(id);
        if (Integer.valueOf(STATUS_PUBLISHED).equals(status) && effectiveStopCount(id) < MIN_PUBLISH_STOPS) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "路线至少需要 2 个有效成员点位");
        }
        routeMapper.update(null, new LambdaUpdateWrapper<Route>()
                .eq(Route::getId, id)
                .set(Route::getStatus, status)
                .set(Route::getUpdatedAt, LocalDateTime.now()));
    }

    public PageResult<AdminRouteBriefVO> pagePending(PageQuery query) {
        Page<Route> page = routeMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                new LambdaQueryWrapper<Route>()
                        .eq(Route::getStatus, STATUS_PENDING)
                        .eq(Route::getSourceType, SOURCE_USER)
                        .orderByDesc(Route::getCreatedAt)
                        .orderByDesc(Route::getId));
        Map<Long, String> workTitles = workTitles(page.getRecords().stream()
                .map(Route::getWorkId).distinct().toList());
        Map<Long, String> creatorNames = creatorNames(page.getRecords().stream()
                .map(Route::getCreatorId).filter(Objects::nonNull).distinct().toList());
        List<AdminRouteBriefVO> list = page.getRecords().stream()
                .map(route -> AdminRouteBriefVO.of(route, workTitles.get(route.getWorkId()),
                        creatorNames.get(route.getCreatorId())))
                .toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 管理端官方路线列表：含已下架，支持关键字与状态筛选
     */
    public PageResult<AdminRouteBriefVO> pageOfficial(AdminRouteQuery query) {
        Page<Route> page = routeMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                new LambdaQueryWrapper<Route>()
                        .eq(Route::getSourceType, SOURCE_OFFICIAL)
                        .eq(query.getStatus() != null, Route::getStatus, query.getStatus())
                        .like(StringUtils.hasText(query.getKeyword()), Route::getName, query.getKeyword())
                        .orderByDesc(Route::getCreatedAt)
                        .orderByDesc(Route::getId));
        Map<Long, String> workTitles = workTitles(page.getRecords().stream()
                .map(Route::getWorkId).distinct().toList());
        Map<Long, String> creatorNames = creatorNames(page.getRecords().stream()
                .map(Route::getCreatorId).filter(Objects::nonNull).distinct().toList());
        List<AdminRouteBriefVO> list = page.getRecords().stream()
                .map(route -> AdminRouteBriefVO.of(route, workTitles.get(route.getWorkId()),
                        creatorNames.get(route.getCreatorId())))
                .toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 管理端路线详情：回填全部成员站点（含已下架点位，offline 标记），供编辑与审核查看
     */
    public RouteDraftDetailVO adminDetail(Long id) {
        Route route = routeMapper.selectById(id);
        if (route == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "路线不存在");
        }
        RouteDraftDetailVO vo = new RouteDraftDetailVO();
        vo.fill(route, workTitleOf(route.getWorkId()));
        vo.setStatus(route.getStatus());
        vo.setReviewComment(route.getReviewComment());
        List<RouteStop> stops = stopsOf(id);
        Map<Long, Location> locations = locationsOf(stops);
        List<RouteStopVO> stopVOs = new ArrayList<>();
        for (RouteStop stop : stops) {
            Location location = locations.get(stop.getLocationId());
            RouteStopVO stopVO = new RouteStopVO();
            stopVO.setOrder(stop.getStopOrder());
            stopVO.setLocationId(stop.getLocationId());
            stopVO.setNote(stop.getNote());
            stopVO.setChecked(false);
            if (location != null) {
                stopVO.setName(location.getName());
                stopVO.setLatitude(location.getLatitude());
                stopVO.setLongitude(location.getLongitude());
            }
            stopVO.setOffline(location == null
                    || !Integer.valueOf(LOCATION_ONLINE).equals(location.getStatus()));
            stopVOs.add(stopVO);
        }
        vo.setStops(stopVOs);
        vo.setStopCount(stopVOs.size());
        return vo;
    }

    @Transactional
    public void approve(Long reviewerId, Long id, String comment) {
        Route route = requirePendingRoute(id);
        if (effectiveStopCount(id) < MIN_PUBLISH_STOPS) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "路线至少需要 2 个有效成员点位");
        }
        LocalDateTime now = LocalDateTime.now();
        int updated = routeMapper.update(null, new LambdaUpdateWrapper<Route>()
                .eq(Route::getId, id)
                .eq(Route::getStatus, STATUS_PENDING)
                .set(Route::getStatus, STATUS_PUBLISHED)
                .set(Route::getReviewerId, reviewerId)
                .set(Route::getReviewedAt, now)
                .set(Route::getReviewComment, comment)
                .set(Route::getUpdatedAt, now));
        if (updated == 0) {
            throw new BusinessException(ResultCode.STATUS_CONFLICT, "路线状态已变更，请刷新后重试");
        }
    }

    @Transactional
    public void reject(Long reviewerId, Long id, String comment) {
        if (!StringUtils.hasText(comment)) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "请填写审核意见");
        }
        requirePendingRoute(id);
        LocalDateTime now = LocalDateTime.now();
        int updated = routeMapper.update(null, new LambdaUpdateWrapper<Route>()
                .eq(Route::getId, id)
                .eq(Route::getStatus, STATUS_PENDING)
                .set(Route::getStatus, STATUS_REJECTED)
                .set(Route::getReviewerId, reviewerId)
                .set(Route::getReviewedAt, now)
                .set(Route::getReviewComment, comment)
                .set(Route::getUpdatedAt, now));
        if (updated == 0) {
            throw new BusinessException(ResultCode.STATUS_CONFLICT, "路线状态已变更，请刷新后重试");
        }
    }

    private RouteProgressVO progressOf(Long routeId, Long userId) {
        List<RouteStop> stops = stopsOf(routeId);
        Map<Long, Location> locations = onlineLocations(stops);
        List<Long> validIds = locations.keySet().stream().sorted().toList();
        Set<Long> done = checkedLocationIds(userId, validIds);
        List<Long> doneIds = validIds.stream().filter(done::contains).toList();
        return new RouteProgressVO(routeId, doneIds.size(), validIds.size(), doneIds);
    }

    private Route requirePublished(Long id) {
        Route route = routeMapper.selectById(id);
        if (route == null || !Integer.valueOf(STATUS_PUBLISHED).equals(route.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "路线不存在或未发布");
        }
        return route;
    }

    private Route requireOfficial(Long id) {
        Route route = routeMapper.selectById(id);
        if (route == null || !Integer.valueOf(SOURCE_OFFICIAL).equals(route.getSourceType())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "官方路线不存在");
        }
        return route;
    }

    private Route requireOwnDraft(Long userId, Long id) {
        Route route = routeMapper.selectById(id);
        if (route == null || !isUserRoute(route) || !userId.equals(route.getCreatorId())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "路线不存在");
        }
        if (!Integer.valueOf(STATUS_DRAFT).equals(route.getStatus())) {
            throw new BusinessException(ResultCode.STATUS_CONFLICT, "仅草稿状态可编辑或提交");
        }
        return route;
    }

    private Route requirePendingRoute(Long id) {
        Route route = routeMapper.selectById(id);
        if (route == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "路线不存在");
        }
        if (!Integer.valueOf(STATUS_PENDING).equals(route.getStatus())
                || !Integer.valueOf(SOURCE_USER).equals(route.getSourceType())) {
            throw new BusinessException(ResultCode.STATUS_CONFLICT, "该路线不在待审核状态");
        }
        return route;
    }

    private boolean isUserRoute(Route route) {
        return Integer.valueOf(SOURCE_USER).equals(route.getSourceType());
    }

    private Work requireOnlineWork(Long workId) {
        Work work = workMapper.selectById(workId);
        if (work == null || !Integer.valueOf(WORK_ONLINE).equals(work.getStatus())) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "作品不存在或已下架");
        }
        return work;
    }

    private void validateStops(List<RouteStopRequest> stops, boolean requireMin) {
        if (stops == null || stops.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "路线至少需要 1 个成员点位");
        }
        if (stops.size() > MAX_STOPS) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "成员点位不能超过 " + MAX_STOPS + " 个");
        }
        if (requireMin && stops.size() < MIN_PUBLISH_STOPS) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "路线至少需要 2 个成员点位");
        }
        Set<Long> locationIds = new HashSet<>();
        Set<Integer> orders = new HashSet<>();
        for (RouteStopRequest stop : stops) {
            if (!locationIds.add(stop.getLocationId())) {
                throw new BusinessException(ResultCode.PARAM_INVALID, "同一点位不可重复添加");
            }
            if (!orders.add(stop.getOrder())) {
                throw new BusinessException(ResultCode.PARAM_INVALID, "站点顺序不可重复");
            }
        }
        long onlineCount = locationMapper.selectCount(new LambdaQueryWrapper<Location>()
                .in(Location::getId, locationIds)
                .eq(Location::getStatus, LOCATION_ONLINE));
        if (onlineCount < locationIds.size()) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "包含未上线的点位");
        }
    }

    private void saveStops(Long routeId, List<RouteStopRequest> stops, LocalDateTime now) {
        for (RouteStopRequest request : stops) {
            RouteStop stop = new RouteStop();
            stop.setRouteId(routeId);
            stop.setLocationId(request.getLocationId());
            stop.setStopOrder(request.getOrder());
            stop.setNote(request.getNote());
            stop.setCreatedAt(now);
            routeStopMapper.insert(stop);
        }
    }

    private int effectiveStopCount(Long routeId) {
        return onlineLocations(stopsOf(routeId)).size();
    }

    private List<RouteStop> stopsOf(Long routeId) {
        return routeStopMapper.selectList(new LambdaQueryWrapper<RouteStop>()
                .eq(RouteStop::getRouteId, routeId)
                .orderByAsc(RouteStop::getStopOrder)
                .orderByAsc(RouteStop::getId));
    }

    private Map<Long, Location> onlineLocations(List<RouteStop> stops) {
        if (stops.isEmpty()) {
            return Map.of();
        }
        List<Long> locationIds = stops.stream().map(RouteStop::getLocationId).distinct().toList();
        return locationMapper.selectList(new LambdaQueryWrapper<Location>()
                        .in(Location::getId, locationIds)
                        .eq(Location::getStatus, LOCATION_ONLINE))
                .stream().collect(Collectors.toMap(Location::getId, location -> location));
    }

    /**
     * 按 ID 批量取点位（不过滤上下架，草稿编辑需要看到已下架成员）
     */
    private Map<Long, Location> locationsOf(List<RouteStop> stops) {
        if (stops.isEmpty()) {
            return Map.of();
        }
        List<Long> locationIds = stops.stream().map(RouteStop::getLocationId).distinct().toList();
        return locationMapper.selectBatchIds(locationIds).stream()
                .collect(Collectors.toMap(Location::getId, location -> location));
    }

    private Set<Long> checkedLocationIds(Long userId, Collection<Long> locationIds) {
        if (userId == null || locationIds.isEmpty()) {
            return Set.of();
        }
        return checkinMapper.selectList(new LambdaQueryWrapper<Checkin>()
                        .eq(Checkin::getUserId, userId)
                        .eq(Checkin::getStatus, CHECKIN_NORMAL)
                        .in(Checkin::getLocationId, locationIds))
                .stream().map(Checkin::getLocationId).collect(Collectors.toSet());
    }

    private Integer resolveSourceType(String sourceType) {
        if (!StringUtils.hasText(sourceType)) {
            return null;
        }
        if ("official".equalsIgnoreCase(sourceType)) {
            return SOURCE_OFFICIAL;
        }
        if ("user".equalsIgnoreCase(sourceType)) {
            return SOURCE_USER;
        }
        throw new BusinessException(ResultCode.PARAM_INVALID, "sourceType 仅支持 official / user");
    }

    private Map<Long, String> workTitles(List<Long> workIds) {
        if (workIds.isEmpty()) {
            return Map.of();
        }
        return workMapper.selectBatchIds(workIds).stream()
                .collect(Collectors.toMap(Work::getId, Work::getTitle));
    }

    private String workTitleOf(Long workId) {
        Work work = workMapper.selectById(workId);
        return work == null ? null : work.getTitle();
    }

    private Map<Long, String> creatorNames(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return appUserMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(AppUser::getId, AppUser::getUsername));
    }
}
