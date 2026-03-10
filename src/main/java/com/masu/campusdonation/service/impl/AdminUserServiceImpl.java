package com.masu.campusdonation.service.impl;

import com.masu.campusdonation.entity.CreditHistory;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.CreditHistoryRepository;
import com.masu.campusdonation.repository.UserRepository;
import com.masu.campusdonation.service.AdminUserService;
import com.masu.campusdonation.service.NotificationService;
import com.masu.campusdonation.service.MailService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Service
public class AdminUserServiceImpl implements AdminUserService {

    private static final Logger log = LoggerFactory.getLogger(AdminUserServiceImpl.class);

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CreditHistoryRepository creditHistoryRepository;

    @Autowired
    private NotificationService notificationService;

    @Autowired
    private MailService mailService;

    @Override
    public Page<User> searchUsers(String keyword, User.Role role, Pageable pageable) {
        if (keyword != null && !keyword.trim().isEmpty() && role != null) {
            String like = "%" + keyword.trim() + "%";
            return userRepository.findByRoleAndUsernameContainingIgnoreCaseOrRoleAndEmailContainingIgnoreCase(role, like, role, like, pageable);
        } else if (keyword != null && !keyword.trim().isEmpty()) {
            String like = "%" + keyword.trim() + "%";
            return userRepository.findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(like, like, pageable);
        } else if (role != null) {
            return userRepository.findByRole(role, pageable);
        } else {
            return userRepository.findAll(pageable);
        }
    }

    @Override
    @Transactional
    public void freezeUser(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        user.setUserLevel(User.UserLevel.frozen);
        // 管理员手动冻结不设置解冻日期，表示需要管理员手动解冻
        // 如果之前有自动冻结的日期，也清除掉，改为手动管理
        user.setFrozenUntil(null);
        userRepository.save(user);

        // 发送封禁提醒邮件
        if (user.getEmail() != null && !user.getEmail().isBlank()) {
            String subject = "账号已被冻结 - 校园捐赠系统";
            String content = String.format(
                    "您好，%s：\n\n由于违反平台规则，您的账号已被管理员冻结，暂无法登录和使用相关功能。如需申诉，请联系平台管理员。\n\n被冻结账号：%s\n冻结时间：%s\n\n如有疑问，请回复此邮件或通过平台反馈。",
                    user.getUsername() != null ? user.getUsername() : "用户",
                    user.getEmail(),
                    LocalDateTime.now().toString()
            );
            try {
                mailService.sendSimpleMail(user.getEmail(), subject, content);
            } catch (Exception e) {
                log.warn("发送冻结提醒邮件失败，userId={}, email={}", userId, user.getEmail(), e);
            }
        }
    }

    @Override
    @Transactional
    public void unfreezeUser(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        if (user.getUserLevel() == User.UserLevel.frozen) {
            // 解冻时恢复为normal等级
            user.setUserLevel(User.UserLevel.normal);
            // 清除冻结截止日期
            user.setFrozenUntil(null);
            userRepository.save(user);
        }
    }

    @Override
    @Transactional
    public void verifyUser(Long userId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        user.setIsVerified(true);
        userRepository.save(user);
    }

    @Override
    @Transactional
    public void adjustCredit(Long userId, Integer delta, String reason) {
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        int newScore = user.getCreditScore() + delta;
        user.setCreditScore(newScore);
        // 简单等级更新
        if (newScore < 30) {
            user.setUserLevel(User.UserLevel.frozen);
        } else if (newScore < 50) {
            user.setUserLevel(User.UserLevel.observer);
        } else if (newScore < 70) {
            user.setUserLevel(User.UserLevel.normal);
        } else if (newScore < 100) {
            user.setUserLevel(User.UserLevel.good);
        } else {
            user.setUserLevel(User.UserLevel.excellent);
        }
        userRepository.save(user);

        CreditHistory history = new CreditHistory();
        history.setUser(user);
        history.setChangeAmount(delta);
        history.setBalanceAfter(newScore);
        history.setDescription(reason != null ? reason : "管理员调整");
        history.setChangeType(CreditHistory.ChangeType.SYSTEM);
        creditHistoryRepository.save(history);
    }

    private boolean isCampusEmail(User user) {
        String email = user.getEmail();
        if (email == null) return false;
        String lower = email.toLowerCase();
        return lower.endsWith(".edu") || lower.endsWith(".edu.cn") || lower.contains("@campus");
    }

    private boolean shouldAutoApprove(User user) {
        return isCampusEmail(user) || (user.getCreatedAt() != null && user.getCreatedAt().isBefore(LocalDateTime.now().minusDays(1)));
    }

    @Override
    public Page<User> findPendingUsers(String keyword, Pageable pageable) {
        Page<User> page;
        if (keyword != null && !keyword.trim().isEmpty()) {
            String like = "%" + keyword.trim() + "%";
            page = userRepository.findByRegistrationStatusAndUsernameContainingIgnoreCase(User.RegistrationStatus.PENDING, like, pageable);
        } else {
            page = userRepository.findByRegistrationStatus(User.RegistrationStatus.PENDING, pageable);
        }

        // 自动审批不该停留在待审核列表的用户（校园邮箱或注册超过1天的旧账号）
        page.forEach(user -> {
            if (shouldAutoApprove(user)) {
                user.setRegistrationStatus(User.RegistrationStatus.APPROVED);
                user.setIsVerified(true);
                user.setAuditedAt(LocalDateTime.now());
                userRepository.save(user);
            }
        });

        // 重新筛选仍为PENDING的返回
        return userRepository.findByRegistrationStatus(User.RegistrationStatus.PENDING, pageable);
    }

    @Override
    @Transactional
    public void approveRegistration(Long userId, Long adminId) {
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        user.setRegistrationStatus(User.RegistrationStatus.APPROVED);
        user.setRejectionReason(null);
        user.setIsVerified(true);
        user.setAuditedBy(adminId);
        user.setAuditedAt(LocalDateTime.now());
        userRepository.save(user);
        notificationService.createRegistrationApprovedNotification(userId);

        // 邮件通知（使用项目配置的发件邮箱）
        if (user.getEmail() != null) {
            String subject = "校园捐赠系统 - 审核通过";
            String content = "校园捐赠系统提示：您的账号已经审核通过，欢迎使用！";
            mailService.sendSimpleMail(user.getEmail(), subject, content);
        }
    }

    @Override
    @Transactional
    public void rejectRegistration(Long userId, Long adminId, String reason) {
        User user = userRepository.findById(userId).orElseThrow(() -> new IllegalArgumentException("用户不存在"));
        user.setRegistrationStatus(User.RegistrationStatus.REJECTED);
        user.setRejectionReason(reason);
        user.setIsVerified(false);
        user.setAuditedBy(adminId);
        user.setAuditedAt(LocalDateTime.now());
        userRepository.save(user);
        notificationService.createRegistrationRejectedNotification(userId, reason);

        // 邮件通知
        if (user.getEmail() != null) {
            String subject = "校园捐赠系统 - 审核未通过";
            String base = "校园捐赠系统提示：抱歉，您的账号审核未通过";
            String content = (reason != null && !reason.isEmpty()) ? base + "，原因：" + reason : base + "。";
            mailService.sendSimpleMail(user.getEmail(), subject, content);
        }
    }

    @Override
    @Transactional
    public void approveRegistrationWithSms(Long userId, Long adminId) {
        // Reuse existing approval logic; extend with SMS sending if needed
        approveRegistration(userId, adminId);
    }
}
