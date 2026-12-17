package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scriptwander.common.PageQuery;
import com.scriptwander.common.PageResult;
import com.scriptwander.common.ResultCode;
import com.scriptwander.dto.WorkQuery;
import com.scriptwander.entity.Location;
import com.scriptwander.entity.LocationWork;
import com.scriptwander.entity.Work;
import com.scriptwander.exception.BusinessException;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.LocationWorkMapper;
import com.scriptwander.mapper.WorkMapper;
import com.scriptwander.vo.LocationBriefVO;
import com.scriptwander.vo.WorkDetailVO;
import com.scriptwander.vo.WorkVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 作品公开查询：列表、详情、热门
 */
@Service
@RequiredArgsConstructor
public class WorkService {

    private static final int STATUS_ONLINE = 1;

    private static final int HOT_LIMIT_DEFAULT = 6;

    private static final int HOT_LIMIT_MAX = 20;

    private static final String SORT_HOT = "hot";

    private final WorkMapper workMapper;

    private final LocationMapper locationMapper;

    private final LocationWorkMapper locationWorkMapper;

    public PageResult<WorkVO> pageWorks(WorkQuery query) {
        LambdaQueryWrapper<Work> wrapper = new LambdaQueryWrapper<Work>()
                .eq(Work::getStatus, STATUS_ONLINE);
        if (StringUtils.hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(w -> w.like(Work::getTitle, keyword).or().like(Work::getAuthor, keyword));
        }
        if (SORT_HOT.equalsIgnoreCase(query.getSort())) {
            return pageHotWorks(wrapper, query);
        }
        wrapper.orderByDesc(Work::getCreatedAt).orderByDesc(Work::getId);
        Page<Work> page = workMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        return PageResult.of(toWorkVOs(page.getRecords()), page.getTotal(), page.getCurrent(), page.getSize());
    }

    public WorkDetailVO getWorkDetail(Long id) {
        Work work = workMapper.selectById(id);
        if (work == null || !Integer.valueOf(STATUS_ONLINE).equals(work.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "作品不存在或已下架");
        }
        List<Location> locations = onlineLocationsOfWork(id);
        WorkDetailVO vo = new WorkDetailVO();
        vo.setId(work.getId());
        vo.setTitle(work.getTitle());
        vo.setAuthor(work.getAuthor());
        vo.setCoverUrl(work.getCoverUrl());
        vo.setSummary(work.getSummary());
        vo.setLocationCount((long) locations.size());
        vo.setLocations(locations.stream().map(LocationBriefVO::of).toList());
        return vo;
    }

    public List<WorkVO> hotWorks(Integer limit) {
        int size = PageQuery.limit(limit, HOT_LIMIT_DEFAULT, HOT_LIMIT_MAX);
        List<Work> all = workMapper.selectList(new LambdaQueryWrapper<Work>()
                .eq(Work::getStatus, STATUS_ONLINE));
        Map<Long, WorkStat> stats = statsByWorkIds(all.stream().map(Work::getId).toList());
        return sortByHotness(all, stats).stream()
                .limit(size)
                .map(work -> WorkVO.of(work, locationCount(stats, work.getId())))
                .toList();
    }

    /**
     * 热门作品按点位打卡总量排序，课程数据量下内存分页
     */
    private PageResult<WorkVO> pageHotWorks(LambdaQueryWrapper<Work> wrapper, WorkQuery query) {
        List<Work> all = workMapper.selectList(wrapper);
        Map<Long, WorkStat> stats = statsByWorkIds(all.stream().map(Work::getId).toList());
        List<Work> sorted = sortByHotness(all, stats);
        int from = (int) Math.min((query.getPage() - 1) * query.getSize(), sorted.size());
        int to = (int) Math.min(from + query.getSize(), sorted.size());
        List<WorkVO> list = sorted.subList(from, to).stream()
                .map(work -> WorkVO.of(work, locationCount(stats, work.getId())))
                .toList();
        return PageResult.of(list, sorted.size(), query.getPage(), query.getSize());
    }

    private List<Work> sortByHotness(List<Work> works, Map<Long, WorkStat> stats) {
        return works.stream()
                .sorted(Comparator.comparingLong((Work work) -> checkinTotal(stats, work.getId()))
                        .reversed()
                        .thenComparing(Work::getId, Comparator.reverseOrder()))
                .toList();
    }

    private List<WorkVO> toWorkVOs(List<Work> works) {
        Map<Long, WorkStat> stats = statsByWorkIds(works.stream().map(Work::getId).toList());
        return works.stream()
                .map(work -> WorkVO.of(work, locationCount(stats, work.getId())))
                .toList();
    }

    private long locationCount(Map<Long, WorkStat> stats, Long workId) {
        WorkStat stat = stats.get(workId);
        return stat == null ? 0L : stat.locationCount();
    }

    private long checkinTotal(Map<Long, WorkStat> stats, Long workId) {
        WorkStat stat = stats.get(workId);
        return stat == null ? 0L : stat.checkinTotal();
    }

    private List<Location> onlineLocationsOfWork(Long workId) {
        List<Long> locationIds = locationWorkMapper.selectList(new LambdaQueryWrapper<LocationWork>()
                        .eq(LocationWork::getWorkId, workId))
                .stream().map(LocationWork::getLocationId).toList();
        if (locationIds.isEmpty()) {
            return List.of();
        }
        return locationMapper.selectList(new LambdaQueryWrapper<Location>()
                .in(Location::getId, locationIds)
                .eq(Location::getStatus, STATUS_ONLINE)
                .orderByDesc(Location::getCheckinCount)
                .orderByAsc(Location::getId));
    }

    private Map<Long, WorkStat> statsByWorkIds(List<Long> workIds) {
        if (workIds.isEmpty()) {
            return Map.of();
        }
        List<LocationWork> links = locationWorkMapper.selectList(new LambdaQueryWrapper<LocationWork>()
                .in(LocationWork::getWorkId, workIds));
        if (links.isEmpty()) {
            return Map.of();
        }
        List<Long> locationIds = links.stream().map(LocationWork::getLocationId).distinct().toList();
        Map<Long, Location> locations = new HashMap<>();
        locationMapper.selectList(new LambdaQueryWrapper<Location>()
                        .in(Location::getId, locationIds)
                        .eq(Location::getStatus, STATUS_ONLINE))
                .forEach(location -> locations.put(location.getId(), location));
        Map<Long, WorkStat> stats = new HashMap<>();
        for (LocationWork link : links) {
            Location location = locations.get(link.getLocationId());
            if (location == null) {
                continue;
            }
            WorkStat stat = stats.get(link.getWorkId());
            long count = stat == null ? 0L : stat.locationCount();
            long total = stat == null ? 0L : stat.checkinTotal();
            stats.put(link.getWorkId(), new WorkStat(count + 1,
                    total + (location.getCheckinCount() == null ? 0 : location.getCheckinCount())));
        }
        return stats;
    }

    private record WorkStat(long locationCount, long checkinTotal) {
    }
}
