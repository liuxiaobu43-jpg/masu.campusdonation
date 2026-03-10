package com.masu.campusdonation.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Data
@Configuration
@ConfigurationProperties(prefix = "aliyun.oss")
public class OssProperties {
    /** OSS endpoint, e.g. https://oss-cn-hangzhou.aliyuncs.com */
    private String endpoint;
    /** AccessKeyId */
    private String accessKeyId;
    /** AccessKeySecret */
    private String accessKeySecret;
    /** Bucket name */
    private String bucket;
    /** Optional: public domain (e.g. CDN), default use https://bucket.endpoint */
    private String publicDomain;
    /** Optional: directory prefix for avatars */
    private String avatarDir = "avatar/";
    /** Optional: directory prefix for item images */
    private String itemDir = "item/";
    /** Optional: directory prefix for certificate images */
    private String certificateDir = "certificate/";
    /** Optional: max file size for uploads in bytes, default 5MB */
    private long maxSizeBytes = 5 * 1024 * 1024;
    /** Optional: allowed content types for uploads, default images only */
    private String allowedContentTypes = "image/png,image/jpeg";
}
