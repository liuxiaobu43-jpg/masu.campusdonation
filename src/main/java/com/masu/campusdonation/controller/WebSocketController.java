package com.masu.campusdonation.controller;

import com.masu.campusdonation.dto.WebSocketMessage;
import com.masu.campusdonation.entity.Conversation;
import com.masu.campusdonation.entity.Message;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.ConversationRepository;
import com.masu.campusdonation.repository.MessageRepository;
import com.masu.campusdonation.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Controller
public class WebSocketController {

    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    
    @Autowired
    private MessageRepository messageRepository;
    
    @Autowired
    private ConversationRepository conversationRepository;
    
    @Autowired
    private UserRepository userRepository;

    /**
     * 处理客户端发送的聊天消息
     */
    @MessageMapping("/chat")
    public void handleChatMessage(@Payload WebSocketMessage webSocketMessage, Principal principal) {
        // 保存消息到数据库
        Message message = new Message();
        User sender = userRepository.findById(webSocketMessage.getSenderId()).orElseThrow();
        User receiver = userRepository.findById(webSocketMessage.getReceiverId()).orElseThrow();
        
        message.setSender(sender);
        message.setReceiver(receiver);
        message.setContent(webSocketMessage.getContent());
        message.setIsRead(false);
        message.setCreatedAt(LocalDateTime.now());
        
        // 直接保存消息到数据库，不通过service层
        Message savedMessage = messageRepository.save(message);
        
        // 转换为WebSocket消息格式
        webSocketMessage.setId(savedMessage.getId());
        webSocketMessage.setIsRead(savedMessage.getIsRead());
        webSocketMessage.setCreatedAt(savedMessage.getCreatedAt());
        webSocketMessage.setReadAt(savedMessage.getReadAt());
        
        // 获取发送者名称
        webSocketMessage.setSenderName(sender.getUsername());
        
        // 更新会话信息
        Conversation convo = findOrCreateConversation(sender, receiver);
        convo.setLastMessage(savedMessage);
        convo.setLastMessageAt(savedMessage.getCreatedAt());
        if (convo.getUser1().getId().equals(receiver.getId())) {
            convo.setUser1UnreadCount(convo.getUser1UnreadCount() + 1);
        } else {
            convo.setUser2UnreadCount(convo.getUser2UnreadCount() + 1);
        }
        conversationRepository.save(convo);
        
        // 发送消息给接收者
        messagingTemplate.convertAndSendToUser(
                webSocketMessage.getReceiverId().toString(),
                "/queue/messages",
                webSocketMessage
        );
        
        // 发送消息给发送者（用于消息确认）
        messagingTemplate.convertAndSendToUser(
                webSocketMessage.getSenderId().toString(),
                "/queue/messages",
                webSocketMessage
        );
    }
    
    /**
     * 查找或创建会话
     */
    private Conversation findOrCreateConversation(User userA, User userB) {
        List<Conversation> first = conversationRepository.findByUser1IdAndUser2Id(userA.getId(), userB.getId());
        if (!first.isEmpty()) {
            return first.get(0);
        }
        
        List<Conversation> second = conversationRepository.findByUser1IdAndUser2Id(userB.getId(), userA.getId());
        if (!second.isEmpty()) {
            return second.get(0);
        }
        
        Conversation convo = new Conversation();
        convo.setUser1(userA);
        convo.setUser2(userB);
        convo.setUser1UnreadCount(0);
        convo.setUser2UnreadCount(0);
        convo.setCreatedAt(LocalDateTime.now());
        convo.setUpdatedAt(LocalDateTime.now());
        convo.setLastMessageAt(LocalDateTime.now());
        return conversationRepository.save(convo);
    }
    
    /**
     * 处理消息已读确认
     */
    @MessageMapping("/message/read")
    public void handleMessageRead(@Payload WebSocketMessage webSocketMessage) {
        // 更新消息状态为已读
        Message message = messageRepository.findById(webSocketMessage.getId())
                .orElseThrow(() -> new IllegalArgumentException("消息不存在"));
        
        if (!Boolean.TRUE.equals(message.getIsRead())) {
            message.setIsRead(true);
            message.setReadAt(LocalDateTime.now());
            messageRepository.save(message);
        }
        
        // 通知发送者消息已读
        webSocketMessage.setIsRead(true);
        webSocketMessage.setReadAt(LocalDateTime.now());
        
        messagingTemplate.convertAndSendToUser(
                webSocketMessage.getSenderId().toString(),
                "/queue/messages/read",
                webSocketMessage
        );
    }
    
    /**
     * 广播系统通知
     */
    @MessageMapping("/system/notify")
    @SendTo("/topic/system")
    public WebSocketMessage broadcastSystemNotification(@Payload WebSocketMessage message) {
        return message;
    }
}
