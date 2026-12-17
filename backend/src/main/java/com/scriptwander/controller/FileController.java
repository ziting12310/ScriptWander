package com.scriptwander.controller;

import com.scriptwander.common.R;
import com.scriptwander.service.FileService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

/**
 * 图片上传
 */
@RestController
public class FileController {

    private final FileService fileService;

    public FileController(FileService fileService) {
        this.fileService = fileService;
    }

    @PostMapping("/api/files/images")
    public ResponseEntity<R<Map<String, Object>>> upload(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.status(201).body(R.ok(fileService.upload(file)));
    }

    @PostMapping("/api/files/images/batch")
    public ResponseEntity<R<List<Map<String, Object>>>> uploadBatch(
            @RequestParam("files") List<MultipartFile> files) {
        return ResponseEntity.status(201).body(R.ok(fileService.uploadBatch(files)));
    }
}
