package com.scriptwander.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.scriptwander.common.ResultCode;
import com.scriptwander.entity.Checkin;
import com.scriptwander.entity.Route;
import com.scriptwander.entity.UserFavorite;
import com.scriptwander.entity.UserLike;
import com.scriptwander.exception.BusinessException;
import com.scriptwander.mapper.CheckinMapper;
import com.scriptwander.mapper.RouteMapper;
import com.scriptwander.mapper.UserFavoriteMapper;
import com.scriptwander.mapper.UserLikeMapper;
import com.scriptwander.vo.FavoriteStateVO;
import com.scriptwander.vo.LikeStateVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 社交互动：打卡点赞 / 路线收藏（toggle 语义，计数冗余在目标表）
 */
@Service
@RequiredArgsConstructor
public class InteractionService {

    private static final String TARGET_CHECKIN = "checkin";

    private static final int CHECKIN_NORMAL = 1;

    private static final int ROUTE_PUBLISHED = 2;

    private final UserLikeMapper userLikeMapper;

    private final UserFavoriteMapper userFavoriteMapper;

    private final CheckinMapper checkinMapper;

    private final RouteMapper routeMapper;

    /**
     * 设置点赞状态（幂等）：desired=true 确保已点赞，false 确保未点赞
     */
    @Transactional
    public LikeStateVO setLiked(Long userId, Long checkinId, boolean desired) {
        Checkin checkin = checkinMapper.selectById(checkinId);
        if (checkin == null || !Integer.valueOf(CHECKIN_NORMAL).equals(checkin.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "打卡不存在或已隐藏");
        }
        if (userId.equals(checkin.getUserId())) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "不能给自己的打卡点赞");
        }
        UserLike existed = userLikeMapper.selectOne(new LambdaQueryWrapper<UserLike>()
                .eq(UserLike::getUserId, userId)
                .eq(UserLike::getTargetType, TARGET_CHECKIN)
                .eq(UserLike::getTargetId, checkinId));
        if (desired && existed == null) {
            UserLike like = new UserLike();
            like.setUserId(userId);
            like.setTargetType(TARGET_CHECKIN);
            like.setTargetId(checkinId);
            like.setCreatedAt(LocalDateTime.now());
            userLikeMapper.insert(like);
            checkinMapper.update(null, new LambdaUpdateWrapper<Checkin>()
                    .eq(Checkin::getId, checkinId)
                    .setSql("like_count = like_count + 1"));
        } else if (!desired && existed != null) {
            userLikeMapper.deleteById(existed.getId());
            checkinMapper.update(null, new LambdaUpdateWrapper<Checkin>()
                    .eq(Checkin::getId, checkinId)
                    .setSql("like_count = GREATEST(like_count - 1, 0)"));
        }
        Checkin latest = checkinMapper.selectById(checkinId);
        int count = latest == null || latest.getLikeCount() == null ? 0 : latest.getLikeCount();
        return new LikeStateVO(desired, count);
    }

    /**
     * 设置收藏状态（幂等）：desired=true 确保已收藏，false 确保未收藏
     */
    @Transactional
    public FavoriteStateVO setFavorited(Long userId, Long routeId, boolean desired) {
        Route route = routeMapper.selectById(routeId);
        if (route == null || !Integer.valueOf(ROUTE_PUBLISHED).equals(route.getStatus())) {
            throw new BusinessException(ResultCode.NOT_FOUND, "路线不存在或未发布");
        }
        UserFavorite existed = userFavoriteMapper.selectOne(new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId)
                .eq(UserFavorite::getRouteId, routeId));
        if (desired && existed == null) {
            UserFavorite favorite = new UserFavorite();
            favorite.setUserId(userId);
            favorite.setRouteId(routeId);
            favorite.setCreatedAt(LocalDateTime.now());
            userFavoriteMapper.insert(favorite);
            routeMapper.update(null, new LambdaUpdateWrapper<Route>()
                    .eq(Route::getId, routeId)
                    .setSql("favorite_count = favorite_count + 1"));
        } else if (!desired && existed != null) {
            userFavoriteMapper.deleteById(existed.getId());
            routeMapper.update(null, new LambdaUpdateWrapper<Route>()
                    .eq(Route::getId, routeId)
                    .setSql("favorite_count = GREATEST(favorite_count - 1, 0)"));
        }
        Route latest = routeMapper.selectById(routeId);
        int count = latest == null || latest.getFavoriteCount() == null ? 0 : latest.getFavoriteCount();
        return new FavoriteStateVO(desired, count);
    }

    /**
     * 批量查询「我点过赞的打卡」，用于列表补 liked 字段；userId 为空返回空集合
     */
    public Set<Long> likedCheckinIds(Long userId, Collection<Long> checkinIds) {
        if (userId == null || checkinIds == null || checkinIds.isEmpty()) {
            return Set.of();
        }
        List<UserLike> likes = userLikeMapper.selectList(new LambdaQueryWrapper<UserLike>()
                .eq(UserLike::getUserId, userId)
                .eq(UserLike::getTargetType, TARGET_CHECKIN)
                .in(UserLike::getTargetId, checkinIds));
        return likes.stream().map(UserLike::getTargetId).collect(Collectors.toSet());
    }

    /**
     * 批量查询「我收藏过的路线」
     */
    public Set<Long> favoritedRouteIds(Long userId, Collection<Long> routeIds) {
        if (userId == null || routeIds == null || routeIds.isEmpty()) {
            return Set.of();
        }
        List<UserFavorite> favorites = userFavoriteMapper.selectList(new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId)
                .in(UserFavorite::getRouteId, routeIds));
        return favorites.stream().map(UserFavorite::getRouteId).collect(Collectors.toSet());
    }

    /**
     * 我的收藏：按收藏时间倒序的收藏记录，供「我的收藏」分页
     */
    public List<UserFavorite> favoritesOf(Long userId) {
        return userFavoriteMapper.selectList(new LambdaQueryWrapper<UserFavorite>()
                .eq(UserFavorite::getUserId, userId)
                .orderByDesc(UserFavorite::getCreatedAt)
                .orderByDesc(UserFavorite::getId));
    }
}
