package com.masu.campusdonation.service;

import com.masu.campusdonation.dto.MessageDtos;
import com.masu.campusdonation.entity.Message;

import java.util.List;

/**
 * 私信服务接口
 */
public interface MessageService {

    /**
     * 发送私信
     * @param senderId 发送者ID
     * @param request 发送请求
     * @return 消息实体
     */
    Message send(Long senderId, MessageDtos.SendRequest request);

    /**
     * 获取与指定用户的会话记录
     * @param userId 当前用户ID
     * @param peerId 对方用户ID
     * @param itemId 对话ID
     * @param limit 获取数量限制
     * @return 消息列表
     */
    List<MessageDtos.MessageResponse> listConversation(Long userId, Long peerId, Long itemId, int limit);

    /**
     * 获取所有会话列表
     * @param userId 用户ID
     * @return 会话列表
     */
    List<MessageDtos.ConversationResponse> listConversations(Long userId);

    /**
     * 获取未读消息数量
     * @param userId 用户ID
     * @return 未读数量
     */
    int unreadCount(Long userId);

    /**
     * 标记与指定用户的会话为已读
     * @param userId 当前用户ID
     * @param peerId 对方用户ID
     * @param itemId 对话ID
     */
    void markConversationAsRead(Long userId, Long peerId, Long itemId);

    /**
     * 标记单条消息为已读
     * @param messageId 消息ID
     */
    void markMessageAsRead(Long messageId);
    
    /**
     * 删除用户的所有聊天记录
     * @param userId 用户ID
     */
    void deleteAllMessages(Long userId);
    
    /**
     * 删除单个对话
     * @param userId 用户ID
     * @param conversationId 对话ID
     */
    void deleteConversation(Long userId, Long conversationId);
}

