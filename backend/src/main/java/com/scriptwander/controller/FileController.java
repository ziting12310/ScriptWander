package com.scriptwander.controller;

import com.scriptwander.common.Result;
import com.scriptwander.common.ResultCode;
import com.scriptwander.exception.BusinessException;
import com.scriptwander.service.FileStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Set;

/**
 * 文件上传接口
 */
@Tag(name = "文件")
@RestController
@RequestMapping("/files")
@RequiredArgsConstructor
public class FileController {

    private static final Set<String> ALLOWED_CATEGORIES = Set.of("sub", "checkin", "cover", "avatar");

    private final FileStorageService fileStorageService;

    @Operation(summary = "上传图片，返回可访问 URL 列表")
    @PostMapping("/images")
    public Result<List<String>> uploadImages(@RequestParam("files") List<MultipartFile> files,
                                             @RequestParam(defaultValue = "sub") String category) {
        if (!ALLOWED_CATEGORIES.contains(category)) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "不支持的图片分类");
        }
        return Result.ok(fileStorageService.storeImages(files, category));
    }
}
