package com.masu.campusdonation.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "ratings")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Rating {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "claim_id", nullable = false)
    private Claim claim;

    @ManyToOne
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne
    @JoinColumn(name = "rater_id", nullable = false)
    private User rater; // 评价者

    @ManyToOne
    @JoinColumn(name = "rated_id", nullable = false)
    private User rated; // 被评价者

    @Column(nullable = false)
    private Integer rating; // 评分 1-5

    @Column(columnDefinition = "TEXT")
    private String comment; // 评价内容

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RatingType type; // 评价类型

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }

    public enum RatingType {
        DONOR_TO_RECEIVER,    // 捐赠者评价认领者
        RECEIVER_TO_DONOR     // 认领者评价捐赠者
    }
}

