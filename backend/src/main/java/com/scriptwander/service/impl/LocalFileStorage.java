package com.scriptwander.service.impl;

import com.scriptwander.common.ResultCode;
import com.scriptwander.config.FileStorageProperties;
import com.scriptwander.exception.BusinessException;
import com.scriptwander.service.FileStorageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

/**
 * 本地磁盘存储实现，按 分类/年月 分目录
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class LocalFileStorage implements FileStorageService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");

    private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;

    private static final int MAX_BATCH_SIZE = 5;

    private static final DateTimeFormatter DATE_PATH = DateTimeFormatter.ofPattern("yyyy/MM");

    private final FileStorageProperties properties;

    @Override
    public List<String> storeImages(List<MultipartFile> files, String category) {
        if (files == null || files.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "请至少上传一张图片");
        }
        if (files.size() > MAX_BATCH_SIZE) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "单次最多上传 " + MAX_BATCH_SIZE + " 张图片");
        }
        List<String> urls = new ArrayList<>(files.size());
        for (MultipartFile file : files) {
            urls.add(store(file, category));
        }
        return urls;
    }

    private String store(MultipartFile file, String category) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "上传文件为空");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(ResultCode.FILE_TOO_LARGE, "单张图片不得超过 5MB");
        }
        String extension = StringUtils.getFilenameExtension(file.getOriginalFilename());
        if (extension == null || !ALLOWED_EXTENSIONS.contains(extension.toLowerCase(Locale.ROOT))) {
            throw new BusinessException(ResultCode.PARAM_INVALID, "仅支持 jpg / png / webp 格式");
        }
        String relativeDir = category + "/" + LocalDate.now().format(DATE_PATH);
        String filename = UUID.randomUUID().toString().replace("-", "")
                + "." + extension.toLowerCase(Locale.ROOT);
        Path dir = Paths.get(properties.getLocalDir(), relativeDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(dir);
            file.transferTo(dir.resolve(filename));
        } catch (IOException e) {
            log.error("图片保存失败: {}", e.getMessage(), e);
            throw new BusinessException(ResultCode.SERVER_ERROR, "图片保存失败");
        }
        return properties.getUrlPrefix() + "/" + relativeDir + "/" + filename;
    }
}
