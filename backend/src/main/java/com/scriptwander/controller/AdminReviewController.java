package com.scriptwander.controller;

import com.scriptwander.common.PageResult;
import com.scriptwander.common.Result;
import com.scriptwander.dto.AdminSubmissionQuery;
import com.scriptwander.dto.BatchReviewRequest;
import com.scriptwander.dto.ReviewCommentRequest;
import com.scriptwander.service.ReviewService;
import com.scriptwander.util.SecurityUtils;
import com.scriptwander.vo.AdminSubmissionBriefVO;
import com.scriptwander.vo.AdminSubmissionDetailVO;
import com.scriptwander.vo.ApproveVO;
import com.scriptwander.vo.BatchReviewVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 审核接口（管理员）
 */
@Tag(name = "审核")
@RestController
@RequestMapping("/admin/submissions")
@RequiredArgsConstructor
public class AdminReviewController {

    private final ReviewService reviewService;

    @Operation(summary = "待审队列（status 默认 0）")
    @GetMapping
    public Result<PageResult<AdminSubmissionBriefVO>> list(AdminSubmissionQuery query) {
        return Result.ok(reviewService.page(query));
    }

    @Operation(summary = "审核详情（含相似点位）")
    @GetMapping("/{id}")
    public Result<AdminSubmissionDetailVO> detail(@PathVariable Long id) {
        return Result.ok(reviewService.detail(id));
    }

    @Operation(summary = "审核通过（生成上线点位）")
    @PostMapping("/{id}/approve")
    public Result<ApproveVO> approve(@PathVariable Long id,
                                     @RequestBody(required = false) ReviewCommentRequest request) {
        String comment = request == null ? null : request.getComment();
        return Result.ok(new ApproveVO(reviewService.approve(SecurityUtils.currentUserId(), id, comment)));
    }

    @Operation(summary = "审核拒绝（意见必填）")
    @PostMapping("/{id}/reject")
    public Result<Void> reject(@PathVariable Long id, @Valid @RequestBody ReviewCommentRequest request) {
        reviewService.reject(SecurityUtils.currentUserId(), id, request.getComment());
        return Result.ok();
    }

    @Operation(summary = "批量审核（逐条返回结果）")
    @PostMapping("/batch-review")
    public Result<BatchReviewVO> batchReview(@Valid @RequestBody BatchReviewRequest request) {
        return Result.ok(reviewService.batchReview(SecurityUtils.currentUserId(), request));
    }
}
