package com.masu.campusdonation.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class WebSocketMessage {

    private Long id;
    private Long senderId;
    private Long receiverId;
    private String content;
    private Boolean isRead;
    private LocalDateTime createdAt;
    private LocalDateTime readAt;
    private String type; // 消息类型：text, image, system
    private String senderName; // 发送者名称，用于前端显示
    
    // 用于系统通知的字段
    private Long relatedItemId;
    private String relatedItemTitle;
}
