package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.scriptwander.common.PageResult;
import com.scriptwander.common.ResultCode;
import com.scriptwander.dto.ProfileUpdateRequest;
import com.scriptwander.dto.UserQuery;
import com.scriptwander.entity.AppUser;
import com.scriptwander.entity.Checkin;
import com.scriptwander.entity.Submission;
import com.scriptwander.exception.BusinessException;
import com.scriptwander.mapper.AppUserMapper;
import com.scriptwander.mapper.CheckinMapper;
import com.scriptwander.mapper.SubmissionMapper;
import com.scriptwander.vo.AdminUserVO;
import com.scriptwander.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 用户业务：资料更新、用户管理（列表、封禁解禁）
 */
@Service
@RequiredArgsConstructor
public class UserService {

    private static final int STATUS_BANNED = 0;

    private static final int STATUS_NORMAL = 1;

    private final AppUserMapper appUserMapper;

    private final SubmissionMapper submissionMapper;

    private final CheckinMapper checkinMapper;

    @Transactional
    public UserVO updateProfile(Long userId, ProfileUpdateRequest request) {
        AppUser user = appUserMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ResultCode.UNAUTHORIZED);
        }
        String username = request.getUsername().trim();
        Long conflict = appUserMapper.selectCount(new LambdaQueryWrapper<AppUser>()
                .eq(AppUser::getUsername, username)
                .ne(AppUser::getId, userId));
        if (conflict != null && conflict > 0) {
            throw new BusinessException(ResultCode.STATUS_CONFLICT, "用户名已存在");
        }
        user.setUsername(username);
        user.setEmail(request.getEmail());
        user.setAvatarUrl(request.getAvatarUrl());
        user.setUpdatedAt(LocalDateTime.now());
        appUserMapper.updateById(user);
        return UserVO.from(user);
    }

    public PageResult<AdminUserVO> page(UserQuery query) {
        Page<AppUser> page = appUserMapper.selectPage(new Page<>(query.getPage(), query.getSize()),
                new LambdaQueryWrapper<AppUser>()
                        .and(StringUtils.hasText(query.getKeyword()), wrapper -> wrapper
                                .like(AppUser::getUsername, query.getKeyword())
                                .or()
                                .like(AppUser::getEmail, query.getKeyword()))
                        .eq(query.getStatus() != null, AppUser::getStatus, query.getStatus())
                        .orderByDesc(AppUser::getCreatedAt)
                        .orderByDesc(AppUser::getId));
        List<Long> userIds = page.getRecords().stream().map(AppUser::getId).toList();
        Map<Long, Long> submissionCounts = submissionCounts(userIds);
        Map<Long, Long> checkinCounts = checkinCounts(userIds);
        List<AdminUserVO> list = page.getRecords().stream()
                .map(user -> AdminUserVO.of(user,
                        submissionCounts.getOrDefault(user.getId(), 0L),
                        checkinCounts.getOrDefault(user.getId(), 0L)))
                .toList();
        return PageResult.of(list, page.getTotal(), page.getCurrent(), page.getSize());
    }

    @Transactional
    public void updateStatus(Long operatorId, Long id, Integer status) {
        if (status == null || (status != STATUS_BANNED && status != STATUS_NORMAL)) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "状态仅支持 0 封禁 / 1 正常");
        }
        if (operatorId.equals(id)) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "不能封禁自己");
        }
        AppUser user = appUserMapper.selectById(id);
        if (user == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "用户不存在");
        }
        if (Integer.valueOf(status).equals(user.getStatus())) {
            return;
        }
        appUserMapper.update(null, new LambdaUpdateWrapper<AppUser>()
                .eq(AppUser::getId, id)
                .set(AppUser::getStatus, status)
                .set(AppUser::getUpdatedAt, LocalDateTime.now()));
    }

    /**
     * 按用户分组统计投稿 / 打卡数量
     */
    private Map<Long, Long> submissionCounts(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return toCountMap(submissionMapper.selectMaps(new QueryWrapper<Submission>()
                .select("user_id AS userId", "COUNT(*) AS total")
                .in("user_id", userIds)
                .groupBy("user_id")));
    }

    private Map<Long, Long> checkinCounts(List<Long> userIds) {
        if (userIds.isEmpty()) {
            return Map.of();
        }
        return toCountMap(checkinMapper.selectMaps(new QueryWrapper<Checkin>()
                .select("user_id AS userId", "COUNT(*) AS total")
                .in("user_id", userIds)
                .groupBy("user_id")));
    }

    private Map<Long, Long> toCountMap(List<Map<String, Object>> rows) {
        return rows.stream().collect(Collectors.toMap(
                row -> longValue(row, "userId"),
                row -> longValue(row, "total")));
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
}
