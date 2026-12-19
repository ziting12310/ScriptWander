package com.scriptwander.controller;

import com.scriptwander.common.PageQuery;
import com.scriptwander.common.PageResult;
import com.scriptwander.common.Result;
import com.scriptwander.dto.CheckinRequest;
import com.scriptwander.dto.LocationQuery;
import com.scriptwander.service.CheckinService;
import com.scriptwander.service.LocationService;
import com.scriptwander.util.SecurityUtils;
import com.scriptwander.vo.CheckinCreatedVO;
import com.scriptwander.vo.CheckinEligibilityVO;
import com.scriptwander.vo.CheckinVO;
import com.scriptwander.vo.CityOptionVO;
import com.scriptwander.vo.LocationBriefVO;
import com.scriptwander.vo.LocationDetailVO;
import com.scriptwander.vo.LocationMapVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.List;

/**
 * 点位公开接口
 */
@Tag(name = "点位")
@RestController
@RequestMapping("/locations")
@RequiredArgsConstructor
public class LocationController {

    private final LocationService locationService;

    private final CheckinService checkinService;

    @Operation(summary = "点位列表（仅上线，支持 workId / keyword / tags / bbox / sort）")
    @GetMapping
    public Result<PageResult<LocationBriefVO>> list(LocationQuery query) {
        return Result.ok(locationService.pageLocations(query));
    }

    @Operation(summary = "地图标记点（单次最多 500 个）")
    @GetMapping("/map")
    public Result<List<LocationMapVO>> map(LocationQuery query) {
        return Result.ok(locationService.mapLocations(query));
    }

    @Operation(summary = "热门点位")
    @GetMapping("/hot")
    public Result<List<LocationBriefVO>> hot(@RequestParam(required = false) Integer limit) {
        return Result.ok(locationService.hotLocations(limit));
    }

    @Operation(summary = "城市维度选项（城市 + 省份 + 点位数，按点位数倒序）")
    @GetMapping("/cities")
    public Result<List<CityOptionVO>> cities() {
        return Result.ok(locationService.listCities());
    }

    @Operation(summary = "点位详情（含近期打卡）")
    @GetMapping("/{id}")
    public Result<LocationDetailVO> detail(@PathVariable Long id) {
        return Result.ok(locationService.getLocationDetail(id));
    }

    @Operation(summary = "点位打卡列表（时间倒序）")
    @GetMapping("/{id}/checkins")
    public Result<PageResult<CheckinVO>> checkins(@PathVariable Long id, PageQuery query) {
        return Result.ok(locationService.pageCheckins(id, query));
    }

    @Operation(summary = "提交打卡（书友，管理员不可打卡）")
    @PostMapping("/{id}/checkins")
    @ResponseStatus(HttpStatus.CREATED)
    public Result<CheckinCreatedVO> checkin(@PathVariable Long id,
                                            @Valid @RequestBody CheckinRequest request) {
        return Result.ok(checkinService.create(SecurityUtils.currentUserId(), id, request));
    }

    @Operation(summary = "打卡前置校验（点位状态与围栏距离）")
    @GetMapping("/{id}/checkin-eligibility")
    public Result<CheckinEligibilityVO> checkinEligibility(@PathVariable Long id,
                                                           @RequestParam(required = false) BigDecimal latitude,
                                                           @RequestParam(required = false) BigDecimal longitude) {
        return Result.ok(checkinService.eligibility(id, latitude, longitude));
    }
}
