package com.scriptwander.controller;

import com.scriptwander.common.Result;
import com.scriptwander.service.TagService;
import com.scriptwander.vo.TagVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 标签公开接口
 */
@Tag(name = "标签")
@RestController
@RequestMapping("/tags")
@RequiredArgsConstructor
public class TagController {

    private final TagService tagService;

    @Operation(summary = "全部标签")
    @GetMapping
    public Result<List<TagVO>> list() {
        return Result.ok(tagService.listAll());
    }
}
