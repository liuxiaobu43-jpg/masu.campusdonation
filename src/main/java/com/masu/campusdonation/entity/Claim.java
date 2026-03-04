package com.masu.campusdonation.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "claims", indexes = {
    @Index(name = "idx_claims_item_id", columnList = "item_id"),
    @Index(name = "idx_claims_applicant_id", columnList = "applicant_id"),
    @Index(name = "idx_claims_status", columnList = "status"),
    @Index(name = "idx_claims_item_status", columnList = "item_id, status"),
    @Index(name = "idx_claims_applicant_status", columnList = "applicant_id, status")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne
    @JoinColumn(name = "applicant_id", nullable = false)
    private User applicant;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String reason;

    @Column(name = "contact_info", length = 100)
    private String contactInfo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Status status = Status.PENDING;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    @Column(name = "receiver_confirmed", columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean receiverConfirmed = false; // 认领者是否确认收到

    @Column(name = "receiver_confirmed_at")
    private LocalDateTime receiverConfirmedAt;

    @Column(name = "donor_confirmed", columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean donorConfirmed = false; // 捐赠者是否确认完成

    @Column(name = "donor_confirmed_at")
    private LocalDateTime donorConfirmedAt;

    @Column(name = "receiver_feedback", columnDefinition = "TEXT")
    private String receiverFeedback; // 认领者反馈

    @Column(name = "donor_feedback", columnDefinition = "TEXT")
    private String donorFeedback; // 捐赠者反馈

    @Column(name = "created_at", updatable = false, columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) {
            createdAt = now;
        }
        if (updatedAt == null) {
            updatedAt = now;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public enum Status {
        PENDING,          // 待领取（已申请，等待领取人线下交接确认）
        APPROVED,         // 历史兼容/已通过
        REJECTED,         // 已拒绝（保留兼容）
        CANCELLED,        // 已取消
        PENDING_RATING,   // 待评价（领取人已确认收到，等待评价）
        COMPLETED         // 已完成
    }
}