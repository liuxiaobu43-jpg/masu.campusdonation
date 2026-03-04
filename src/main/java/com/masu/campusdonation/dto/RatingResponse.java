package com.masu.campusdonation.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 评价响应DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RatingResponse {

    private Long id;
    private Long claimId;
    private Long itemId;
    private String itemTitle;
    private String itemImage;
    private Integer rating;
    private String comment;
    private String type;
    private LocalDateTime createdAt;

    // 评价者信息
    private UserBasicInfo rater;

    // 被评价者信息
    private UserBasicInfo rated;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserBasicInfo {
        private Long id;
        private String username;
        private String avatarUrl;
        private Integer creditScore;
        private Double averageRating;
    }
}

