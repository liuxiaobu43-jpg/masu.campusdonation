package com.masu.campusdonation.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "upload")
public class UploadProperties {
    /** 单个文件最大字节数，默认 5MB */
    private long maxSizeBytes = 5 * 1024 * 1024;
    /** 允许的 Content-Type 列表，逗号分隔 */
    private String allowedContentTypes = "image/png,image/jpeg,image/gif,image/bmp,image/webp,image/svg+xml,image/tiff";
    /** 单次批量最多数量，默认 5 */
    private int maxCount = 5;
    /** 本地文件存储根目录，默认 ./uploads */
    private String localDir = "uploads";
    /** 对外访问前缀，例如 http://localhost:8080/uploads */
    private String publicBase = "http://localhost:8080/uploads";
    /** 存储类型：local 或 oss，默认 local */
    private String storage = "local";
}

