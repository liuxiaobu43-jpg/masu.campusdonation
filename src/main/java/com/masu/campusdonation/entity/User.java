package com.masu.campusdonation.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false, length = 50)
    private String username;

    @Column(nullable = false, length = 255)
    private String password;

    @Column(unique = true, nullable = false, length = 100)
    private String email;

    @Column(unique = true, length = 20)
    private String studentId;

    @Column(length = 50)
    private String realName;

    @Column(name = "avatar_url", length = 500)
    private String avatarUrl;

    @Column(length = 20)
    private String phone;

    @Column(columnDefinition = "TEXT")
    private String bio;

    @Column(name = "credit_score", columnDefinition = "INT DEFAULT 60")
    private Integer creditScore = 60;

    @Enumerated(EnumType.STRING)
    @Column(name = "user_level", columnDefinition = "ENUM('frozen', 'observer', 'normal', 'good', 'excellent') DEFAULT 'normal'")
    private UserLevel userLevel = UserLevel.normal;

    @Column(name = "is_verified", columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean isVerified = false;

    @Column(name = "is_new_user", columnDefinition = "BOOLEAN DEFAULT TRUE")
    private Boolean isNewUser = true;

    @Column(name = "new_user_until")
    private LocalDateTime newUserUntil;

    @Column(name = "frozen_until")
    private LocalDateTime frozenUntil;

    @Column(name = "created_at", updatable = false, columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP")
    private LocalDateTime updatedAt;

    @Column(name = "last_login_at")
    private LocalDateTime lastLoginAt;

    @Column(name = "total_ratings", columnDefinition = "INT DEFAULT 0")
    private Integer totalRatings = 0; // 总评价数

    @Column(name = "average_rating", columnDefinition = "DECIMAL(3,2) DEFAULT 0.00")
    private Double averageRating = 0.0; // 平均评分

    @Column(name = "good_rating_count", columnDefinition = "INT DEFAULT 0")
    private Integer goodRatingCount = 0; // 好评数（4-5分）

    @Column(name = "bad_rating_count", columnDefinition = "INT DEFAULT 0")
    private Integer badRatingCount = 0; // 差评数（1-2分）

    @Column(name = "fast_response_count", columnDefinition = "INT DEFAULT 0")
    private Integer fastResponseCount = 0; // 快速响应次数

    @Enumerated(EnumType.STRING)
    @Column(name = "role", columnDefinition = "ENUM('USER','ADMIN') DEFAULT 'USER'")
    private Role role = Role.USER;

    @Column(name = "student_id_image_url", length = 500)
    private String studentIdImageUrl;

    @Enumerated(EnumType.STRING)
    @Column(name = "registration_status", columnDefinition = "ENUM('PENDING','APPROVED','REJECTED') DEFAULT 'PENDING'")
    private RegistrationStatus registrationStatus = RegistrationStatus.PENDING;

    @Column(name = "rejection_reason", length = 255)
    private String rejectionReason;

    @Column(name = "audited_by")
    private Long auditedBy;

    @Column(name = "audited_at")
    private LocalDateTime auditedAt;

    public enum UserLevel {
        frozen, observer, normal, good, excellent
    }

    public enum Role {
        USER, ADMIN
    }

    public enum RegistrationStatus {
        PENDING, APPROVED, REJECTED
    }
}