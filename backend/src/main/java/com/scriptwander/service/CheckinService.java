package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scriptwander.common.PageQuery;
import com.scriptwander.common.PageResult;
import com.scriptwander.common.ResultCode;
import com.scriptwander.dto.AdminCheckinQuery;
import com.scriptwander.dto.CheckinRequest;
import com.scriptwander.entity.AppUser;
import com.scriptwander.entity.Checkin;
import com.scriptwander.entity.CheckinImage;
import com.scriptwander.entity.Location;
import com.scriptwander.entity.LocationWork;
import com.scriptwander.entity.Submission;
import com.scriptwander.entity.Work;
import com.scriptwander.exception.BusinessException;
import com.scriptwander.mapper.AppUserMapper;
import com.scriptwander.mapper.CheckinImageMapper;
import com.scriptwander.mapper.CheckinMapper;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.LocationWorkMapper;
import com.scriptwander.mapper.SubmissionMapper;
import com.scriptwander.mapper.WorkMapper;
import com.scriptwander.util.GeoUtils;
import com.scriptwander.vo.AdminCheckinVO;
import com.scriptwander.vo.CheckinCreatedVO;
import com.scriptwander.vo.CheckinEligibilityVO;
import com.scriptwander.vo.MyCheckinVO;
import com.scriptwander.vo.UserStatsVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 打卡业务：提交打卡、我的打卡、删除、活跃度统计、打卡前置校验
 */
@Service
@RequiredArgsConstructor
public class CheckinService {

    private static final int STATUS_NORMAL = 1;

    private static final int STATUS_HIDDEN = 0;

    private static final int LOCATION_ONLINE = 1;

    private static final int SUBMISSION_APPROVED = 1;

    private static final String ROLE_ADMIN = "ADMIN";

    private static final long DUPLICATE_WINDOW_SECONDS = 5L;

    private static final int HOTNESS_WEIGHT = 3;

    private static final double CHECKIN_FENCE_METERS = 100D;

    private final CheckinMapper checkinMapper;

    private final CheckinImageMapper checkinImageMapper;

    private final LocationMapper locationMapper;

    private final LocationWorkMapper locationWorkMapper;

    private final WorkMapper workMapper;

    private final AppUserMapper appUserMapper;

    private final SubmissionMapper submissionMapper;

    private final InteractionService interactionService;

    @Transactional
    public CheckinCreatedVO create(Long userId, Long locationId, CheckinRequest request) {
        Location location = locationMapper.selectById(locationId);
        if (location == null || !Integer.valueOf(LOCATION_ONLINE).equals(location.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "点位不存在或已下架");
        }
        AppUser user = appUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        if (ROLE_ADMIN.equals(user.getRole())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "管理员不可打卡");
        }
        LocalDateTime now = LocalDateTime.now();
        Long recent = checkinMapper.selectCount(new LambdaQueryWrapper<Checkin>()
                .eq(Checkin::getUserId, userId)
                .eq(Checkin::getLocationId, locationId)
                .ge(Checkin::getCheckinTime, now.minusSeconds(DUPLICATE_WINDOW_SECONDS)));
        if (recent != null && recent > 0) {
            throw new BusinessException(ResultCode.TOO_MANY_REQUESTS, "操作过于频繁，请稍后再试");
        }
        Checkin checkin = new Checkin();
        checkin.setUserId(userId);
        checkin.setLocationId(locationId);
        checkin.setContent(request.getContent());
        checkin.setStatus(STATUS_NORMAL);
        checkin.setCheckinTime(now);
        checkin.setCreatedAt(now);
        checkinMapper.insert(checkin);
        List<String> images = request.getImages();
        for (int index = 0; index < images.size(); index++) {
            CheckinImage image = new CheckinImage();
            image.setCheckinId(checkin.getId());
            image.setUrl(images.get(index));
            image.setSortOrder(index);
            image.setCreatedAt(now);
            checkinImageMapper.insert(image);
        }
        locationMapper.update(null, new LambdaUpdateWrapper<Location>()
                .eq(Location::getId, locationId)
                .setSql("checkin_count = checkin_count + 1, hotness = hotness + " + HOTNESS_WEIGHT));
        return new CheckinCreatedVO(checkin.getId(), locationId, checkin.getCheckinTime(), images);
    }

    public PageResult<MyCheckinVO> pageMine(Long userId, PageQuery query) {
        return pageByUser(userId, userId, query);
    }

    /**
     * 某位书友的公开打卡列表（B 档公开主页）：只返回正常状态记录；
     * liked 按查看人计算，游客为 false
     */
    public PageResult<MyCheckinVO> pageByUser(Long ownerId, Long viewerId, PageQuery query) {
        Page<Checkin> page = checkinMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                new LambdaQueryWrapper<Checkin>()
                        .eq(Checkin::getUserId, ownerId)
                        .eq(Checkin::getStatus, STATUS_NORMAL)
                        .orderByDesc(Checkin::getCheckinTime)
                        .orderByDesc(Checkin::getId));
        List<Checkin> records = page.getRecords();
        Map<Long, List<String>> images = imagesOf(records.stream().map(Checkin::getId).toList());
        Map<Long, Location> locations = locationsOf(records.stream().map(Checkin::getLocationId).toList());
        Map<Long, String> workTitles = workTitlesOf(records.stream().map(Checkin::getLocationId).toList());
        Set<Long> likedIds = interactionService.likedCheckinIds(viewerId,
                records.stream().map(Checkin::getId).toList());
        List<MyCheckinVO> list = records.stream().map(checkin -> {
            MyCheckinVO vo = new MyCheckinVO();
            vo.setId(checkin.getId());
            vo.setContent(checkin.getContent());
            vo.setCheckinTime(checkin.getCheckinTime());
            vo.setImages(images.getOrDefault(checkin.getId(), List.of()));
            vo.setLocationId(checkin.getLocationId());
            vo.setLikeCount(checkin.getLikeCount() == null ? 0 : checkin.getLikeCount());
            vo.setLiked(likedIds.contains(checkin.getId()));
            Location location = locations.get(checkin.getLocationId());
            vo.setLocationName(location == null ? null : location.getName());
            vo.setWorkTitle(workTitles.get(checkin.getLocationId()));
            return vo;
        }).toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Transactional
    public void delete(Long userId, Long id) {
        Checkin checkin = checkinMapper.selectById(id);
        if (checkin == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "打卡记录不存在");
        }
        if (!userId.equals(checkin.getUserId())) {
            throw new BusinessException(ResultCode.FORBIDDEN, "无权删除该打卡记录");
        }
        checkinMapper.deleteById(id);
        checkinImageMapper.delete(new LambdaQueryWrapper<CheckinImage>()
                .eq(CheckinImage::getCheckinId, id));
        locationMapper.update(null, new LambdaUpdateWrapper<Location>()
                .eq(Location::getId, checkin.getLocationId())
                .gt(Location::getCheckinCount, 0)
                .setSql("checkin_count = checkin_count - 1, hotness = GREATEST(hotness - "
                        + HOTNESS_WEIGHT + ", 0)"));
    }

    /**
     * 管理端打卡列表：含已隐藏记录，支持按内容 / 用户名关键字、点位与状态筛选
     */
    public PageResult<AdminCheckinVO> pageAdmin(AdminCheckinQuery query) {
        LambdaQueryWrapper<Checkin> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            List<Long> userIds = appUserMapper.selectList(new LambdaQueryWrapper<AppUser>()
                            .like(AppUser::getUsername, keyword))
                    .stream().map(AppUser::getId).toList();
            wrapper.and(w -> {
                w.like(Checkin::getContent, keyword);
                if (!userIds.isEmpty()) {
                    w.or().in(Checkin::getUserId, userIds);
                }
            });
        }
        wrapper.eq(query.getLocationId() != null, Checkin::getLocationId, query.getLocationId());
        wrapper.eq(query.getStatus() != null, Checkin::getStatus, query.getStatus());
        wrapper.orderByDesc(Checkin::getCheckinTime).orderByDesc(Checkin::getId);
        Page<Checkin> page = checkinMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        List<Checkin> records = page.getRecords();
        Map<Long, List<String>> images = imagesOf(records.stream().map(Checkin::getId).toList());
        Map<Long, Location> locations = locationsOf(records.stream().map(Checkin::getLocationId).toList());
        Map<Long, String> workTitles = workTitlesOf(records.stream().map(Checkin::getLocationId).toList());
        Map<Long, AppUser> users = records.isEmpty() ? Map.of()
                : appUserMapper.selectBatchIds(records.stream().map(Checkin::getUserId).distinct().toList())
                .stream().collect(Collectors.toMap(AppUser::getId, user -> user));
        List<AdminCheckinVO> list = records.stream().map(checkin -> {
            AdminCheckinVO vo = new AdminCheckinVO();
            vo.setId(checkin.getId());
            vo.setContent(checkin.getContent());
            vo.setImages(images.getOrDefault(checkin.getId(), List.of()));
            vo.setCheckinTime(checkin.getCheckinTime());
            vo.setLikeCount(checkin.getLikeCount() == null ? 0 : checkin.getLikeCount());
            vo.setStatus(checkin.getStatus());
            vo.setUserId(checkin.getUserId());
            AppUser user = users.get(checkin.getUserId());
            vo.setUsername(user == null ? null : user.getUsername());
            vo.setLocationId(checkin.getLocationId());
            Location location = locations.get(checkin.getLocationId());
            vo.setLocationName(location == null ? null : location.getName());
            vo.setWorkTitle(workTitles.get(checkin.getLocationId()));
            return vo;
        }).toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 管理端隐藏 / 恢复正常打卡：与点位打卡数、热度同事务调整，状态未变化时不重复计数
     */
    @Transactional
    public void updateStatusByAdmin(Long id, Integer status) {
        if (status == null || (status != STATUS_NORMAL && status != STATUS_HIDDEN)) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "状态仅支持 1 正常 / 0 隐藏");
        }
        Checkin checkin = checkinMapper.selectById(id);
        if (checkin == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "打卡记录不存在");
        }
        if (Objects.equals(checkin.getStatus(), status)) {
            return;
        }
        checkinMapper.update(null, new LambdaUpdateWrapper<Checkin>()
                .eq(Checkin::getId, id)
                .set(Checkin::getStatus, status));
        if (status == STATUS_HIDDEN) {
            locationMapper.update(null, new LambdaUpdateWrapper<Location>()
                    .eq(Location::getId, checkin.getLocationId())
                    .gt(Location::getCheckinCount, 0)
                    .setSql("checkin_count = checkin_count - 1, hotness = GREATEST(hotness - "
                            + HOTNESS_WEIGHT + ", 0)"));
        } else {
            locationMapper.update(null, new LambdaUpdateWrapper<Location>()
                    .eq(Location::getId, checkin.getLocationId())
                    .setSql("checkin_count = checkin_count + 1, hotness = hotness + " + HOTNESS_WEIGHT));
        }
    }

    public UserStatsVO stats(Long userId) {
        long submissionTotal = submissionMapper.selectCount(new LambdaQueryWrapper<Submission>()
                .eq(Submission::getUserId, userId));
        long submissionApproved = submissionMapper.selectCount(new LambdaQueryWrapper<Submission>()
                .eq(Submission::getUserId, userId)
                .eq(Submission::getStatus, SUBMISSION_APPROVED));
        List<Checkin> checkins = checkinMapper.selectList(new LambdaQueryWrapper<Checkin>()
                .eq(Checkin::getUserId, userId)
                .eq(Checkin::getStatus, STATUS_NORMAL));
        long checkinTotal = checkins.size();
        List<Long> locationIds = checkins.stream().map(Checkin::getLocationId).distinct().toList();
        long workCount = locationIds.isEmpty() ? 0L : locationWorkMapper.selectList(
                        new LambdaQueryWrapper<LocationWork>().in(LocationWork::getLocationId, locationIds))
                .stream().map(LocationWork::getWorkId).distinct().count();
        return new UserStatsVO(submissionTotal, submissionApproved, checkinTotal, workCount);
    }

    public CheckinEligibilityVO eligibility(Long locationId, BigDecimal latitude, BigDecimal longitude) {
        Location location = locationMapper.selectById(locationId);
        if (location == null || !Integer.valueOf(LOCATION_ONLINE).equals(location.getStatus())) {
            return new CheckinEligibilityVO(false, "点位不存在或已下架", null);
        }
        if (latitude == null || longitude == null) {
            return new CheckinEligibilityVO(true, null, null);
        }
        double distance = GeoUtils.distanceMeters(latitude.doubleValue(), longitude.doubleValue(),
                location.getLatitude().doubleValue(), location.getLongitude().doubleValue());
        double rounded = Math.round(distance * 10) / 10.0;
        if (distance > CHECKIN_FENCE_METERS) {
            return new CheckinEligibilityVO(false, "距离点位超过 100 米", rounded);
        }
        return new CheckinEligibilityVO(true, null, rounded);
    }

    private Map<Long, List<String>> imagesOf(List<Long> checkinIds) {
        if (checkinIds.isEmpty()) {
            return Map.of();
        }
        return checkinImageMapper.selectList(new LambdaQueryWrapper<CheckinImage>()
                        .in(CheckinImage::getCheckinId, checkinIds)
                        .orderByAsc(CheckinImage::getSortOrder))
                .stream().collect(Collectors.groupingBy(CheckinImage::getCheckinId,
                        Collectors.mapping(CheckinImage::getUrl, Collectors.toList())));
    }

    private Map<Long, Location> locationsOf(List<Long> locationIds) {
        if (locationIds.isEmpty()) {
            return Map.of();
        }
        return locationMapper.selectBatchIds(locationIds.stream().distinct().toList()).stream()
                .collect(Collectors.toMap(Location::getId, location -> location));
    }

    private Map<Long, String> workTitlesOf(List<Long> locationIds) {
        if (locationIds.isEmpty()) {
            return Map.of();
        }
        List<LocationWork> links = locationWorkMapper.selectList(new LambdaQueryWrapper<LocationWork>()
                .in(LocationWork::getLocationId, locationIds.stream().distinct().toList())
                .orderByDesc(LocationWork::getIsPrimary)
                .orderByAsc(LocationWork::getId));
        if (links.isEmpty()) {
            return Map.of();
        }
        Map<Long, Work> works = workMapper.selectBatchIds(
                        links.stream().map(LocationWork::getWorkId).distinct().toList())
                .stream().collect(Collectors.toMap(Work::getId, work -> work));
        Map<Long, String> result = new HashMap<>();
        for (LocationWork link : links) {
            Work work = works.get(link.getWorkId());
            if (work != null) {
                result.putIfAbsent(link.getLocationId(), work.getTitle());
            }
        }
        return result;
    }
}
