package com.masu.campusdonation.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class NewsResponse {
    private Long id;
    private String title;
    private String content;
    private String coverImage;
    private Long authorId;
    private String authorName;
    private Integer viewCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private Boolean isPublished;
}