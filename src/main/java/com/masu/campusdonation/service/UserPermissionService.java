package com.masu.campusdonation.service;

import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.ClaimRepository;
import com.masu.campusdonation.repository.ItemRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

/**
 * 用户权限检查服务
 * 根据用户信用等级限制不同功能
 */
@Service
public class UserPermissionService {

    private static final Logger log = LoggerFactory.getLogger(UserPermissionService.class);

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private ClaimRepository claimRepository;

    /**
     * 检查用户是否可以发布物品
     * 根据需求：
     * - frozen用户不能发布
     * - observer用户每日最多发布1件
     * - normal用户每日最多发布3件
     * - good用户每日最多发布5件
     * - excellent用户无限制
     */
    public void checkCanPublishItem(User user) {
        // 检查用户状态
        if (user.getUserLevel() == User.UserLevel.frozen) {
            throw new RuntimeException("您的账号已被冻结，无法发布物品");
        }

        // 统计今日已发布物品数
        LocalDate today = LocalDate.now();
        long todayCount = itemRepository.countByUserIdAndCreatedAtAfter(
                user.getId(),
                today.atStartOfDay()
        );

        int maxDaily = getMaxDailyPublish(user.getUserLevel());

        if (maxDaily > 0 && todayCount >= maxDaily) {
            throw new RuntimeException(String.format(
                    "您今日已发布%d件物品，已达到当前等级（%s）的每日上限",
                    todayCount, user.getUserLevel()
            ));
        }
    }

    /**
     * 检查用户是否可以申请认领
     * 根据需求：
     * - frozen用户不能申请
     * - 新用户（注册3天内）不能申请
     * - observer用户每日最多申请1次
     * - normal用户每日最多申请2次
     * - good用户每日最多申请3次
     * - excellent用户无限制
     */
    public void checkCanApplyClaim(User user) {
        // 检查用户状态
        if (user.getUserLevel() == User.UserLevel.frozen) {
            throw new RuntimeException("您的账号已被冻结，无法申请认领");
        }

        // 检查新用户限制（注册3天内不能领取物品）
        if (user.getIsNewUser() != null && user.getIsNewUser() && user.getNewUserUntil() != null) {
            if (java.time.LocalDateTime.now().isBefore(user.getNewUserUntil())) {
                long hoursRemaining = java.time.Duration.between(
                    java.time.LocalDateTime.now(),
                    user.getNewUserUntil()
                ).toHours();
                long daysRemaining = hoursRemaining / 24;
                throw new RuntimeException(String.format(
                    "新用户需要注册满3天后才能申请领取物品，您还需要等待约%d天%d小时",
                    daysRemaining, hoursRemaining % 24
                ));
            }
        }

        // 统计今日已申请次数
        LocalDate today = LocalDate.now();
        long todayCount = claimRepository.countByApplicantIdAndCreatedAtAfter(
                user.getId(),
                today.atStartOfDay()
        );

        int maxDaily = getMaxDailyClaim(user.getUserLevel());

        if (maxDaily > 0 && todayCount >= maxDaily) {
            throw new RuntimeException(String.format(
                    "您今日已申请%d次，已达到当前等级（%s）的每日上限",
                    todayCount, user.getUserLevel()
            ));
        }
    }

    /**
     * 检查用户是否可以设置指定的最低信用分要求
     * 根据需求：
     * - observer用户不能设置信用分门槛
     * - normal用户最高可设置70分
     * - good用户最高可设置100分
     * - excellent用户无限制
     */
    public void checkCanSetCreditRequirement(User user, int minCreditScore) {
        if (user.getUserLevel() == User.UserLevel.frozen) {
            throw new RuntimeException("您的账号已被冻结");
        }

        if (user.getUserLevel() == User.UserLevel.observer && minCreditScore > 0) {
            throw new RuntimeException("观察用户不能设置信用分门槛");
        }

        if (user.getUserLevel() == User.UserLevel.normal && minCreditScore > 70) {
            throw new RuntimeException("普通用户最高只能设置70分的信用分门槛");
        }

        if (user.getUserLevel() == User.UserLevel.good && minCreditScore > 100) {
            throw new RuntimeException("良好用户最高只能设置100分的信用分门槛");
        }
    }

    /**
     * 检查用户是否有待处理申请限制
     * 根据需求：同一时间最多3个待处理申请
     */
    public void checkPendingClaimLimit(User user) {
        long pendingCount = claimRepository.countByApplicantIdAndStatus(
                user.getId(),
                com.masu.campusdonation.entity.Claim.Status.PENDING
        );

        if (pendingCount >= 3) {
            throw new RuntimeException("您当前有" + pendingCount + "个待处理的认领申请，最多同时3个");
        }
    }

    /**
     * 检查用户是否已经申请过该物品（只拦截 PENDING/APPROVED，已取消/拒绝可重新申请）
     */
    public void checkDuplicateApplication(Long userId, Long itemId) {
        boolean exists = claimRepository.existsActiveClaimByApplicantIdAndItemId(userId, itemId);
        if (exists) {
            throw new RuntimeException("您已经申请过该物品，请等待审核结果");
        }
    }

    /**
     * 获取用户等级对应的每日最大发布数
     */
    private int getMaxDailyPublish(User.UserLevel level) {
        switch (level) {
            case observer:
                return 1;
            case normal:
                return 3;
            case good:
                return 5;
            case excellent:
                return -1; // -1表示无限制
            default:
                return 0;
        }
    }

    /**
     * 获取用户等级对应的每日最大申请数
     */
    private int getMaxDailyClaim(User.UserLevel level) {
        switch (level) {
            case observer:
                return 1;
            case normal:
                return 2;
            case good:
                return 3;
            case excellent:
                return -1; // -1表示无限制
            default:
                return 0;
        }
    }

    /**
     * 获取用户权限描述（用于前端展示）
     */
    public String getUserPermissionDescription(User.UserLevel level) {
        switch (level) {
            case frozen:
                return "账号已冻结，无法使用任何功能";
            case observer:
                return "每日最多发布1件物品，申请1次认领，不能设置信用分门槛";
            case normal:
                return "每日最多发布3件物品，申请2次认领，可设置最高70分的信用分门槛";
            case good:
                return "每日最多发布5件物品，申请3次认领，可设置最高100分的信用分门槛，物品优先展示";
            case excellent:
                return "无限制发布和认领，可设置任何信用分门槛，专属标识和特权";
            default:
                return "未知等级";
        }
    }
}

