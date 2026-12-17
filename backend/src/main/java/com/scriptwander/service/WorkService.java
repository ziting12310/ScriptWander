package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scriptwander.common.BizException;
import com.scriptwander.common.PageResult;
import com.scriptwander.dto.WorkDtos;
import com.scriptwander.entity.Location;
import com.scriptwander.entity.LocationWork;
import com.scriptwander.entity.Work;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.LocationWorkMapper;
import com.scriptwander.mapper.WorkMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class WorkService {

    private final WorkMapper workMapper;
    private final LocationMapper locationMapper;
    private final LocationWorkMapper locationWorkMapper;

    public WorkService(WorkMapper workMapper, LocationMapper locationMapper, LocationWorkMapper locationWorkMapper) {
        this.workMapper = workMapper;
        this.locationMapper = locationMapper;
        this.locationWorkMapper = locationWorkMapper;
    }

    public PageResult<Map<String, Object>> page(String keyword, String sort, long page, long size) {
        LambdaQueryWrapper<Work> wrapper = new LambdaQueryWrapper<Work>().eq(Work::getStatus, 1);
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Work::getTitle, keyword).or().like(Work::getAuthor, keyword));
        }
        if ("hot".equalsIgnoreCase(sort)) {
            List<Work> all = workMapper.selectList(wrapper);
            all.sort((a, b) -> Long.compare(score(b.getId()), score(a.getId())));
            int from = (int) Math.min((page - 1) * size, all.size());
            int to = (int) Math.min(from + size, all.size());
            List<Map<String, Object>> list = all.subList(from, to).stream().map(this::toSummary).toList();
            return PageResult.of(list, all.size(), page, size);
        }
        wrapper.orderByDesc(Work::getId);
        Page<Work> p = workMapper.selectPage(new Page<>(page, size), wrapper);
        List<Map<String, Object>> list = p.getRecords().stream().map(this::toSummary).toList();
        return PageResult.of(list, p.getTotal(), page, size);
    }

    public Map<String, Object> detail(Long id) {
        Work work = workMapper.selectById(id);
        if (work == null || work.getStatus() == null || work.getStatus() == 0) {
            throw BizException.notFound("作品不存在或已下架");
        }
        Map<String, Object> map = toSummary(work);
        List<Location> locations = locationMapper.selectOnlineByWork(id);
        List<Map<String, Object>> locationList = new ArrayList<>();
        for (Location location : locations) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", location.getId());
            item.put("name", location.getName());
            item.put("latitude", location.getLatitude());
            item.put("longitude", location.getLongitude());
            item.put("coverUrl", location.getCoverUrl());
            item.put("checkinCount", location.getCheckinCount());
            item.put("sourceType", location.getSourceType());
            locationList.add(item);
        }
        map.put("locations", locationList);
        return map;
    }

    public List<Map<String, Object>> hot(int limit) {
        return workMapper.selectHot(limit).stream().map(this::toSummary).toList();
    }

    @Transactional
    public Long create(WorkDtos.WorkReq req, Long adminId) {
        Work work = new Work();
        work.setTitle(req.title());
        work.setAuthor(req.author());
        work.setSummary(req.summary());
        work.setCoverUrl(req.coverUrl());
        work.setStatus(1);
        work.setCreatedBy(adminId);
        workMapper.insert(work);
        return work.getId();
    }

    public void update(Long id, WorkDtos.WorkReq req) {
        Work work = workMapper.selectById(id);
        if (work == null) {
            throw BizException.notFound("作品不存在");
        }
        work.setTitle(req.title());
        work.setAuthor(req.author());
        work.setSummary(req.summary());
        work.setCoverUrl(req.coverUrl());
        workMapper.updateById(work);
    }

    public void changeStatus(Long id, Integer status) {
        Work work = workMapper.selectById(id);
        if (work == null) {
            throw BizException.notFound("作品不存在");
        }
        work.setStatus(status != null && status == 1 ? 1 : 0);
        workMapper.updateById(work);
    }

    public PageResult<Map<String, Object>> adminPage(String keyword, Integer status, long page, long size) {
        LambdaQueryWrapper<Work> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(Work::getTitle, keyword).or().like(Work::getAuthor, keyword));
        }
        if (status != null) {
            wrapper.eq(Work::getStatus, status);
        }
        wrapper.orderByDesc(Work::getId);
        Page<Work> p = workMapper.selectPage(new Page<>(page, size), wrapper);
        return PageResult.of(p.getRecords().stream().map(this::toSummary).toList(), p.getTotal(), page, size);
    }

    /**
     * 该作品下上线点位数
     */
    public long locationCount(Long workId) {
        return locationMapper.countOnlineByWork(workId);
    }

    private long score(Long workId) {
        List<Location> list = locationMapper.selectOnlineByWork(workId);
        return list.stream().mapToLong(l -> l.getCheckinCount() == null ? 0 : l.getCheckinCount()).sum();
    }

    private Map<String, Object> toSummary(Work work) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", work.getId());
        map.put("title", work.getTitle());
        map.put("author", work.getAuthor());
        map.put("coverUrl", work.getCoverUrl());
        map.put("summary", work.getSummary());
        map.put("status", work.getStatus());
        map.put("locationCount", locationCount(work.getId()));
        return map;
    }
}
