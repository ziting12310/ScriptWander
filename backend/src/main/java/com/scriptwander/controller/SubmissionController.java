package com.scriptwander.controller;

import com.scriptwander.common.PageQuery;
import com.scriptwander.common.PageResult;
import com.scriptwander.common.Result;
import com.scriptwander.dto.SubmitRequest;
import com.scriptwander.service.SubmissionService;
import com.scriptwander.util.SecurityUtils;
import com.scriptwander.vo.SimilarVO;
import com.scriptwander.vo.SubmissionBriefVO;
import com.scriptwander.vo.SubmissionCreatedVO;
import com.scriptwander.vo.SubmissionDetailVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * 投稿接口（书友端）
 */
@Tag(name = "投稿")
@RestController
@RequestMapping("/submissions")
@RequiredArgsConstructor
public class SubmissionController {

    private final SubmissionService submissionService;

    @Operation(summary = "提交投稿（幂等键 X-Idempotency-Key）")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Result<SubmissionCreatedVO> create(@RequestHeader("X-Idempotency-Key") String idempotencyKey,
                                              @Valid @RequestBody SubmitRequest request) {
        return Result.ok(submissionService.create(SecurityUtils.currentUserId(), idempotencyKey, request));
    }

    @Operation(summary = "我的投稿")
    @GetMapping("/mine")
    public Result<PageResult<SubmissionBriefVO>> mine(@RequestParam(required = false) Integer status,
                                                      PageQuery query) {
        return Result.ok(submissionService.pageMine(SecurityUtils.currentUserId(), status, query));
    }

    @Operation(summary = "按坐标与名称查询疑似重复点位")
    @GetMapping("/similar")
    public Result<List<SimilarVO>> similarByPoint(@RequestParam BigDecimal latitude,
                                                  @RequestParam BigDecimal longitude,
                                                  @RequestParam(required = false) String name) {
        return Result.ok(submissionService.similar(latitude, longitude, name));
    }

    @Operation(summary = "我的投稿详情")
    @GetMapping("/{id}")
    public Result<SubmissionDetailVO> detail(@PathVariable Long id) {
        return Result.ok(submissionService.getDetail(SecurityUtils.currentUserId(), id));
    }

    @Operation(summary = "撤回投稿（仅待审核可撤回）")
    @PostMapping("/{id}/withdraw")
    public Result<Void> withdraw(@PathVariable Long id) {
        submissionService.withdraw(SecurityUtils.currentUserId(), id);
        return Result.ok();
    }

    @Operation(summary = "我的投稿的疑似重复点位")
    @GetMapping("/{id}/similar")
    public Result<List<SimilarVO>> similar(@PathVariable Long id) {
        return Result.ok(submissionService.similarOfSubmission(SecurityUtils.currentUserId(), id));
    }
}
