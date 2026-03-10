package com.masu.campusdonation.dto;

import lombok.Data;

@Data
public class NewsRequest {
    private String title;
    private String content;
    private String coverImage;
    private Boolean isPublished;
}