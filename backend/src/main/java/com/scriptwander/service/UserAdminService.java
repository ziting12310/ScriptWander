package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scriptwander.common.BizException;
import com.scriptwander.common.PageResult;
import com.scriptwander.entity.Checkin;
import com.scriptwander.entity.Location;
import com.scriptwander.entity.Submission;
import com.scriptwander.entity.User;
import com.scriptwander.entity.Work;
import com.scriptwander.mapper.CheckinMapper;
import com.scriptwander.mapper.LocationMapper;
import com.scriptwander.mapper.SubmissionMapper;
import com.scriptwander.mapper.UserMapper;
import com.scriptwander.mapper.WorkMapper;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 管理端用户管理：列表、封禁 / 解禁、行为记录
 */
@Service
public class UserAdminService {

    private final UserMapper userMapper;
    private final SubmissionMapper submissionMapper;
    private final CheckinMapper checkinMapper;
    private final LocationMapper locationMapper;
    private final WorkMapper workMapper;

    public UserAdminService(UserMapper userMapper, SubmissionMapper submissionMapper, CheckinMapper checkinMapper,
                            LocationMapper locationMapper, WorkMapper workMapper) {
        this.userMapper = userMapper;
        this.submissionMapper = submissionMapper;
        this.checkinMapper = checkinMapper;
        this.locationMapper = locationMapper;
        this.workMapper = workMapper;
    }

    public PageResult<Map<String, Object>> page(String keyword, Integer status, String role, long page, long size) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            wrapper.and(w -> w.like(User::getUsername, keyword).or().like(User::getEmail, keyword));
        }
        if (status != null) {
            wrapper.eq(User::getStatus, status);
        }
        if (StringUtils.hasText(role)) {
            wrapper.eq(User::getRole, role.toUpperCase());
        }
        wrapper.orderByDesc(User::getId);
        Page<User> p = userMapper.selectPage(new Page<>(page, size), wrapper);
        List<Map<String, Object>> list = p.getRecords().stream().map(this::toRow).toList();
        return PageResult.of(list, p.getTotal(), page, size);
    }

    public void changeStatus(Long id, Integer status, Long operatorId) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        if (id.equals(operatorId)) {
            throw BizException.badRequest("不能修改自己的账号状态");
        }
        if (status == null || (status != 0 && status != 1)) {
            throw BizException.badRequest("用户状态仅支持 1 正常或 0 封禁");
        }
        user.setStatus(status);
        userMapper.updateById(user);
    }

    /**
     * 查看用户行为记录：type = submission 投稿 / checkin 打卡
     */
    public PageResult<Map<String, Object>> records(Long id, String type, long page, long size) {
        User user = userMapper.selectById(id);
        if (user == null) {
            throw BizException.notFound("用户不存在");
        }
        if ("checkin".equalsIgnoreCase(type)) {
            Page<Checkin> p = checkinMapper.selectPage(new Page<>(page, size),
                    new LambdaQueryWrapper<Checkin>()
                            .eq(Checkin::getUserId, id)
                            .orderByDesc(Checkin::getCheckinTime)
                            .orderByDesc(Checkin::getId));
            List<Map<String, Object>> list = new ArrayList<>();
            for (Checkin checkin : p.getRecords()) {
                Location location = locationMapper.selectById(checkin.getLocationId());
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", checkin.getId());
                item.put("locationId", checkin.getLocationId());
                item.put("locationName", location == null ? "点位已删除" : location.getName());
                item.put("content", checkin.getContent());
                item.put("status", checkin.getStatus());
                item.put("checkinTime", checkin.getCheckinTime());
                list.add(item);
            }
            return PageResult.of(list, p.getTotal(), page, size);
        }

        Page<Submission> p = submissionMapper.selectPage(new Page<>(page, size),
                new LambdaQueryWrapper<Submission>()
                        .eq(Submission::getUserId, id)
                        .orderByDesc(Submission::getId));
        List<Map<String, Object>> list = new ArrayList<>();
        for (Submission submission : p.getRecords()) {
            Work work = workMapper.selectById(submission.getWorkId());
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", submission.getId());
            item.put("name", submission.getName());
            item.put("workTitle", work == null ? "未知作品" : work.getTitle());
            item.put("status", submission.getStatus());
            item.put("createdAt", submission.getCreatedAt());
            list.add(item);
        }
        return PageResult.of(list, p.getTotal(), page, size);
    }

    private Map<String, Object> toRow(User user) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", user.getId());
        map.put("username", user.getUsername());
        map.put("email", user.getEmail());
        map.put("avatarUrl", user.getAvatarUrl());
        map.put("role", user.getRole());
        map.put("status", user.getStatus());
        map.put("createdAt", user.getCreatedAt());
        map.put("lastLoginAt", user.getLastLoginAt());
        return map;
    }
}
