package com.scriptwander.controller;

import com.scriptwander.common.PageResult;
import com.scriptwander.common.R;
import com.scriptwander.common.UserContext;
import com.scriptwander.dto.StatusReq;
import com.scriptwander.service.UserAdminService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 管理端用户管理
 */
@RestController
public class UserAdminController {

    private final UserAdminService userAdminService;

    public UserAdminController(UserAdminService userAdminService) {
        this.userAdminService = userAdminService;
    }

    @GetMapping("/api/admin/users")
    public R<PageResult<Map<String, Object>>> page(@RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) Integer status,
                                                   @RequestParam(required = false) String role,
                                                   @RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "10") long size) {
        return R.ok(userAdminService.page(keyword, status, role, page, size));
    }

    @PatchMapping("/api/admin/users/{id}/status")
    public R<Void> changeStatus(@PathVariable Long id, @RequestBody StatusReq req) {
        userAdminService.changeStatus(id, req.status(), UserContext.requireUserId());
        return R.ok();
    }

    @GetMapping("/api/admin/users/{id}/records")
    public R<PageResult<Map<String, Object>>> records(@PathVariable Long id,
                                                      @RequestParam(defaultValue = "checkin") String type,
                                                      @RequestParam(defaultValue = "1") long page,
                                                      @RequestParam(defaultValue = "10") long size) {
        return R.ok(userAdminService.records(id, type, page, size));
    }
}
