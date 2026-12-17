package com.scriptwander.controller;

import com.scriptwander.common.PageResult;
import com.scriptwander.common.R;
import com.scriptwander.common.UserContext;
import com.scriptwander.dto.SubmissionDtos;
import com.scriptwander.service.SubmissionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 书友端投稿
 */
@RestController
public class SubmissionController {

    private final SubmissionService submissionService;

    public SubmissionController(SubmissionService submissionService) {
        this.submissionService = submissionService;
    }

    @PostMapping("/api/submissions")
    public ResponseEntity<R<Map<String, Object>>> create(
            @RequestHeader(value = "X-Idempotency-Key", required = false) String idempotencyKey,
            @Valid @RequestBody SubmissionDtos.SubmissionReq req) {
        Map<String, Object> result = submissionService.create(req, idempotencyKey, UserContext.requireUserId());
        return ResponseEntity.status(201).body(R.ok(result));
    }

    @GetMapping("/api/submissions/mine")
    public R<PageResult<Map<String, Object>>> mine(@RequestParam(required = false) Integer status,
                                                   @RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "10") long size) {
        return R.ok(submissionService.mine(UserContext.requireUserId(), status, page, size));
    }

    @GetMapping("/api/submissions/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(submissionService.detail(id, UserContext.require()));
    }

    @PostMapping("/api/submissions/{id}/withdraw")
    public R<Void> withdraw(@PathVariable Long id) {
        submissionService.withdraw(id, UserContext.require());
        return R.ok();
    }

    /**
     * 相似点位（重复投稿检测）
     */
    @GetMapping("/api/submissions/{id}/similar")
    public R<List<Map<String, Object>>> similar(@PathVariable Long id) {
        return R.ok(submissionService.similarOf(id, UserContext.require()));
    }
}
