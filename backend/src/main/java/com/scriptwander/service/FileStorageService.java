package com.scriptwander.service;

import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 文件存储抽象：本地磁盘为默认实现，后续可扩展 OSS
 */
public interface FileStorageService {

    /**
     * 保存一批图片并返回可访问 URL
     *
     * @param files    图片文件
     * @param category 业务分类，如 sub / checkin / cover / avatar
     */
    List<String> storeImages(List<MultipartFile> files, String category);
}
