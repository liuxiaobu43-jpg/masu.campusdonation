package com.masu.campusdonation.listener;

import com.masu.campusdonation.entity.Notification;
import com.masu.campusdonation.event.ClaimApprovedEvent;
import com.masu.campusdonation.event.ClaimCreatedEvent;
import com.masu.campusdonation.event.ClaimRejectedEvent;
import com.masu.campusdonation.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class ClaimEventListener {

    @Autowired
    private NotificationService notificationService;

    /**
     * 主事务提交后创建"新认领申请"通知，发给捐赠者
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleClaimCreated(ClaimCreatedEvent event) {
        System.out.println("=== 处理认领创建事件（主事务已提交）===");
        System.out.println("捐赠者ID: " + event.getDonorId());
        System.out.println("申请人名称: " + event.getApplicantName());
        System.out.println("物品标题: " + event.getItemTitle());
        System.out.println("认领ID: " + event.getClaimId());

        try {
            notificationService.createNotification(
                event.getDonorId(),
                Notification.Type.claim_application,
                "新的认领申请",
                String.format("用户 %s 申请认领您的物品：%s", event.getApplicantName(), event.getItemTitle()),
                event.getClaimId()
            );
            System.out.println("通知创建成功");
        } catch (Exception e) {
            System.out.println("通知创建失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 主事务提交后创建"申请已通过"通知，发给申请人
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleClaimApproved(ClaimApprovedEvent event) {
        System.out.println("=== 处理认领批准事件（主事务已提交）===");
        System.out.println("申请人ID: " + event.getApplicantId());
        System.out.println("物品标题: " + event.getItemTitle());
        System.out.println("认领ID: " + event.getClaimId());

        try {
            notificationService.createNotification(
                event.getApplicantId(),
                Notification.Type.claim_approved,
                "申请已通过",
                String.format("您申请认领的物品《%s》已通过审核，请联系发布者完成线下交接", event.getItemTitle()),
                event.getClaimId()
            );
            System.out.println("通知创建成功");
        } catch (Exception e) {
            System.out.println("通知创建失败: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * 主事务提交后创建"申请被拒绝"通知，发给申请人
     */
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleClaimRejected(ClaimRejectedEvent event) {
        System.out.println("=== 处理认领拒绝事件（主事务已提交）===");
        System.out.println("申请人ID: " + event.getApplicantId());
        System.out.println("物品标题: " + event.getItemTitle());
        System.out.println("拒绝原因: " + event.getRejectionReason());
        System.out.println("认领ID: " + event.getClaimId());

        try {
            String content = String.format("您申请认领的物品《%s》未通过审核", event.getItemTitle());
            if (event.getRejectionReason() != null && !event.getRejectionReason().isEmpty()) {
                content += String.format("，拒绝原因：%s", event.getRejectionReason());
            }
            notificationService.createNotification(
                event.getApplicantId(),
                Notification.Type.claim_rejected,
                "申请被拒绝",
                content,
                event.getClaimId()
            );
            System.out.println("通知创建成功");
        } catch (Exception e) {
            System.out.println("通知创建失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}