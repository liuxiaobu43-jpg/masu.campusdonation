package com.masu.campusdonation.service.impl;

import com.masu.campusdonation.dto.MessageDtos;
import com.masu.campusdonation.dto.WebSocketMessage;
import com.masu.campusdonation.entity.Conversation;
import com.masu.campusdonation.entity.Item;
import com.masu.campusdonation.entity.Message;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.ConversationRepository;
import com.masu.campusdonation.repository.ItemRepository;
import com.masu.campusdonation.repository.MessageRepository;
import com.masu.campusdonation.repository.UserRepository;
import com.masu.campusdonation.service.MessageService;
import com.masu.campusdonation.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class MessageServiceImpl implements MessageService {

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private ConversationRepository conversationRepository;

    @Autowired
    private UserRepository userRepository;
    
    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private NotificationService notificationService;

    @Override
    public Message send(Long senderId, MessageDtos.SendRequest request) {
        User sender = userRepository.findById(senderId)
                .orElseThrow(() -> new IllegalArgumentException("发送者不存在"));
        User receiver = userRepository.findById(request.getReceiverId())
                .orElseThrow(() -> new IllegalArgumentException("收件人不存在"));

        Message message = new Message();
        message.setSender(sender);
        message.setReceiver(receiver);
        message.setContent(request.getContent());
        message.setIsRead(false);
        message.setCreatedAt(LocalDateTime.now());

        Message saved = messageRepository.save(message);

        // 获取物品（如果提供了 itemId）
        Item item = null;
        if (request.getItemId() != null) {
            item = itemRepository.findById(request.getItemId()).orElse(null);
        }

        Conversation convo = findOrCreateConversation(sender, receiver, item);
        convo.setLastMessage(saved);
        convo.setLastMessageAt(saved.getCreatedAt());
        if (convo.getUser1().getId().equals(receiver.getId())) {
            convo.setUser1UnreadCount(convo.getUser1UnreadCount() + 1);
        } else {
            convo.setUser2UnreadCount(convo.getUser2UnreadCount() + 1);
        }
        conversationRepository.save(convo);
        
        // 创建通知（小铃铛）
        try {
            notificationService.createNotification(
                    receiver.getId(),
                    com.masu.campusdonation.entity.Notification.Type.message,
                    "新私信",
                    String.format("用户 %s 给你发来一条私信", sender.getUsername()),
                    convo.getId()
            );
        } catch (Exception e) {
            // ignore notification failure
        }

        // WebSocket消息推送
        WebSocketMessage webSocketMessage = new WebSocketMessage();
        webSocketMessage.setId(saved.getId());
        webSocketMessage.setSenderId(senderId);
        webSocketMessage.setReceiverId(request.getReceiverId());
        webSocketMessage.setContent(request.getContent());
        webSocketMessage.setIsRead(false);
        webSocketMessage.setCreatedAt(saved.getCreatedAt());
        webSocketMessage.setType("text");
        webSocketMessage.setSenderName(sender.getUsername());
        
        // 发送消息给接收者
        messagingTemplate.convertAndSendToUser(
                request.getReceiverId().toString(),
                "/queue/messages",
                webSocketMessage
        );
        
        // 发送消息给发送者（用于消息确认）
        messagingTemplate.convertAndSendToUser(
                senderId.toString(),
                "/queue/messages",
                webSocketMessage
        );

        return saved;
    }

    @Override
    public List<MessageDtos.MessageResponse> listConversation(Long currentUserId, Long peerId, Long itemId, int limit) {
        User current = userRepository.findById(currentUserId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        User peer = userRepository.findById(peerId)
                .orElseThrow(() -> new IllegalArgumentException("对方用户不存在"));

        // 找到对应物品的会话用于未读计数（如无item则按用户对）
        Optional<Conversation> convoOpt = (itemId != null)
                ? findConversationByItem(current.getId(), peer.getId(), itemId)
                : findConversation(current.getId(), peer.getId());

        // 拉取最近消息（按双方用户）
        List<Message> messages = messageRepository.findTop20BySenderIdAndReceiverIdOrderByCreatedAtDesc(current.getId(), peer.getId());
        messages.addAll(messageRepository.findTop20BySenderIdAndReceiverIdOrderByCreatedAtDesc(peer.getId(), current.getId()));
        messages.sort((a, b) -> a.getCreatedAt().compareTo(b.getCreatedAt()));

        List<MessageDtos.MessageResponse> responses = new ArrayList<>();
        for (Message m : messages) {
            MessageDtos.MessageResponse dto = new MessageDtos.MessageResponse();
            dto.setId(m.getId());
            dto.setSenderId(m.getSender().getId());
            dto.setReceiverId(m.getReceiver().getId());
            dto.setContent(m.getContent());
            dto.setIsRead(m.getIsRead());
            dto.setCreatedAt(m.getCreatedAt());
            dto.setReadAt(m.getReadAt());
            responses.add(dto);
        }

        // 标记未读为已读（针对找到的会话）
        if (convoOpt.isPresent()) {
            markConversationAsRead(currentUserId, peerId, itemId);
        }
        return responses;
    }

    @Override
    public List<MessageDtos.ConversationResponse> listConversations(Long currentUserId) {
        User current = userRepository.findById(currentUserId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        List<Conversation> convos = conversationRepository.findByUser1IdOrUser2IdOrderByLastMessageAtDesc(current.getId(), current.getId());
        List<MessageDtos.ConversationResponse> responses = new ArrayList<>();
        for (Conversation c : convos) {
            MessageDtos.ConversationResponse dto = new MessageDtos.ConversationResponse();
            dto.setConversationId(c.getId());
            boolean isUser1 = c.getUser1().getId().equals(current.getId());
            User peer = isUser1 ? c.getUser2() : c.getUser1();
            dto.setPeerId(peer.getId());
            dto.setPeerUsername(peer.getUsername());
            dto.setPeerAvatar(peer.getAvatarUrl());
            dto.setLastMessage(c.getLastMessage() != null ? c.getLastMessage().getContent() : null);
            dto.setLastMessageAt(c.getLastMessageAt());
            dto.setUnreadCount(isUser1 ? c.getUser1UnreadCount() : c.getUser2UnreadCount());

            // 添加用户信息
            dto.setPeerIsVerified(peer.getIsVerified());
            dto.setPeerUserLevel(peer.getUserLevel() != null ? peer.getUserLevel().name() : null);
            dto.setPeerCreditScore(peer.getCreditScore());

            // 添加物品信息
            if (c.getItem() != null) {
                dto.setItemId(c.getItem().getId());
                dto.setItemTitle(c.getItem().getTitle());
                // 获取第一张图片
                if (c.getItem().getImages() != null && !c.getItem().getImages().isEmpty()) {
                    dto.setItemImage(c.getItem().getImages().get(0));
                }
            }

            responses.add(dto);
        }
        return responses;
    }

    @Override
    public int unreadCount(Long currentUserId) {
        User current = userRepository.findById(currentUserId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        List<Conversation> convos = conversationRepository.findByUser1IdOrUser2IdOrderByLastMessageAtDesc(current.getId(), current.getId());
        int total = 0;
        for (Conversation c : convos) {
            boolean isUser1 = c.getUser1().getId().equals(current.getId());
            total += isUser1 ? c.getUser1UnreadCount() : c.getUser2UnreadCount();
        }
        return total;
    }

    @Override
    public void markConversationAsRead(Long currentUserId, Long peerId, Long itemId) {
        Optional<Conversation> convoOpt = (itemId != null)
                ? findConversationByItem(currentUserId, peerId, itemId)
                : findConversation(currentUserId, peerId);
        if (!convoOpt.isPresent()) {
            return;
        }
        Conversation convo = convoOpt.get();
        boolean isUser1 = convo.getUser1().getId().equals(currentUserId);
        if (isUser1) {
            convo.setUser1UnreadCount(0);
        } else {
            convo.setUser2UnreadCount(0);
        }
        conversationRepository.save(convo);

        // 同步更新消息为已读（对方发给当前用户的）
        List<Message> messages = messageRepository.findBySenderIdAndReceiverId(peerId, currentUserId);
        for (Message m : messages) {
            if (!Boolean.TRUE.equals(m.getIsRead())) {
                m.setIsRead(true);
                m.setReadAt(LocalDateTime.now());
            }
        }
        messageRepository.saveAll(messages);
    }

    private Conversation findOrCreateConversation(User userA, User userB, Item item) {
        // 为每个物品创建单独的对话
        Optional<Conversation> existing = Optional.empty();
        if (item != null) {
            existing = findConversationByItem(userA.getId(), userB.getId(), item.getId());
        }
        if (existing.isPresent()) {
            return existing.get();
        }
        
        // 如果没有找到对应物品的对话，创建新对话
        Conversation convo = new Conversation();
        convo.setUser1(userA);
        convo.setUser2(userB);
        convo.setItem(item);
        convo.setUser1UnreadCount(0);
        convo.setUser2UnreadCount(0);
        convo.setCreatedAt(LocalDateTime.now());
        convo.setUpdatedAt(LocalDateTime.now());
        convo.setLastMessageAt(LocalDateTime.now());
        return conversationRepository.save(convo);
    }
    
    private Optional<Conversation> findConversationByItem(Long userAId, Long userBId, Long itemId) {
        // 查找用户A和用户B之间关于特定物品的对话
        // 先尝试 user1=A, user2=B, item=itemId
        List<Conversation> convos1 = conversationRepository.findByUser1IdAndUser2IdAndItemId(userAId, userBId, itemId);
        if (!convos1.isEmpty()) {
            return Optional.of(convos1.get(0));
        }
        // 再尝试 user1=B, user2=A, item=itemId
        List<Conversation> convos2 = conversationRepository.findByUser1IdAndUser2IdAndItemId(userBId, userAId, itemId);
        if (!convos2.isEmpty()) {
            return Optional.of(convos2.get(0));
        }
        return Optional.empty();
    }

    private Optional<Conversation> findConversation(Long userAId, Long userBId) {
        List<Conversation> convos = conversationRepository.findByUser1IdAndUser2Id(userAId, userBId);
        if (!convos.isEmpty()) {
            return Optional.of(convos.get(0));
        }
        convos = conversationRepository.findByUser1IdAndUser2Id(userBId, userAId);
        if (!convos.isEmpty()) {
            return Optional.of(convos.get(0));
        }
        return Optional.empty();
    }

    @Override
    public void markMessageAsRead(Long messageId) {
        Message message = messageRepository.findById(messageId)
                .orElseThrow(() -> new IllegalArgumentException("消息不存在"));
        
        if (!Boolean.TRUE.equals(message.getIsRead())) {
            message.setIsRead(true);
            message.setReadAt(LocalDateTime.now());
            messageRepository.save(message);
            
            // 更新会话中的未读计数
            Optional<Conversation> convoOpt = findConversation(
                    message.getSender().getId(), message.getReceiver().getId());
            if (convoOpt.isPresent()) {
                Conversation convo = convoOpt.get();
                boolean isReceiverUser1 = convo.getUser1().getId().equals(message.getReceiver().getId());
                if (isReceiverUser1 && convo.getUser1UnreadCount() > 0) {
                    convo.setUser1UnreadCount(convo.getUser1UnreadCount() - 1);
                } else if (!isReceiverUser1 && convo.getUser2UnreadCount() > 0) {
                    convo.setUser2UnreadCount(convo.getUser2UnreadCount() - 1);
                }
                conversationRepository.save(convo);
            }
        }
    }
    
    @Override
    public void deleteAllMessages(Long userId) {
        // 查找用户参与的所有对话
        List<Conversation> conversations = conversationRepository.findByUser1IdOrUser2IdOrderByLastMessageAtDesc(userId, userId);
        
        for (Conversation conversation : conversations) {
            // 查找与该对话相关的所有消息
            List<Message> messages = messageRepository.findBySenderIdAndReceiverId(conversation.getUser1().getId(), conversation.getUser2().getId());
            messages.addAll(messageRepository.findBySenderIdAndReceiverId(conversation.getUser2().getId(), conversation.getUser1().getId()));
            
            // 删除这些消息
            if (!messages.isEmpty()) {
                messageRepository.deleteAll(messages);
            }
            
            // 删除对话
            conversationRepository.delete(conversation);
        }
    }
    
    @Override
    public void deleteConversation(Long userId, Long conversationId) {
        // 查找对话
        Conversation conversation = conversationRepository.findById(conversationId)
                .orElseThrow(() -> new IllegalArgumentException("对话不存在"));
        
        // 验证用户是否有权限删除该对话
        if (!conversation.getUser1().getId().equals(userId) && !conversation.getUser2().getId().equals(userId)) {
            throw new IllegalArgumentException("无权限删除此对话");
        }
        
        // 查找与该对话相关的所有消息
        List<Message> messages = messageRepository.findBySenderIdAndReceiverId(conversation.getUser1().getId(), conversation.getUser2().getId());
        messages.addAll(messageRepository.findBySenderIdAndReceiverId(conversation.getUser2().getId(), conversation.getUser1().getId()));
        
        // 删除这些消息
        if (!messages.isEmpty()) {
            messageRepository.deleteAll(messages);
        }
        
        // 删除对话
        conversationRepository.delete(conversation);
    }
}

