package com.scriptwander.controller;

import com.scriptwander.common.PageResult;
import com.scriptwander.common.Result;
import com.scriptwander.dto.WorkQuery;
import com.scriptwander.service.WorkService;
import com.scriptwander.vo.WorkDetailVO;
import com.scriptwander.vo.WorkVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 作品公开接口
 */
@Tag(name = "作品")
@RestController
@RequestMapping("/works")
@RequiredArgsConstructor
public class WorkController {

    private final WorkService workService;

    @Operation(summary = "作品列表（仅上线，支持 keyword / sort）")
    @GetMapping
    public Result<PageResult<WorkVO>> list(WorkQuery query) {
        return Result.ok(workService.pageWorks(query));
    }

    @Operation(summary = "热门作品（按点位打卡总量）")
    @GetMapping("/hot")
    public Result<List<WorkVO>> hot(@RequestParam(required = false) Integer limit) {
        return Result.ok(workService.hotWorks(limit));
    }

    @Operation(summary = "作品详情（含上线点位摘要）")
    @GetMapping("/{id}")
    public Result<WorkDetailVO> detail(@PathVariable Long id) {
        return Result.ok(workService.getWorkDetail(id));
    }
}
