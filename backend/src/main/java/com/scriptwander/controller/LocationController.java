package com.scriptwander.controller;

import com.scriptwander.common.PageResult;
import com.scriptwander.common.R;
import com.scriptwander.common.UserContext;
import com.scriptwander.dto.CheckinDtos;
import com.scriptwander.dto.LocationDtos;
import com.scriptwander.dto.StatusReq;
import com.scriptwander.service.CheckinService;
import com.scriptwander.service.LocationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 点位：用户端公开浏览、打卡入口与管理端维护
 */
@RestController
public class LocationController {

    private final LocationService locationService;
    private final CheckinService checkinService;

    public LocationController(LocationService locationService, CheckinService checkinService) {
        this.locationService = locationService;
        this.checkinService = checkinService;
    }

    @GetMapping("/api/locations")
    public R<PageResult<Map<String, Object>>> page(@RequestParam(required = false) Long workId,
                                                   @RequestParam(required = false) String keyword,
                                                   @RequestParam(required = false) String sort,
                                                   @RequestParam(defaultValue = "1") long page,
                                                   @RequestParam(defaultValue = "10") long size) {
        return R.ok(locationService.page(workId, keyword, sort, page, size));
    }

    @GetMapping("/api/locations/map")
    public R<List<Map<String, Object>>> map(@RequestParam(required = false) Long workId,
                                            @RequestParam(required = false) String bbox) {
        return R.ok(locationService.map(workId, bbox));
    }

    @GetMapping("/api/locations/hot")
    public R<List<Map<String, Object>>> hot(@RequestParam(defaultValue = "6") int limit) {
        return R.ok(locationService.hot(limit));
    }

    @GetMapping("/api/locations/{id}")
    public R<Map<String, Object>> detail(@PathVariable Long id) {
        return R.ok(locationService.detail(id));
    }

    @GetMapping("/api/locations/{id}/checkins")
    public R<PageResult<Map<String, Object>>> checkins(@PathVariable Long id,
                                                       @RequestParam(defaultValue = "1") long page,
                                                       @RequestParam(defaultValue = "10") long size) {
        return R.ok(locationService.checkins(id, page, size));
    }

    @PostMapping("/api/locations/{id}/checkins")
    public ResponseEntity<R<Map<String, Object>>> checkin(@PathVariable Long id,
                                                          @Valid @RequestBody CheckinDtos.CheckinReq req) {
        Map<String, Object> result = checkinService.create(id, req, UserContext.require());
        return ResponseEntity.status(201).body(R.ok(result));
    }

    @GetMapping("/api/locations/{id}/checkin-eligibility")
    public R<Map<String, Object>> eligibility(@PathVariable Long id,
                                              @RequestParam(required = false) Double latitude,
                                              @RequestParam(required = false) Double longitude) {
        return R.ok(checkinService.eligibility(id, latitude, longitude));
    }

    @GetMapping("/api/admin/locations")
    public R<PageResult<Map<String, Object>>> adminPage(@RequestParam(required = false) String keyword,
                                                        @RequestParam(required = false) Long workId,
                                                        @RequestParam(required = false) Integer status,
                                                        @RequestParam(defaultValue = "1") long page,
                                                        @RequestParam(defaultValue = "10") long size) {
        return R.ok(locationService.adminPage(keyword, workId, status, page, size));
    }

    @PutMapping("/api/admin/locations/{id}")
    public R<Void> update(@PathVariable Long id, @Valid @RequestBody LocationDtos.LocationUpdateReq req) {
        locationService.update(id, req);
        return R.ok();
    }

    @PatchMapping("/api/admin/locations/{id}/status")
    public R<Void> changeStatus(@PathVariable Long id, @RequestBody StatusReq req) {
        locationService.changeStatus(id, req.status());
        return R.ok();
    }

    @PatchMapping("/api/admin/locations/{id}/official")
    public R<Void> markOfficial(@PathVariable Long id) {
        locationService.markOfficial(id);
        return R.ok();
    }
}
