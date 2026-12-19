package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scriptwander.common.PageQuery;
import com.scriptwander.common.PageResult;
import com.scriptwander.common.ResultCode;
import com.scriptwander.dto.AdminLocationQuery;
import com.scriptwander.dto.LocationQuery;
import com.scriptwander.dto.LocationUpdateRequest;
import com.scriptwander.entity.AppUser;
import com.scriptwander.entity.Checkin;
import com.scriptwander.entity.CheckinImage;
import com.scriptwander.entity.Location;
import com.scriptwander.entity.LocationTag;
import com.scriptwander.entity.LocationWork;
import com.scriptwander.entity.Tag;
import com.scriptwander.entity.Work;
import com.scriptwander.exception.BusinessException;
import com.scriptwander.mapper.AppUserMapper;
import com.scriptwander.mapper.CheckinImageMapper;
import com.scriptwander.mapper.CheckinMapper;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.LocationTagMapper;
import com.scriptwander.mapper.LocationWorkMapper;
import com.scriptwander.mapper.TagMapper;
import com.scriptwander.mapper.WorkMapper;
import com.scriptwander.util.SecurityUtils;
import com.scriptwander.vo.AdminLocationVO;
import com.scriptwander.vo.CheckinUserVO;
import com.scriptwander.vo.CheckinVO;
import com.scriptwander.vo.CityOptionVO;
import com.scriptwander.vo.LocationBriefVO;
import com.scriptwander.vo.LocationDetailVO;
import com.scriptwander.vo.LocationMapVO;
import com.scriptwander.vo.TagVO;
import com.scriptwander.vo.WorkBriefVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 点位公开查询：列表、详情、地图、热门、近期打卡
 */
@Service
@RequiredArgsConstructor
public class LocationService {

    private static final int STATUS_ONLINE = 1;

    private static final int STATUS_OFFLINE = 0;

    private static final int SOURCE_USER = 1;

    private static final int SOURCE_OFFICIAL = 2;

    private static final int PRIMARY_WORK = 1;

    private static final int CHECKIN_STATUS_NORMAL = 1;

    private static final int MAP_LIMIT = 500;

    private static final int HOT_LIMIT_DEFAULT = 6;

    private static final int HOT_LIMIT_MAX = 20;

    private static final int RECENT_CHECKIN_LIMIT = 5;

    private static final String SORT_NEW = "new";

    private final LocationMapper locationMapper;

    private final LocationWorkMapper locationWorkMapper;

    private final WorkMapper workMapper;

    private final LocationTagMapper locationTagMapper;

    private final TagMapper tagMapper;

    private final CheckinMapper checkinMapper;

    private final CheckinImageMapper checkinImageMapper;

    private final AppUserMapper appUserMapper;

    private final InteractionService interactionService;

    public PageResult<LocationBriefVO> pageLocations(LocationQuery query) {
        LambdaQueryWrapper<Location> wrapper = new LambdaQueryWrapper<Location>()
                .eq(Location::getStatus, STATUS_ONLINE);
        if (!applyFilters(wrapper, query)) {
            return PageResult.of(List.of(), 0L, query.getPage(), query.getSize());
        }
        applySort(wrapper, query.getSort());
        Page<Location> page = locationMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        return PageResult.of(toBriefVOs(page.getRecords()), page.getTotal(), page.getCurrent(), page.getSize());
    }

    public LocationDetailVO getLocationDetail(Long id) {
        Location location = requireOnlineLocation(id);
        LocationDetailVO vo = new LocationDetailVO();
        vo.setId(location.getId());
        vo.setName(location.getName());
        vo.setCity(location.getCity());
        vo.setLatitude(location.getLatitude());
        vo.setLongitude(location.getLongitude());
        vo.setCoverUrl(location.getCoverUrl());
        vo.setCheckinCount(location.getCheckinCount());
        vo.setReason(location.getReason());
        vo.setDescription(location.getDescription());
        vo.setSourceType(location.getSourceType());
        vo.setWorks(loadWorks(List.of(id)).getOrDefault(id, List.of()));
        vo.setTags(loadTagVOs(id));
        vo.setRecentCheckins(recentCheckins(id));
        return vo;
    }

    /** 点位文脉标签（含 id，供前端点击跳转地图筛选） */
    private List<TagVO> loadTagVOs(Long locationId) {
        List<LocationTag> links = locationTagMapper.selectList(new LambdaQueryWrapper<LocationTag>()
                .eq(LocationTag::getLocationId, locationId));
        if (links.isEmpty()) {
            return List.of();
        }
        Map<Long, Tag> tags = tagMapper.selectBatchIds(
                        links.stream().map(LocationTag::getTagId).distinct().toList())
                .stream().collect(Collectors.toMap(Tag::getId, Function.identity()));
        return links.stream()
                .map(link -> tags.get(link.getTagId()))
                .filter(java.util.Objects::nonNull)
                .map(TagVO::from)
                .toList();
    }

    public List<LocationMapVO> mapLocations(LocationQuery query) {
        LambdaQueryWrapper<Location> wrapper = new LambdaQueryWrapper<Location>()
                .eq(Location::getStatus, STATUS_ONLINE);
        if (!applyFilters(wrapper, query)) {
            return List.of();
        }
        wrapper.orderByDesc(Location::getHotness)
                .orderByDesc(Location::getCheckinCount)
                .orderByDesc(Location::getId);
        List<Location> locations = locationMapper
                .selectPage(new Page<>(1, MAP_LIMIT, false), wrapper).getRecords();
        Map<Long, List<String>> tags = loadTags(locations.stream().map(Location::getId).toList());
        return locations.stream().map(location -> {
            LocationMapVO vo = new LocationMapVO();
            vo.setId(location.getId());
            vo.setName(location.getName());
            vo.setLatitude(location.getLatitude());
            vo.setLongitude(location.getLongitude());
            vo.setCheckinCount(location.getCheckinCount());
            vo.setSourceType(location.getSourceType());
            vo.setTags(tags.getOrDefault(location.getId(), List.of()));
            return vo;
        }).toList();
    }

    /**
     * 城市维度选项：仅统计上线点位，返回「城市 + 省份 + 点位数」，
     * 先按点位数倒序（城市热度），同省城市聚在一起由前端分组渲染。
     */
    public List<CityOptionVO> listCities() {
        List<Location> locations = locationMapper.selectList(new LambdaQueryWrapper<Location>()
                .eq(Location::getStatus, STATUS_ONLINE)
                .isNotNull(Location::getCity));
        record Key(String city, String province) {
        }
        Map<Key, Long> counter = locations.stream()
                .filter(l -> StringUtils.hasText(l.getCity()))
                .collect(Collectors.groupingBy(
                        l -> new Key(l.getCity(), StringUtils.hasText(l.getProvince()) ? l.getProvince() : l.getCity()),
                        Collectors.counting()));
        return counter.entrySet().stream()
                .sorted((a, b) -> {
                    int c = Long.compare(b.getValue(), a.getValue());
                    if (c != 0) {
                        return c;
                    }
                    c = a.getKey().province().compareTo(b.getKey().province());
                    return c != 0 ? c : a.getKey().city().compareTo(b.getKey().city());
                })
                .map(e -> new CityOptionVO(e.getKey().city(), e.getKey().province(), e.getValue()))
                .toList();
    }

    public List<LocationBriefVO> hotLocations(Integer limit) {        int size = PageQuery.limit(limit, HOT_LIMIT_DEFAULT, HOT_LIMIT_MAX);
        List<Location> locations = locationMapper.selectPage(new Page<>(1, size, false),
                        new LambdaQueryWrapper<Location>()
                                .eq(Location::getStatus, STATUS_ONLINE)
                                .orderByDesc(Location::getHotness)
                                .orderByDesc(Location::getCheckinCount)
                                .orderByDesc(Location::getId))
                .getRecords();
        return toBriefVOs(locations);
    }

    /**
     * 管理端点位列表：含下架点位，展示主属作品与关联作品数
     */
    public PageResult<AdminLocationVO> pageAdmin(AdminLocationQuery query) {
        LambdaQueryWrapper<Location> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like(Location::getName, query.getKeyword().trim());
        }
        wrapper.eq(query.getStatus() != null, Location::getStatus, query.getStatus());
        if (query.getWorkId() != null) {
            List<Long> locationIds = locationWorkMapper.selectList(new LambdaQueryWrapper<LocationWork>()
                            .eq(LocationWork::getWorkId, query.getWorkId()))
                    .stream().map(LocationWork::getLocationId).toList();
            if (locationIds.isEmpty()) {
                return PageResult.of(List.of(), 0L, query.getPage(), query.getSize());
            }
            wrapper.in(Location::getId, locationIds);
        }
        wrapper.orderByDesc(Location::getCreatedAt).orderByDesc(Location::getId);
        Page<Location> page = locationMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<Location> records = page.getRecords();
        Map<Long, List<LocationWork>> links = linksOf(records.stream().map(Location::getId).toList());
        Map<Long, Work> works = worksOf(links);
        List<AdminLocationVO> list = records.stream().map(location -> {
            List<LocationWork> locationLinks = links.getOrDefault(location.getId(), List.of());
            LocationWork primary = locationLinks.stream()
                    .filter(link -> Integer.valueOf(PRIMARY_WORK).equals(link.getIsPrimary()))
                    .findFirst()
                    .orElse(locationLinks.isEmpty() ? null : locationLinks.get(0));
            Work work = primary == null ? null : works.get(primary.getWorkId());
            return AdminLocationVO.of(location, work == null ? null : work.getId(),
                    work == null ? null : work.getTitle(), locationLinks.size());
        }).toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 编辑点位基础信息（名称、坐标、书中依据、描述、封面）
     */
    public void updateInfo(Long id, LocationUpdateRequest request) {
        Location location = requireLocation(id);
        location.setName(request.getName().trim());
        location.setLatitude(request.getLatitude());
        location.setLongitude(request.getLongitude());
        location.setReason(request.getReason().trim());
        location.setDescription(request.getDescription());
        location.setCoverUrl(request.getCoverUrl());
        location.setUpdatedAt(LocalDateTime.now());
        locationMapper.updateById(location);
    }

    /**
     * 点位上架 / 下架
     */
    public void updateStatus(Long id, Integer status) {
        if (status == null || (status != STATUS_ONLINE && status != STATUS_OFFLINE)) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "状态仅支持 1 上线 / 0 下架");
        }
        requireLocation(id);
        locationMapper.update(null, new LambdaUpdateWrapper<Location>()
                .eq(Location::getId, id)
                .set(Location::getStatus, status)
                .set(Location::getUpdatedAt, LocalDateTime.now()));
    }

    /**
     * 标记官方 / 取消官方（1 用户投稿 / 2 官方点位）
     */
    public void updateSourceType(Long id, Integer sourceType) {
        if (sourceType == null || (sourceType != SOURCE_USER && sourceType != SOURCE_OFFICIAL)) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "来源仅支持 1 用户投稿 / 2 官方");
        }
        requireLocation(id);
        locationMapper.update(null, new LambdaUpdateWrapper<Location>()
                .eq(Location::getId, id)
                .set(Location::getSourceType, sourceType)
                .set(Location::getUpdatedAt, LocalDateTime.now()));
    }

    private Location requireLocation(Long id) {
        Location location = locationMapper.selectById(id);
        if (location == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "点位不存在");
        }
        return location;
    }

    private Map<Long, List<LocationWork>> linksOf(List<Long> locationIds) {
        if (locationIds.isEmpty()) {
            return Map.of();
        }
        return locationWorkMapper.selectList(new LambdaQueryWrapper<LocationWork>()
                        .in(LocationWork::getLocationId, locationIds))
                .stream().collect(Collectors.groupingBy(LocationWork::getLocationId));
    }

    private Map<Long, Work> worksOf(Map<Long, List<LocationWork>> links) {
        List<Long> workIds = links.values().stream().flatMap(List::stream)
                .map(LocationWork::getWorkId).distinct().toList();
        if (workIds.isEmpty()) {
            return Map.of();
        }
        return workMapper.selectBatchIds(workIds).stream()
                .collect(Collectors.toMap(Work::getId, Function.identity()));
    }

    public PageResult<CheckinVO> pageCheckins(Long locationId, PageQuery query) {
        requireOnlineLocation(locationId);
        Page<Checkin> page = checkinMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                new LambdaQueryWrapper<Checkin>()
                        .eq(Checkin::getLocationId, locationId)
                        .eq(Checkin::getStatus, CHECKIN_STATUS_NORMAL)
                        .orderByDesc(Checkin::getCheckinTime)
                        .orderByDesc(Checkin::getId));
        return PageResult.of(toCheckinVOs(page.getRecords()), page.getTotal(), page.getCurrent(), page.getSize());
    }

    private boolean applyFilters(LambdaQueryWrapper<Location> wrapper, LocationQuery query) {
        if (query.getWorkId() != null) {
            List<Long> locationIds = locationWorkMapper.selectList(new LambdaQueryWrapper<LocationWork>()
                            .eq(LocationWork::getWorkId, query.getWorkId()))
                    .stream().map(LocationWork::getLocationId).toList();
            if (locationIds.isEmpty()) {
                return false;
            }
            wrapper.in(Location::getId, locationIds);
        }
        List<Long> tagIds = collectTagIds(query.getTagId(), query.getTags());
        if (!tagIds.isEmpty()) {
            List<Long> locationIds = locationTagMapper.selectList(new LambdaQueryWrapper<LocationTag>()
                            .in(LocationTag::getTagId, tagIds))
                    .stream().map(LocationTag::getLocationId).distinct().toList();
            if (locationIds.isEmpty()) {
                return false;
            }
            wrapper.in(Location::getId, locationIds);
        }
        if (StringUtils.hasText(query.getKeyword())) {
            wrapper.like(Location::getName, query.getKeyword().trim());
        }
        if (StringUtils.hasText(query.getCity())) {
            wrapper.eq(Location::getCity, query.getCity().trim());
        }
        applyBbox(wrapper, query.getBbox());
        return true;
    }

    private List<Long> collectTagIds(Long tagId, List<Long> tags) {
        List<Long> ids = new ArrayList<>();
        if (tagId != null) {
            ids.add(tagId);
        }
        if (tags != null) {
            ids.addAll(tags);
        }
        return ids.stream().distinct().toList();
    }

    private void applyBbox(LambdaQueryWrapper<Location> wrapper, String bbox) {
        if (!StringUtils.hasText(bbox)) {
            return;
        }
        String[] parts = bbox.split(",");
        if (parts.length != 4) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "bbox 格式应为 minLng,minLat,maxLng,maxLat");
        }
        try {
            BigDecimal minLng = new BigDecimal(parts[0].trim());
            BigDecimal minLat = new BigDecimal(parts[1].trim());
            BigDecimal maxLng = new BigDecimal(parts[2].trim());
            BigDecimal maxLat = new BigDecimal(parts[3].trim());
            wrapper.between(Location::getLongitude, minLng, maxLng)
                    .between(Location::getLatitude, minLat, maxLat);
        } catch (NumberFormatException e) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "bbox 坐标格式不正确");
        }
    }

    private void applySort(LambdaQueryWrapper<Location> wrapper, String sort) {
        if (SORT_NEW.equalsIgnoreCase(sort)) {
            wrapper.orderByDesc(Location::getCreatedAt).orderByDesc(Location::getId);
            return;
        }
        wrapper.orderByDesc(Location::getHotness)
                .orderByDesc(Location::getCheckinCount)
                .orderByDesc(Location::getId);
    }

    private Location requireOnlineLocation(Long id) {
        Location location = locationMapper.selectById(id);
        if (location == null || !Integer.valueOf(STATUS_ONLINE).equals(location.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "点位不存在或已下架");
        }
        return location;
    }

    private List<LocationBriefVO> toBriefVOs(List<Location> locations) {
        Map<Long, List<WorkBriefVO>> works = loadWorks(locations.stream().map(Location::getId).toList());
        return locations.stream().map(location -> {
            LocationBriefVO vo = LocationBriefVO.of(location);
            vo.setWorks(works.getOrDefault(location.getId(), List.of()));
            return vo;
        }).toList();
    }

    private Map<Long, List<WorkBriefVO>> loadWorks(List<Long> locationIds) {
        if (locationIds.isEmpty()) {
            return Map.of();
        }
        List<LocationWork> links = locationWorkMapper.selectList(new LambdaQueryWrapper<LocationWork>()
                .in(LocationWork::getLocationId, locationIds));
        if (links.isEmpty()) {
            return Map.of();
        }
        Map<Long, Work> works = workMapper.selectBatchIds(
                        links.stream().map(LocationWork::getWorkId).distinct().toList())
                .stream().collect(Collectors.toMap(Work::getId, Function.identity()));
        Map<Long, List<WorkBriefVO>> result = new HashMap<>();
        for (LocationWork link : links) {
            Work work = works.get(link.getWorkId());
            if (work == null) {
                continue;
            }
            result.computeIfAbsent(link.getLocationId(), key -> new ArrayList<>())
                    .add(new WorkBriefVO(work.getId(), work.getTitle(), work.getAuthor()));
        }
        return result;
    }

    private Map<Long, List<String>> loadTags(List<Long> locationIds) {
        if (locationIds.isEmpty()) {
            return Map.of();
        }
        List<LocationTag> links = locationTagMapper.selectList(new LambdaQueryWrapper<LocationTag>()
                .in(LocationTag::getLocationId, locationIds));
        if (links.isEmpty()) {
            return Map.of();
        }
        Map<Long, Tag> tags = tagMapper.selectBatchIds(
                        links.stream().map(LocationTag::getTagId).distinct().toList())
                .stream().collect(Collectors.toMap(Tag::getId, Function.identity()));
        Map<Long, List<String>> result = new HashMap<>();
        for (LocationTag link : links) {
            Tag tag = tags.get(link.getTagId());
            if (tag == null) {
                continue;
            }
            result.computeIfAbsent(link.getLocationId(), key -> new ArrayList<>()).add(tag.getName());
        }
        return result;
    }

    private List<CheckinVO> recentCheckins(Long locationId) {
        List<Checkin> checkins = checkinMapper.selectPage(new Page<>(1, RECENT_CHECKIN_LIMIT, false),
                        new LambdaQueryWrapper<Checkin>()
                                .eq(Checkin::getLocationId, locationId)
                                .eq(Checkin::getStatus, CHECKIN_STATUS_NORMAL)
                                .orderByDesc(Checkin::getCheckinTime)
                                .orderByDesc(Checkin::getId))
                .getRecords();
        return toCheckinVOs(checkins);
    }

    private List<CheckinVO> toCheckinVOs(List<Checkin> checkins) {
        if (checkins.isEmpty()) {
            return List.of();
        }
        Map<Long, List<String>> images = checkinImageMapper.selectList(new LambdaQueryWrapper<CheckinImage>()
                        .in(CheckinImage::getCheckinId, checkins.stream().map(Checkin::getId).toList())
                        .orderByAsc(CheckinImage::getSortOrder))
                .stream().collect(Collectors.groupingBy(CheckinImage::getCheckinId,
                        Collectors.mapping(CheckinImage::getUrl, Collectors.toList())));
        Map<Long, AppUser> users = appUserMapper.selectBatchIds(
                        checkins.stream().map(Checkin::getUserId).distinct().toList())
                .stream().collect(Collectors.toMap(AppUser::getId, Function.identity()));
        Set<Long> likedIds = interactionService.likedCheckinIds(
                SecurityUtils.currentUserIdOrNull(), checkins.stream().map(Checkin::getId).toList());
        return checkins.stream().map(checkin -> {
            CheckinVO vo = new CheckinVO();
            vo.setId(checkin.getId());
            vo.setContent(checkin.getContent());
            vo.setCheckinTime(checkin.getCheckinTime());
            vo.setImages(images.getOrDefault(checkin.getId(), List.of()));
            vo.setLikeCount(checkin.getLikeCount() == null ? 0 : checkin.getLikeCount());
            vo.setLiked(likedIds.contains(checkin.getId()));
            AppUser user = users.get(checkin.getUserId());
            if (user != null) {
                vo.setUser(new CheckinUserVO(user.getId(), user.getUsername(), user.getAvatarUrl()));
            }
            return vo;
        }).toList();
    }
}
