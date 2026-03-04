package com.masu.campusdonation.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

/**
 * 通用上传返回
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UploadResponse {
    private String url;
    private Integer width;
    private Integer height;
    private Long size;
    private String originalName;
}

