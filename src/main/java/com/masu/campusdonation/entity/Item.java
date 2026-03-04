package com.masu.campusdonation.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;
import javax.validation.constraints.Size;

@Entity
@Table(name = "items", indexes = {
    @Index(name = "idx_items_created_at", columnList = "created_at"),
    @Index(name = "idx_items_status", columnList = "status"),
    @Index(name = "idx_items_user_id", columnList = "user_id"),
    @Index(name = "idx_items_category", columnList = "category"),
    @Index(name = "idx_items_status_created_at", columnList = "status, created_at DESC")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 100)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(name = "condition_level", nullable = false)
    private ConditionLevel conditionLevel;

    @Column(columnDefinition = "TEXT", nullable = false)
    @Size(min = 10, max = 350, message = "物品描述长度必须在10-350个字符之间")
    private String description;

    @Column(name = "images", columnDefinition = "JSON")
    @Convert(converter = com.masu.campusdonation.converter.StringListConverter.class)
    private java.util.List<String> images;

    @Enumerated(EnumType.STRING)
    @Column(name = "pickup_method", nullable = false)
    private PickupMethod pickupMethod;

    @Column(name = "pickup_location", length = 200)
    private String pickupLocation;

    @Column(name = "min_credit_score", columnDefinition = "INT DEFAULT 0")
    private Integer minCreditScore = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "ENUM('AVAILABLE', 'RESERVED', 'DONATED', 'REMOVED') DEFAULT 'AVAILABLE'")
    private Status status = Status.AVAILABLE;

    @Column(name = "remove_reason", columnDefinition = "TEXT")
    private String removeReason;

    @Column(name = "view_count", columnDefinition = "INT DEFAULT 0")
    private Integer viewCount = 0;

    @Column(name = "like_count", columnDefinition = "INT DEFAULT 0")
    private Integer likeCount = 0;

    @Column(name = "share_count", columnDefinition = "INT DEFAULT 0")
    private Integer shareCount = 0;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Column(name = "reserved_at")
    private LocalDateTime reservedAt;

    @Column(name = "donated_at")
    private LocalDateTime donatedAt;

    @Column(name = "removed_at")
    private LocalDateTime removedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
        if (status == null) {
            status = Status.AVAILABLE;
        }
        if (viewCount == null) {
            viewCount = 0;
        }
        if (likeCount == null) {
            likeCount = 0;
        }
        if (shareCount == null) {
            shareCount = 0;
        }
        if (minCreditScore == null) {
            minCreditScore = 0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum Category {
        TEXTBOOK, CLOTHING, STATIONERY, ELECTRONICS, DAILY, OTHER
    }

    public enum ConditionLevel {
        NEW, LIKE_NEW, GOOD, FAIR, POOR
    }

    public enum PickupMethod {
        SELF_PICKUP, MAIL_ON_DELIVERY
    }

    public enum Status {
        AVAILABLE, RESERVED, DONATED, REMOVED, PENDING_AUDIT, REJECTED, PENDING_REVIEW
    }
}