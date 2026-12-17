package com.scriptwander.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 文件存储配置：本地目录与对外访问前缀
 */
@Data
@Component
@ConfigurationProperties(prefix = "file.storage")
public class FileStorageProperties {

    private String localDir = "./data/uploads";

    private String urlPrefix = "/api/uploads";
}
