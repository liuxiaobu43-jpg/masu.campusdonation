package com.masu.campusdonation.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "credit_records")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreditRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "change_amount", nullable = false)
    private Integer changeAmount;

    @Column(name = "new_score", nullable = false)
    private Integer newScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "change_type", nullable = false)
    private ChangeType changeType;

    @Column(name = "related_id")
    private Long relatedId;

    @Column(nullable = false, length = 500)
    private String description;

    @Column(name = "created_at", updatable = false, columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    private LocalDateTime createdAt;

    public enum ChangeType {
        donation, claim, comment, help, report,
        task, continuous, violation, recovery, admin
    }
}
