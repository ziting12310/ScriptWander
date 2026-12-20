package com.scriptwander.controller;

import com.scriptwander.common.PageResult;
import com.scriptwander.common.Result;
import com.scriptwander.dto.AdminCheckinQuery;
import com.scriptwander.dto.ToggleStatusRequest;
import com.scriptwander.service.CheckinService;
import com.scriptwander.vo.AdminCheckinVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 打卡管理接口（管理员）：违规打卡的事后隐藏 / 恢复
 */
@Tag(name = "打卡管理")
@RestController
@RequestMapping("/admin/checkins")
@RequiredArgsConstructor
public class AdminCheckinController {

    private final CheckinService checkinService;

    @Operation(summary = "打卡列表（含已隐藏，支持内容 / 用户名 / 点位 / 状态筛选）")
    @GetMapping
    public Result<PageResult<AdminCheckinVO>> list(AdminCheckinQuery query) {
        return Result.ok(checkinService.pageAdmin(query));
    }

    @Operation(summary = "隐藏 / 恢复打卡（0 / 1）")
    @PatchMapping("/{id}/status")
    public Result<Void> updateStatus(@PathVariable Long id,
                                     @Valid @RequestBody ToggleStatusRequest request) {
        checkinService.updateStatusByAdmin(id, request.getStatus());
        return Result.ok();
    }
}
