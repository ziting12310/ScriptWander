package com.scriptwander.controller;

import com.scriptwander.common.Result;
import com.scriptwander.service.InteractionService;
import com.scriptwander.util.SecurityUtils;
import com.scriptwander.vo.FavoriteStateVO;
import com.scriptwander.vo.LikeStateVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 社交互动接口：打卡点赞、路线收藏（均为 toggle，需登录）
 */
@Tag(name = "互动")
@RestController
@RequiredArgsConstructor
public class InteractionController {

    private final InteractionService interactionService;

    @Operation(summary = "点赞打卡（幂等，返回最新状态与总数）")
    @PostMapping("/checkins/{id}/like")
    public Result<LikeStateVO> like(@PathVariable Long id) {
        return Result.ok(interactionService.setLiked(SecurityUtils.currentUserId(), id, true));
    }

    @Operation(summary = "取消点赞打卡（幂等）")
    @DeleteMapping("/checkins/{id}/like")
    public Result<LikeStateVO> unlike(@PathVariable Long id) {
        return Result.ok(interactionService.setLiked(SecurityUtils.currentUserId(), id, false));
    }

    @Operation(summary = "收藏路线（幂等，返回最新状态与总数）")
    @PostMapping("/routes/{id}/favorite")
    public Result<FavoriteStateVO> favorite(@PathVariable Long id) {
        return Result.ok(interactionService.setFavorited(SecurityUtils.currentUserId(), id, true));
    }

    @Operation(summary = "取消收藏路线（幂等）")
    @DeleteMapping("/routes/{id}/favorite")
    public Result<FavoriteStateVO> unfavorite(@PathVariable Long id) {
        return Result.ok(interactionService.setFavorited(SecurityUtils.currentUserId(), id, false));
    }
}
