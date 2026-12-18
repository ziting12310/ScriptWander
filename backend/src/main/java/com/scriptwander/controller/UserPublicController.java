package com.scriptwander.controller;

import com.scriptwander.common.PageQuery;
import com.scriptwander.common.PageResult;
import com.scriptwander.common.Result;
import com.scriptwander.dto.MessageRequest;
import com.scriptwander.service.CheckinService;
import com.scriptwander.service.RouteService;
import com.scriptwander.service.UserMessageService;
import com.scriptwander.service.UserPublicService;
import com.scriptwander.util.SecurityUtils;
import com.scriptwander.vo.MyCheckinVO;
import com.scriptwander.vo.RouteBriefVO;
import com.scriptwander.vo.UserMessageVO;
import com.scriptwander.vo.UserProfileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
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

    private final UserMessageService userMessageService;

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

    @Operation(summary = "书友主页留言（公开，时间倒序）")
    @GetMapping("/{id}/messages")
    public Result<PageResult<UserMessageVO>> messages(@PathVariable Long id, PageQuery query) {
        userPublicService.requireVisibleUser(id);
        return Result.ok(userMessageService.pageOf(id, SecurityUtils.currentUserIdOrNull(), query));
    }

    @Operation(summary = "给书友留言（登录，不能给自己留言）")
    @PostMapping("/{id}/messages")
    public Result<Long> createMessage(@PathVariable Long id, @Valid @RequestBody MessageRequest request) {
        return Result.ok(userMessageService.create(id, SecurityUtils.currentUserId(), request.getContent()));
    }

    @Operation(summary = "删除留言（留言作者本人或留言板主人）")
    @DeleteMapping("/{id}/messages/{messageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMessage(@PathVariable Long id, @PathVariable Long messageId) {
        userMessageService.delete(id, messageId, SecurityUtils.currentUserId());
    }
}
