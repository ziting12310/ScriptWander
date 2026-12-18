package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.scriptwander.common.ResultCode;
import com.scriptwander.entity.AppUser;
import com.scriptwander.entity.Checkin;
import com.scriptwander.entity.Route;
import com.scriptwander.exception.BusinessException;
import com.scriptwander.mapper.AppUserMapper;
import com.scriptwander.mapper.CheckinMapper;
import com.scriptwander.mapper.RouteMapper;
import com.scriptwander.vo.UserProfileVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

/**
 * 书友公开主页（B 档）：只读聚合，不含任何写操作
 * <p>可见性口径：仅 status=1 的正常用户可被查看；不存在或已封禁一律 404，
 * 不向访客暴露"该账号被封禁"这类信息。打卡 / 路线 / 收藏明细由对应业务 Service 提供。</p>
 */
@Service
@RequiredArgsConstructor
public class UserPublicService {

    private static final int USER_NORMAL = 1;

    private static final int CHECKIN_NORMAL = 1;

    private static final int ROUTE_PUBLISHED = 2;

    private static final int SOURCE_USER = 2;

    private final AppUserMapper appUserMapper;

    private final CheckinMapper checkinMapper;

    private final RouteMapper routeMapper;

    private final InteractionService interactionService;

    private final UserMessageService userMessageService;

    /**
     * 公开资料卡：不存在或已封禁返回 404
     */
    public UserProfileVO profile(Long userId) {
        AppUser user = requireVisibleUser(userId);
        UserProfileVO vo = new UserProfileVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setAvatarUrl(user.getAvatarUrl());
        vo.setCreatedAt(user.getCreatedAt());

        List<Checkin> checkins = checkinMapper.selectList(new LambdaQueryWrapper<Checkin>()
                .eq(Checkin::getUserId, userId)
                .eq(Checkin::getStatus, CHECKIN_NORMAL));
        vo.setCheckinCount((long) checkins.size());
        vo.setLikeReceived(checkins.stream()
                .map(Checkin::getLikeCount)
                .filter(Objects::nonNull)
                .mapToLong(Integer::longValue)
                .sum());
        vo.setFavoriteCount((long) interactionService.favoritesOf(userId).size());
        vo.setRouteCount(routeMapper.selectCount(new LambdaQueryWrapper<Route>()
                .eq(Route::getCreatorId, userId)
                .eq(Route::getSourceType, SOURCE_USER)
                .eq(Route::getStatus, ROUTE_PUBLISHED)));
        vo.setMessageCount(userMessageService.countOf(userId));
        return vo;
    }

    /**
     * 校验目标用户可被公开展示
     */
    public AppUser requireVisibleUser(Long userId) {
        AppUser user = userId == null ? null : appUserMapper.selectById(userId);
        if (user == null || !Integer.valueOf(USER_NORMAL).equals(user.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "该用户不存在或已停用");
        }
        return user;
    }
}
