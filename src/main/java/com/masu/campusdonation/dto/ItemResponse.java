package com.masu.campusdonation.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import java.time.LocalDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ItemResponse {
    private Long id;
    private String title;
    private String category;
    private String conditionLevel;
    private String description;
    private List<String> images;
    private String pickupMethod;
    private String pickupLocation;
    private Integer minCreditScore;
    private String status;
    private Integer viewCount;
    private Integer likeCount;
    private Integer shareCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private UserBasicInfo user;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserBasicInfo {
        private Long id;
        private String username;
        private String avatarUrl;
        private Integer creditScore;
        private String userLevel;
        private Integer donationCount;
        private Integer claimCount;
    }
}

