package com.scriptwander.service;

import com.scriptwander.common.BizException;
import org.springframework.beans.factory.annotation.Value;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 图片上传：仅 jpg/png/webp，单张 ≤5MB，按 年/月 归档到本地上传目录
 */
@Service
public class FileService {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");
    private static final long MAX_SIZE = 5 * 1024 * 1024L;
    private static final DateTimeFormatter MONTH_DIR = DateTimeFormatter.ofPattern("yyyy/MM");

    private final String uploadDir;
    private final String urlPrefix;

    public FileService(@Value("${app.upload.dir:./uploads}") String uploadDir,
                       @Value("${app.upload.url-prefix:/uploads}") String urlPrefix) {
        this.uploadDir = uploadDir;
        this.urlPrefix = urlPrefix;
    }

    public Map<String, Object> upload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw BizException.badRequest("请选择要上传的图片");
        }
        if (file.getSize() > MAX_SIZE) {
            throw BizException.badRequest("单张图片不能超过 5MB");
        }
        String extension = extensionOf(file.getOriginalFilename());
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw BizException.badRequest("仅支持 jpg / png / webp 格式");
        }

        String month = LocalDate.now().format(MONTH_DIR);
        String fileName = UUID.randomUUID().toString().replace("-", "") + "." + extension;
        Path target = Paths.get(uploadDir, month).toAbsolutePath().normalize();
        try {
            Files.createDirectories(target);
            file.transferTo(target.resolve(fileName));
        } catch (IOException e) {
            throw new BizException(9001, "图片保存失败，请稍后重试", org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("url", urlPrefix + "/" + month + "/" + fileName);
        result.put("name", file.getOriginalFilename());
        result.put("size", file.getSize());
        result.put("success", true);
        return result;
    }

    public List<Map<String, Object>> uploadBatch(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw BizException.badRequest("请选择要上传的图片");
        }
        if (files.size() > 5) {
            throw BizException.badRequest("一次最多上传 5 张图片");
        }
        List<Map<String, Object>> result = new ArrayList<>();
        for (MultipartFile file : files) {
            try {
                result.add(upload(file));
            } catch (BizException e) {
                Map<String, Object> failed = new LinkedHashMap<>();
                failed.put("url", null);
                failed.put("name", file.getOriginalFilename());
                failed.put("size", file.getSize());
                failed.put("success", false);
                failed.put("message", e.getMessage());
                result.add(failed);
            }
        }
        return result;
    }

    private String extensionOf(String fileName) {
        if (!StringUtils.hasText(fileName) || !fileName.contains(".")) {
            return "";
        }
        return fileName.substring(fileName.lastIndexOf('.') + 1).toLowerCase();
    }
}
