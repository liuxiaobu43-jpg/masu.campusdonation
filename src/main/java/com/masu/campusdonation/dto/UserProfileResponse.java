package com.masu.campusdonation.dto;

import lombok.Data;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 用户信息响应
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserProfileResponse {

    private Long id;
    private String username;
    private String email;
    private String studentId;
    private String realName;
    private String avatarUrl;
    private String phone;
    private String bio;
    private Integer creditScore;
    private String userLevel;
    private Boolean isVerified;
    private Boolean isNewUser;
    private LocalDateTime newUserUntil;
    private LocalDateTime createdAt;
    private LocalDateTime lastLoginAt;

    // 统计信息
    private Long donationCount;      // 捐赠次数（发布物品数）
    private Long claimCount;         // 认领次数
    private Long commentCount;       // 评论次数
    private Long favoriteCount;      // 收藏次数
}

