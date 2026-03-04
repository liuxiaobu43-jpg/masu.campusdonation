package com.masu.campusdonation.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
public class LoginResponse {
    private String token;
    private String refreshToken;
    private Long expiresIn;
    private UserInfo user;

    public LoginResponse(String token, Long userId, String username, String email, String avatarUrl,
                        Integer creditScore, String userLevel, Boolean isNewUser, String role) {
        this.token = token;
        this.user = new UserInfo(userId, username, email, avatarUrl, creditScore, userLevel, isNewUser, role);
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserInfo {
        private Long id;
        private String username;
        private String email;
        private String avatarUrl;
        private Integer creditScore;
        private String userLevel;
        private Boolean isNewUser;
        private String role;
    }
}

