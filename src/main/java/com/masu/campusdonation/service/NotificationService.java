package com.masu.campusdonation.service;

import com.masu.campusdonation.entity.Notification;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.NotificationRepository;
import com.masu.campusdonation.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private UserRepository userRepository;


    /**
     * 创建通知（在独立事务中执行，避免失败时污染外部事务）
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Notification createNotification(Long userId, Notification.Type type, String title, String content, Long relatedId) {
        return createNotification(userId, type, title, content, relatedId, null);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    private Notification createNotification(Long userId, Notification.Type type, String title, String content, Long relatedId, Long commentId) {
        try {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("用户不存在"));

            Notification notification = new Notification();
            notification.setUser(user);
            notification.setType(type);
            notification.setTitle(title);
            notification.setContent(content);
            notification.setRelatedId(relatedId);
            notification.setCommentId(commentId);
            notification.setIsRead(false);
            notification.setCreatedAt(LocalDateTime.now());

            notification = notificationRepository.save(notification);
            log.info("创建通知成功，用户ID: {}, 类型: {}, 标题: {}, relatedId: {}, commentId: {}", userId, type, title, relatedId, commentId);
            return notification;
        } catch (Exception e) {
            log.error("创建通知失败，用户ID: {}, 类型: {}, 标题: {}", userId, type, title, e);
            // 捕获异常，避免影响外部事务
            return null;
        }
    }

    /**
     * 获取用户的所有通知
     */
    public List<Notification> getUserNotifications(Long userId) {
        return notificationRepository.findByUserIdOrderByCreatedAtDesc(userId);
    }

    /**
     * 获取用户的未读通知
     */
    public List<Notification> getUnreadNotifications(Long userId) {
        return notificationRepository.findByUserIdAndIsReadFalseOrderByCreatedAtDesc(userId);
    }

    /**
     * 获取用户未读通知数量
     */
    public long getUnreadCount(Long userId) {
        return notificationRepository.countByUserIdAndIsReadFalse(userId);
    }

    /**
     * 标记通知为已读
     */
    public void markAsRead(Long notificationId, Long userId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new RuntimeException("通知不存在"));

        if (!notification.getUser().getId().equals(userId)) {
            throw new RuntimeException("无权限操作该通知");
        }

        notification.setIsRead(true);
        notification.setReadAt(LocalDateTime.now());
        notificationRepository.save(notification);
        log.info("标记通知为已读，通知ID: {}", notificationId);
    }

    /**
     * 标记所有通知为已读
     */
    public void markAllAsRead(Long userId) {
        List<Notification> unreadNotifications = getUnreadNotifications(userId);
        for (Notification notification : unreadNotifications) {
            notification.setIsRead(true);
            notification.setReadAt(LocalDateTime.now());
        }
        notificationRepository.saveAll(unreadNotifications);
        log.info("标记所有通知为已读，用户ID: {}, 数量: {}", userId, unreadNotifications.size());
    }

    /**
     * 创建认领申请通知（给物品所有者）
     */
    public Notification createClaimApplicationNotification(Long donorId, Long claimId, String itemTitle, String applicantName) {
        String title = "新的认领申请";
        String content = String.format("用户 %s 申请认领您的物品：%s", applicantName, itemTitle);
        return createNotification(donorId, Notification.Type.claim_application, title, content, claimId);
    }

    /**
     * 创建申请通过通知（给申请人）
     */
    public Notification createClaimApprovedNotification(Long applicantId, Long claimId, String itemTitle) {
        String title = "申请已通过";
        String content = String.format("您申请认领的物品《%s》已通过审核，请联系发布者完成线下交接", itemTitle);
        return createNotification(applicantId, Notification.Type.claim_approved, title, content, claimId);
    }

    /**
     * 创建申请拒绝通知（给申请人）
     */
    public Notification createClaimRejectedNotification(Long applicantId, Long claimId, String itemTitle, String rejectionReason) {
        String title = "申请被拒绝";
        String content = String.format("您申请认领的物品《%s》未通过审核", itemTitle);
        if (rejectionReason != null && !rejectionReason.isEmpty()) {
            content += String.format("，拒绝原因：%s", rejectionReason);
        }
        return createNotification(applicantId, Notification.Type.claim_rejected, title, content, claimId);
    }

    /**
     * 创建注册审核通过通知
     */
    public Notification createRegistrationApprovedNotification(Long userId) {
        String title = "账号审核通过";
        String content = "您的账号已通过管理员审核，现在可以正常登录使用";
        return createNotification(userId, Notification.Type.registration_approved, title, content, null);
    }

    /**
     * 创建注册审核拒绝通知
     */
    public Notification createRegistrationRejectedNotification(Long userId, String reason) {
        String title = "账号审核未通过";
        String content = "您的账号未通过审核";
        if (reason != null && !reason.isEmpty()) {
            content += "，原因：" + reason;
        }
        return createNotification(userId, Notification.Type.registration_rejected, title, content, null);
    }

    /**
     * 创建评论通知（给物品发布者）
     */
    public Notification createCommentNotification(Long itemOwnerId, Long itemId, Long commentId, String itemTitle, String commenterName) {
        // 与回复通知保持同一风格
        String title = "新回复通知";
        String content = String.format("用户 %s 回复了您在物品《%s》下的评论", commenterName, itemTitle);
        return createNotification(itemOwnerId, Notification.Type.comment, title, content, itemId, commentId);
    }

    /**
     * 创建评论回复通知（给被回复的用户）
     */
    public Notification createCommentReplyNotification(Long repliedUserId, Long itemId, Long commentId, String itemTitle, String replierName) {
        String title = "新回复通知";
        String content = String.format("用户 %s 回复了您在物品《%s》下的评论", replierName, itemTitle);
        return createNotification(repliedUserId, Notification.Type.comment, title, content, itemId, commentId);
    }

    /**
     * 创建物品下架通知（给物品发布者）
     */
    public Notification createItemRemovedNotification(Long userId, Long itemId, String itemTitle) {
        String title = "物品已下架";
        String content = String.format("经审核，您发布的物品\"%s\"出现违规，现在已下架", itemTitle);
        return createNotification(userId, Notification.Type.system, title, content, itemId);
    }
}
