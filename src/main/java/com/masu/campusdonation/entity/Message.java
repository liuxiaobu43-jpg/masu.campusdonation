package com.masu.campusdonation.entity;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import javax.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "messages", indexes = {
    @Index(name = "idx_messages_sender_id", columnList = "sender_id"),
    @Index(name = "idx_messages_receiver_id", columnList = "receiver_id"),
    @Index(name = "idx_messages_created_at", columnList = "created_at"),
    @Index(name = "idx_messages_sender_receiver", columnList = "sender_id, receiver_id"),
    @Index(name = "idx_messages_receiver_sender", columnList = "receiver_id, sender_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name = "sender_id", nullable = false)
    private User sender;

    @ManyToOne
    @JoinColumn(name = "receiver_id", nullable = false)
    private User receiver;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String content;

    @Column(name = "is_read", columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean isRead = false;

    @Column(name = "is_deleted_by_sender", columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean isDeletedBySender = false;

    @Column(name = "is_deleted_by_receiver", columnDefinition = "BOOLEAN DEFAULT FALSE")
    private Boolean isDeletedByReceiver = false;

    @Column(name = "created_at", updatable = false, columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP")
    private LocalDateTime createdAt;

    @Column(name = "read_at")
    private LocalDateTime readAt;

    @PrePersist
    public void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (isRead == null) {
            isRead = false;
        }
        if (isDeletedBySender == null) {
            isDeletedBySender = false;
        }
        if (isDeletedByReceiver == null) {
            isDeletedByReceiver = false;
        }
    }
}
