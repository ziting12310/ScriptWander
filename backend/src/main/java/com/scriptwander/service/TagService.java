package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scriptwander.entity.Location;
import com.scriptwander.entity.LocationTag;
import com.scriptwander.entity.Tag;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.LocationTagMapper;
import com.scriptwander.mapper.TagMapper;
import com.scriptwander.vo.TagVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 标签查询
 */
@Service
@RequiredArgsConstructor
public class TagService {

    private static final int STATUS_ONLINE = 1;

    private final TagMapper tagMapper;
    private final LocationMapper locationMapper;
    private final LocationTagMapper locationTagMapper;

    /**
     * 全部标签：附带「上线点位数」，供筛选面板按热度取前几个与展示计数
     */
    public List<TagVO> listAll() {
        List<Long> onlineIds = locationMapper.selectList(new LambdaQueryWrapper<Location>()
                        .select(Location::getId)
                        .eq(Location::getStatus, STATUS_ONLINE))
                .stream().map(Location::getId).toList();
        Map<Long, Long> counts = onlineIds.isEmpty()
                ? Map.of()
                : locationTagMapper.selectList(new LambdaQueryWrapper<LocationTag>()
                        .in(LocationTag::getLocationId, onlineIds))
                .stream()
                .collect(Collectors.groupingBy(LocationTag::getTagId, Collectors.counting()));
        return tagMapper.selectList(new LambdaQueryWrapper<Tag>()
                        .orderByAsc(Tag::getCategory)
                        .orderByAsc(Tag::getId))
                .stream()
                .map(tag -> {
                    TagVO vo = TagVO.from(tag);
                    vo.setCount(counts.getOrDefault(tag.getId(), 0L));
                    return vo;
                })
                .toList();
    }
}
