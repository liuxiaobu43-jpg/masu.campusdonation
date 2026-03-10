package com.masu.campusdonation.controller;

import com.masu.campusdonation.dto.ApiResponse;
import com.masu.campusdonation.dto.MessageDtos;
import com.masu.campusdonation.entity.Message;
import com.masu.campusdonation.repository.UserRepository;
import com.masu.campusdonation.service.MessageService;
import com.masu.campusdonation.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/messages")
public class MessageController {

    @Autowired
    private MessageService messageService;

    @Autowired
    private UserRepository userRepository;

    @PostMapping
    public ApiResponse<?> send(@Validated @RequestBody MessageDtos.SendRequest request, Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        Message message = messageService.send(userId, request);
        MessageDtos.MessageResponse resp = toMessageResponse(message);
        return ApiResponse.success("发送成功", resp);
    }

    @GetMapping("/conversation/{peerId}")
    public ApiResponse<?> conversation(@PathVariable Long peerId,
                                       @RequestParam(required = false) Long itemId,
                                       @RequestParam(defaultValue = "20") int limit,
                                       Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        List<MessageDtos.MessageResponse> list = messageService.listConversation(userId, peerId, itemId, limit);
        return ApiResponse.success("获取会话成功", list);
    }

    @GetMapping
    public ApiResponse<?> conversations(Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        List<MessageDtos.ConversationResponse> list = messageService.listConversations(userId);
        return ApiResponse.success("获取会话列表成功", list);
    }

    @GetMapping("/unread-count")
    public ApiResponse<?> unreadCount(Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        int count = messageService.unreadCount(userId);
        MessageDtos.UnreadCountResponse resp = new MessageDtos.UnreadCountResponse();
        resp.setTotalUnread(count);
        return ApiResponse.success("获取未读数成功", resp);
    }

    @PostMapping("/conversation/{peerId}/read")
    public ApiResponse<?> markRead(@PathVariable Long peerId,
                                   @RequestParam(required = false) Long itemId,
                                   Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        messageService.markConversationAsRead(userId, peerId, itemId);
        return ApiResponse.success("已标记为已读", null);
    }
    
    @DeleteMapping
    public ApiResponse<?> deleteAllMessages(Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        messageService.deleteAllMessages(userId);
        return ApiResponse.success("所有聊天记录已删除", null);
    }
    
    @DeleteMapping("/conversation/{conversationId}")
    public ApiResponse<?> deleteConversation(@PathVariable Long conversationId, Authentication authentication) {
        Long userId = getCurrentUserId(authentication);
        messageService.deleteConversation(userId, conversationId);
        return ApiResponse.success("对话已删除", null);
    }

    private Long getCurrentUserId(Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        return userDetails.getId();
    }

    private MessageDtos.MessageResponse toMessageResponse(Message m) {
        MessageDtos.MessageResponse dto = new MessageDtos.MessageResponse();
        dto.setId(m.getId());
        dto.setSenderId(m.getSender().getId());
        dto.setReceiverId(m.getReceiver().getId());
        dto.setContent(m.getContent());
        dto.setIsRead(m.getIsRead());
        dto.setCreatedAt(m.getCreatedAt());
        dto.setReadAt(m.getReadAt());
        return dto;
    }
}

