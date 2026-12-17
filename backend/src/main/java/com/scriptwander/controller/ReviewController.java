package com.scriptwander.controller;

import com.scriptwander.common.PageResult;
import com.scriptwander.common.R;
import com.scriptwander.common.UserContext;
import com.scriptwander.dto.ReviewDtos;
import com.scriptwander.service.ReviewService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理端投稿审核
 */
@RestController
public class ReviewController {

    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/api/admin/submissions")
    public R<PageResult<Map<String, Object>>> page(@RequestParam(required = false) Integer status,
                                                   @RequestParam(required = false) Long workId,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "10") long size) {
        return R.ok(reviewService.page(status, workId, keyword, page, size));
    }

    @GetMapping("/api/admin/submissions/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(reviewService.detail(id));
    }

    @PostMapping("/api/admin/submissions/{id}/approve")
    public R<Map<String, Object>> approve(@PathVariable Long id, @RequestBody(required = false) ReviewDtos.ReviewReq req) {
        String comment = req == null ? null : req.comment();
        Long locationId = reviewService.approve(id, comment, UserContext.requireUserId());
        return R.ok(Map.of("locationId", locationId));
    }

    @PostMapping("/api/admin/submissions/{id}/reject")
    public R<Void> reject(@PathVariable Long id, @RequestBody ReviewDtos.ReviewReq req) {
        reviewService.reject(id, req.comment(), UserContext.requireUserId());
        return R.ok();
    }

    @PostMapping("/api/admin/submissions/batch-review")
    public R<Map<String, Object>> batchReview(@Valid @RequestBody ReviewDtos.BatchReviewReq req) {
        return R.ok(reviewService.batchReview(req, UserContext.requireUserId()));
    }
}
