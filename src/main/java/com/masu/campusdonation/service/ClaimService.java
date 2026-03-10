package com.masu.campusdonation.service;

import com.masu.campusdonation.entity.Claim;
import com.masu.campusdonation.entity.Item;
import com.masu.campusdonation.entity.Notification;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.ClaimRepository;
import com.masu.campusdonation.repository.ItemRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ClaimService {

    @Autowired
    private ClaimRepository claimRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private NotificationService notificationService;

    /**
     * 创建认领申请
     */
    @Transactional
    public Claim createClaim(Item item, User applicant, String reason, String contactInfo) {
        // 清理旧的被拒绝/取消申请（逐条删除，不用 @Modifying 避免事务污染）
        List<Claim> oldClaims = claimRepository.findByApplicantIdAndItemId(applicant.getId(), item.getId());
        for (Claim old : oldClaims) {
            if (old.getStatus() == Claim.Status.REJECTED || old.getStatus() == Claim.Status.CANCELLED) {
                claimRepository.delete(old);
            }
        }

        boolean hasActive = claimRepository.existsActiveClaimByApplicantIdAndItemId(
                applicant.getId(), item.getId());
        if (hasActive) {
            throw new IllegalArgumentException("您已经申请过该物品，请勿重复申请");
        }

        Claim claim = new Claim();
        claim.setItem(item);
        claim.setApplicant(applicant);
        claim.setReason(reason);
        claim.setContactInfo(contactInfo);
        claim.setStatus(Claim.Status.PENDING);
        Claim saved = claimRepository.save(claim);

        // 直接同步写通知
        try {
            notificationService.createNotification(
                    item.getUser().getId(),
                    Notification.Type.claim_application,
                    "新的认领申请",
                    String.format("用户 %s 申请认领您的物品：%s", applicant.getUsername(), item.getTitle()),
                    saved.getId()
            );
        } catch (Exception e) {
            System.err.println("创建认领通知失败（不影响主流程）: " + e.getMessage());
        }

        return saved;
    }

    /**
     * 同意认领申请
     */
    @Transactional
    public Claim approveClaim(Claim claim) {
        Item item = claim.getItem();

        claim.setStatus(Claim.Status.APPROVED);
        claim.setApprovedAt(LocalDateTime.now());

        // 自动拒绝其他 PENDING 申请
        List<Claim> others = claimRepository.findByItemIdAndStatus(item.getId(), Claim.Status.PENDING);
        for (Claim other : others) {
            if (!other.getId().equals(claim.getId())) {
                other.setStatus(Claim.Status.REJECTED);
                other.setRejectionReason("物品已被他人领取");
                claimRepository.save(other);
            }
        }

        item.setStatus(Item.Status.RESERVED);
        item.setReservedAt(LocalDateTime.now());
        itemRepository.save(item);
        Claim updated = claimRepository.save(claim);

        try {
            notificationService.createNotification(
                    claim.getApplicant().getId(),
                    Notification.Type.claim_approved,
                    "申请已通过",
                    String.format("您申请认领的物品《%s》已通过审核，请联系发布者完成线下交接", item.getTitle()),
                    updated.getId()
            );
        } catch (Exception e) {
            System.err.println("创建通过通知失败（不影响主流程）: " + e.getMessage());
        }

        return updated;
    }

    /**
     * 拒绝认领申请
     */
    @Transactional
    public Claim rejectClaim(Claim claim, String rejectionReason) {
        claim.setStatus(Claim.Status.REJECTED);
        claim.setRejectionReason(rejectionReason);
        Claim updated = claimRepository.save(claim);

        Item item = claim.getItem();
        try {
            String content = String.format("您申请认领的物品《%s》未通过审核", item.getTitle());
            if (rejectionReason != null && !rejectionReason.isEmpty()) {
                content += "，拒绝原因：" + rejectionReason;
            }
            notificationService.createNotification(
                    claim.getApplicant().getId(),
                    Notification.Type.claim_rejected,
                    "申请被拒绝",
                    content,
                    updated.getId()
            );
        } catch (Exception e) {
            System.err.println("创建拒绝通知失败（不影响主流程）: " + e.getMessage());
        }

        return updated;
    }
}



