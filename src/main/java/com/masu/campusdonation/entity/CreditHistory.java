package com.masu.campusdonation.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * 信用分变动记录实体
 */
@Entity
@Table(name = "credit_history")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreditHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "change_amount", nullable = false)
    private Integer changeAmount;      // 变动数额（正数为加分，负数为扣分）

    @Column(name = "balance_after", nullable = false)
    private Integer balanceAfter;      // 变动后余额

    @Column(length = 500)
    private String description;        // 变动描述

    @Enumerated(EnumType.STRING)
    @Column(name = "change_type", nullable = false)
    private ChangeType changeType;     // 变动类型

    @Column(name = "related_item_id")
    private Long relatedItemId;        // 关联物品ID（可选）

    @Column(name = "related_claim_id")
    private Long relatedClaimId;       // 关联领取记录ID（可选）

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    /**
     * 变动类型枚举
     */
    public enum ChangeType {
        DONATION,        // 捐赠获得
        CLAIM,           // 认领获得
        COMMENT,         // 评论获得
        REWARD,          // 奖励
        PENALTY,         // 惩罚
        SYSTEM,          // 系统调整
        REVIEW,          // 评价获得
        GOOD_RATING,     // 好评加分
        FAST_RESPONSE    // 快速响应加分
    }
}

