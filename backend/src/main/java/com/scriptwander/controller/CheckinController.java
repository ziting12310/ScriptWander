package com.scriptwander.controller;

import com.scriptwander.common.PageResult;
import com.scriptwander.common.R;
import com.scriptwander.common.UserContext;
import com.scriptwander.service.CheckinService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 个人中心：我的打卡与活跃度统计
 */
@RestController
public class CheckinController {

    private final CheckinService checkinService;

    public CheckinController(CheckinService checkinService) {
        this.checkinService = checkinService;
    }

    @GetMapping("/api/me/checkins")
    public R<PageResult<Map<String, Object>>> mine(@RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "10") long size) {
        return R.ok(checkinService.mine(UserContext.requireUserId(), page, size));
    }

    @DeleteMapping("/api/me/checkins/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        checkinService.delete(id, UserContext.requireUserId());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/me/stats")
    public R<Map<String, Object>> stats() {
        return R.ok(checkinService.stats(UserContext.requireUserId()));
    }
}
