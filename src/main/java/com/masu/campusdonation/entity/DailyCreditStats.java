package com.masu.campusdonation.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import javax.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "daily_credit_stats")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DailyCreditStats {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "stat_date", nullable = false, columnDefinition = "DATE")
    private LocalDate statDate;

    @Column(name = "comment_points", columnDefinition = "INT DEFAULT 0")
    private Integer commentPoints = 0;

    @Column(name = "help_points", columnDefinition = "INT DEFAULT 0")
    private Integer helpPoints = 0;

    @Column(name = "total_points", columnDefinition = "INT DEFAULT 0")
    private Integer totalPoints = 0;

    @Column(name = "created_at", updatable = false, columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    private LocalDateTime createdAt;

    @Column(name = "updated_at", columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP")
    private LocalDateTime updatedAt;
}
