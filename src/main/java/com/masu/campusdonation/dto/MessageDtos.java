package com.masu.campusdonation.dto;

import lombok.Data;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotNull;
import java.time.LocalDateTime;

public class MessageDtos {

    @Data
    public static class SendRequest {
        @NotNull(message = "收件人ID不能为空")
        private Long receiverId;

        @NotBlank(message = "消息内容不能为空")
        private String content;

        private Long itemId; // 可选：关联的物品ID
    }

    @Data
    public static class MessageResponse {
        private Long id;
        private Long senderId;
        private Long receiverId;
        private String content;
        private Boolean isRead;
        private LocalDateTime createdAt;
        private LocalDateTime readAt;
    }

    @Data
    public static class ConversationResponse {
        private Long conversationId;
        private Long peerId;
        private String peerUsername;
        private String peerAvatar;
        private String lastMessage;
        private LocalDateTime lastMessageAt;
        private Integer unreadCount;
        // 用户信息
        private Boolean peerIsVerified;
        private String peerUserLevel;
        private Integer peerCreditScore;
        // 物品信息
        private Long itemId;
        private String itemTitle;
        private String itemImage;
    }

    @Data
    public static class UnreadCountResponse {
        private Integer totalUnread;
    }
}

