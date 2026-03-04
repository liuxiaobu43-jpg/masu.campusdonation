package com.masu.campusdonation.controller;

import com.masu.campusdonation.dto.ApiResponse;
import com.masu.campusdonation.entity.Claim;
import com.masu.campusdonation.entity.Item;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.ClaimRepository;
import com.masu.campusdonation.repository.ItemRepository;
import com.masu.campusdonation.repository.UserRepository;
import com.masu.campusdonation.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/claims")
public class ClaimController {

    @Autowired
    private ClaimRepository claimRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * 创建认领申请
     */
    @PostMapping
    @Transactional
    public ApiResponse<?> createClaim(
            @RequestBody Map<String, Object> request,
            Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);
            Long itemId = Long.valueOf(request.get("itemId").toString());
            String reason = request.get("reason").toString();
            String contactInfo = request.get("contactInfo") != null ? request.get("contactInfo").toString() : null;

            // 验证物品是否存在
            Item item = itemRepository.findById(itemId)
                    .orElseThrow(() -> new IllegalArgumentException("物品不存在"));

            // 验证物品状态
            if (item.getStatus() != Item.Status.AVAILABLE) {
                throw new IllegalArgumentException("物品当前不可认领");
            }

            // 验证用户是否为物品发布者
            if (item.getUser().getId().equals(currentUser.getId())) {
                throw new IllegalArgumentException("不能认领自己发布的物品");
            }

            // 验证用户信用分
            if (currentUser.getCreditScore() < item.getMinCreditScore()) {
                throw new IllegalArgumentException("信用分不足，无法认领该物品");
            }

            // 检查是否已经申请过该物品
            boolean hasActiveClaim = claimRepository.existsActiveClaimByApplicantIdAndItemId(currentUser.getId(), itemId);
            System.out.println("=== 检查重复申请 ===");
            System.out.println("用户ID: " + currentUser.getId());
            System.out.println("物品ID: " + itemId);
            System.out.println("是否有活跃申请: " + hasActiveClaim);
            
            if (hasActiveClaim) {
                throw new IllegalArgumentException("您已经申请过该物品，请勿重复申请");
            }

            // 创建认领申请
            Claim claim = new Claim();
            claim.setItem(item);
            claim.setApplicant(currentUser);
            claim.setReason(reason);
            claim.setContactInfo(contactInfo);
            claim.setStatus(Claim.Status.PENDING);

            Claim savedClaim = claimRepository.save(claim);

            return ApiResponse.success("认领申请提交成功", savedClaim);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "提交认领申请失败: " + e.getMessage());
        }
    }

    /**
     * 同意认领申请
     */
    @PostMapping("/{id}/approve")
    public ApiResponse<?> approveClaim(
            @PathVariable Long id,
            Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);

            // 验证认领申请是否存在
            Claim claim = claimRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("认领申请不存在"));

            // 验证权限：只有物品发布者可以同意
            Item item = claim.getItem();
            if (!item.getUser().getId().equals(currentUser.getId())) {
                throw new IllegalArgumentException("无权限处理此认领申请");
            }

            // 验证物品状态
            if (item.getStatus() != Item.Status.AVAILABLE) {
                throw new IllegalArgumentException("物品当前不可认领");
            }

            // 同意认领申请
            claim.setStatus(Claim.Status.APPROVED); // 已通过
            claim.setApprovedAt(LocalDateTime.now());

            // 更新物品状态为已保留
            item.setStatus(Item.Status.RESERVED);
            item.setReservedAt(LocalDateTime.now());

            itemRepository.save(item);
            Claim updatedClaim = claimRepository.save(claim);

            return ApiResponse.success("已同意认领申请", updatedClaim);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "同意认领申请失败: " + e.getMessage());
        }
    }

    /**
     * 拒绝认领申请
     */
    @PostMapping("/{id}/reject")
    public ApiResponse<?> rejectClaim(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> request,
            Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);
            String rejectionReason = request != null ? request.get("rejectionReason") : "申请未通过";

            // 验证认领申请是否存在
            Claim claim = claimRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("认领申请不存在"));

            // 验证权限：只有物品发布者可以拒绝
            Item item = claim.getItem();
            if (!item.getUser().getId().equals(currentUser.getId())) {
                throw new IllegalArgumentException("无权限处理此认领申请");
            }

            // 拒绝认领申请
            claim.setStatus(Claim.Status.REJECTED);
            claim.setRejectionReason(rejectionReason);

            Claim updatedClaim = claimRepository.save(claim);

            return ApiResponse.success("已拒绝认领申请", updatedClaim);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "拒绝认领申请失败: " + e.getMessage());
        }
    }

    /**
     * 确认领取（领取者确认收到）
     * 只有发布者先确认交出后，领取者才能确认收到
     */
    @PostMapping("/{id}/confirm-receive")
    public ApiResponse<?> confirmReceive(
            @PathVariable Long id,
            Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);

            // 验证认领申请是否存在
            Claim claim = claimRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("认领申请不存在"));

            // 验证权限：只有认领者可以确认领取
            if (!claim.getApplicant().getId().equals(currentUser.getId())) {
                throw new IllegalArgumentException("无权限确认领取");
            }

            // 验证认领状态
            if (claim.getStatus() != Claim.Status.APPROVED) {
                throw new IllegalArgumentException("认领申请状态不正确");
            }

            // 验证发布者是否已确认交出
            if (!Boolean.TRUE.equals(claim.getDonorConfirmed())) {
                throw new IllegalArgumentException("发布者尚未确认交出，请等待发布者确认");
            }

            // 领取者确认收到
            claim.setStatus(Claim.Status.PENDING_RATING);
            claim.setReceiverConfirmed(true);
            claim.setReceiverConfirmedAt(LocalDateTime.now());

            // 更新物品状态为已捐赠
            Item item = claim.getItem();
            item.setStatus(Item.Status.DONATED);
            item.setDonatedAt(LocalDateTime.now());

            itemRepository.save(item);
            Claim updatedClaim = claimRepository.save(claim);

            return ApiResponse.success("确认收到成功，交易进入待评价状态", updatedClaim);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "确认领取失败: " + e.getMessage());
        }
    }

    /**
     * 发布者确认交出
     * 只设置donorConfirmed标志，不改变状态，等待领取者确认收到
     */
    @PostMapping("/{id}/confirm-donate")
    public ApiResponse<?> confirmDonate(
            @PathVariable Long id,
            Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);

            // 验证认领申请是否存在
            Claim claim = claimRepository.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("认领申请不存在"));

            // 验证权限：只有物品发布者可以确认交出
            Item item = claim.getItem();
            if (!item.getUser().getId().equals(currentUser.getId())) {
                throw new IllegalArgumentException("无权限确认交出");
            }

            // 验证认领状态
            if (claim.getStatus() != Claim.Status.APPROVED) {
                throw new IllegalArgumentException("认领申请状态不正确");
            }

            // 确认交出（只设置标志，不改变状态）
            claim.setDonorConfirmed(true);
            claim.setDonorConfirmedAt(LocalDateTime.now());

            Claim updatedClaim = claimRepository.save(claim);

            return ApiResponse.success("确认交出成功，等待领取者确认收到", updatedClaim);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "确认交出失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户的认领申请列表
     */
    @GetMapping("/my")
    public ApiResponse<?> getMyClaims(Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);
            List<Claim> claims = claimRepository.findByApplicantId(currentUser.getId());
            return ApiResponse.success("获取认领申请列表成功", claims);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "获取认领申请列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取物品的认领申请列表
     */
    @GetMapping("/item/{itemId}")
    public ApiResponse<?> getClaimsByItemId(
            @PathVariable Long itemId,
            Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);

            // 验证物品是否存在
            Item item = itemRepository.findById(itemId)
                    .orElseThrow(() -> new IllegalArgumentException("物品不存在"));

            // 验证权限：只有物品发布者可以查看
            if (!item.getUser().getId().equals(currentUser.getId())) {
                throw new IllegalArgumentException("无权限查看此物品的认领申请");
            }

            List<Claim> claims = claimRepository.findByItemId(itemId);
            return ApiResponse.success("获取物品认领申请列表成功", claims);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "获取物品认领申请列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取当前登录用户
     */
    private User getCurrentUser(Authentication authentication) {
        // 从UserDetails中获取用户ID
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        Long userId = userDetails.getId();

        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
    }
}
