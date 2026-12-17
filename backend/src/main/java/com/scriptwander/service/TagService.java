package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scriptwander.entity.Tag;
import com.scriptwander.mapper.TagMapper;
import com.scriptwander.vo.TagVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 标签查询
 */
@Service
@RequiredArgsConstructor
public class TagService {

    private final TagMapper tagMapper;

    public List<TagVO> listAll() {
        return tagMapper.selectList(new LambdaQueryWrapper<Tag>()
                        .orderByAsc(Tag::getCategory)
                        .orderByAsc(Tag::getId))
                .stream().map(TagVO::from).toList();
    }
}
