package com.scriptwander.controller;

import com.scriptwander.common.PageQuery;
import com.scriptwander.common.PageResult;
import com.scriptwander.common.Result;
import com.scriptwander.service.CheckinService;
import com.scriptwander.service.RouteService;
import com.scriptwander.service.UserPublicService;
import com.scriptwander.util.SecurityUtils;
import com.scriptwander.vo.MyCheckinVO;
import com.scriptwander.vo.RouteBriefVO;
import com.scriptwander.vo.UserProfileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 书友公开主页（B 档，游客可访问）
 * <p>只看得到对外内容：打卡记录、已发布的自建路线、收藏的路线与收赞数；
 * 邮箱、角色、封禁状态不对外暴露。登录后额外返回 liked / favorited，便于直接点赞与收藏。</p>
 */
@Tag(name = "书友主页")
@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class UserPublicController {

    private final UserPublicService userPublicService;

    private final CheckinService checkinService;

    private final RouteService routeService;

    @Operation(summary = "书友公开资料卡（含打卡数、收赞数、收藏数、自建路线数）")
    @GetMapping("/{id}")
    public Result<UserProfileVO> profile(@PathVariable Long id) {
        return Result.ok(userPublicService.profile(id));
    }

    @Operation(summary = "书友的公开打卡列表")
    @GetMapping("/{id}/checkins")
    public Result<PageResult<MyCheckinVO>> checkins(@PathVariable Long id, PageQuery query) {
        userPublicService.requireVisibleUser(id);
        return Result.ok(checkinService.pageByUser(id, SecurityUtils.currentUserIdOrNull(), query));
    }

    @Operation(summary = "书友已发布的自建路线")
    @GetMapping("/{id}/routes")
    public Result<PageResult<RouteBriefVO>> routes(@PathVariable Long id, PageQuery query) {
        userPublicService.requireVisibleUser(id);
        return Result.ok(routeService.pageByCreator(id, SecurityUtils.currentUserIdOrNull(), query));
    }

    @Operation(summary = "书友收藏的路线")
    @GetMapping("/{id}/favorites")
    public Result<PageResult<RouteBriefVO>> favorites(@PathVariable Long id, PageQuery query) {
        userPublicService.requireVisibleUser(id);
        return Result.ok(routeService.pageFavorites(id, SecurityUtils.currentUserIdOrNull(), query));
    }
}
