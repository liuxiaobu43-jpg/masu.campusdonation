package com.masu.campusdonation.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

/**
 * 审核记录实体
 */
@Entity
@Table(name = "audit_records", indexes = {
    @Index(name = "idx_audit_item_id", columnList = "item_id"),
    @Index(name = "idx_audit_created_at", columnList = "created_at DESC")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class AuditRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "item_id", nullable = false)
    private Long itemId;

    @Column(name = "audit_type", nullable = false, length = 20)
    private String auditType; // AI, RULE, MANUAL

    @Column(name = "audit_content", columnDefinition = "TEXT")
    private String auditContent; // 审核的内容（标题+描述）

    @Column(name = "pass", nullable = false)
    private Boolean pass;

    @Column(name = "reason", columnDefinition = "TEXT")
    private String reason;

    @Column(name = "confidence")
    private Integer confidence;

    @Column(name = "optimization_suggestion", columnDefinition = "TEXT")
    private String optimizationSuggestion;

    @Column(name = "auditor_id")
    private Long auditorId; // 人工审核时的管理员ID

    @Column(name = "auditor_name", length = 50)
    private String auditorName; // 人工审核时的管理员名称

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}

