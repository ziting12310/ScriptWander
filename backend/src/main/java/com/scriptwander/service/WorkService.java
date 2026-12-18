package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scriptwander.common.PageQuery;
import com.scriptwander.common.PageResult;
import com.scriptwander.common.ResultCode;
import com.scriptwander.dto.AdminWorkQuery;
import com.scriptwander.dto.WorkQuery;
import com.scriptwander.dto.WorkRequest;
import com.scriptwander.entity.Location;
import com.scriptwander.entity.LocationWork;
import com.scriptwander.entity.Work;
import com.scriptwander.exception.BusinessException;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.LocationWorkMapper;
import com.scriptwander.mapper.WorkMapper;
import com.scriptwander.vo.AdminWorkVO;
import com.scriptwander.vo.LocationBriefVO;
import com.scriptwander.vo.WorkDetailVO;
import com.scriptwander.vo.WorkVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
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

    private static final int STATUS_OFFLINE = 0;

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
        if (StringUtils.hasText(query.getGenre())) {
            wrapper.eq(Work::getGenre, query.getGenre().trim());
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
        vo.setGenre(work.getGenre());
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
     * 管理端作品列表：含下架作品与状态筛选
     */
    public PageResult<AdminWorkVO> pageAdmin(AdminWorkQuery query) {
        LambdaQueryWrapper<Work> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(query.getKeyword())) {
            String keyword = query.getKeyword().trim();
            wrapper.and(w -> w.like(Work::getTitle, keyword).or().like(Work::getAuthor, keyword));
        }
        wrapper.eq(query.getStatus() != null, Work::getStatus, query.getStatus())
                .orderByDesc(Work::getCreatedAt)
                .orderByDesc(Work::getId);
        Page<Work> page = workMapper.selectPage(new Page<>(query.getPage(), query.getSize()), wrapper);
        Map<Long, Long> counts = locationCounts(page.getRecords().stream().map(Work::getId).toList());
        List<AdminWorkVO> list = page.getRecords().stream()
                .map(work -> AdminWorkVO.of(work, counts.getOrDefault(work.getId(), 0L)))
                .toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    /**
     * 新建作品：默认上线
     */
    public Long createWork(Long operatorId, WorkRequest request) {
        LocalDateTime now = LocalDateTime.now();
        Work work = new Work();
        work.setTitle(request.getTitle().trim());
        work.setAuthor(request.getAuthor().trim());
        work.setCoverUrl(request.getCoverUrl());
        work.setSummary(request.getSummary());
        work.setGenre(StringUtils.hasText(request.getGenre()) ? request.getGenre().trim() : "小说");
        work.setStatus(STATUS_ONLINE);
        work.setCreatedBy(operatorId);
        work.setCreatedAt(now);
        work.setUpdatedAt(now);
        workMapper.insert(work);
        return work.getId();
    }

    public void updateWork(Long id, WorkRequest request) {
        Work work = requireWork(id);
        work.setTitle(request.getTitle().trim());
        work.setAuthor(request.getAuthor().trim());
        work.setCoverUrl(request.getCoverUrl());
        work.setSummary(request.getSummary());
        if (StringUtils.hasText(request.getGenre())) {
            work.setGenre(request.getGenre().trim());
        }
        work.setUpdatedAt(LocalDateTime.now());
        workMapper.updateById(work);
    }

    /**
     * 作品上架 / 下架
     */
    public void updateWorkStatus(Long id, Integer status) {
        if (status == null || (status != STATUS_ONLINE && status != STATUS_OFFLINE)) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "状态仅支持 1 上架 / 0 下架");
        }
        requireWork(id);
        workMapper.update(null, new LambdaUpdateWrapper<Work>()
                .eq(Work::getId, id)
                .set(Work::getStatus, status)
                .set(Work::getUpdatedAt, LocalDateTime.now()));
    }

    private Work requireWork(Long id) {
        Work work = workMapper.selectById(id);
        if (work == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "作品不存在");
        }
        return work;
    }

    /**
     * 按作品统计关联点位数量（不过滤点位上下架，管理端展示全部）
     */
    private Map<Long, Long> locationCounts(List<Long> workIds) {
        if (workIds.isEmpty()) {
            return Map.of();
        }
        Map<Long, Long> counts = new HashMap<>();
        for (Map<String, Object> row : locationWorkMapper.selectMaps(new QueryWrapper<LocationWork>()
                .select("work_id AS workId", "COUNT(*) AS total")
                .in("work_id", workIds)
                .groupBy("work_id"))) {
            counts.put(longValue(row, "workId"), longValue(row, "total"));
        }
        return counts;
    }

    private long longValue(Map<String, Object> row, String column) {
        Object value = row.get(column);
        if (value == null) {
            value = row.entrySet().stream()
                    .filter(entry -> entry.getKey().equalsIgnoreCase(column))
                    .map(Map.Entry::getValue)
                    .findFirst().orElse(null);
        }
        return value instanceof Number number ? number.longValue() : 0L;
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
