package com.masu.campusdonation.service.impl;

import com.masu.campusdonation.dto.LoginRequest;
import com.masu.campusdonation.dto.LoginResponse;
import com.masu.campusdonation.dto.RegisterRequest;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.UserRepository;
import com.masu.campusdonation.service.AuthService;
import com.masu.campusdonation.service.MailService;
import com.masu.campusdonation.utils.JwtTokenProvider;
import com.masu.campusdonation.utils.VerificationCodeUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

@Service
public class AuthServiceImpl implements AuthService {
    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private MailService mailService;

    // SMS 注册已下线

    private boolean isCampusEmailDomain(String email) {
        if (!StringUtils.hasText(email) || !email.contains("@")) {
            return false;
        }
        String lower = email.toLowerCase();
        return lower.endsWith(".edu") || lower.endsWith(".edu.cn") || lower.contains("@campus");
    }

    private void markApproved(User user, Long adminId) {
        user.setRegistrationStatus(User.RegistrationStatus.APPROVED);
        user.setRejectionReason(null);
        user.setIsVerified(true);
        user.setAuditedBy(adminId);
        user.setAuditedAt(LocalDateTime.now());
    }

    @Override
    public boolean sendVerificationCode(String email) {
        // 检查邮箱格式（校园/普通均可）
        if (!isCampusEmail(email)) {
            return false;
        }

        // 生成验证码
        String code = VerificationCodeUtils.generateCode();

        // 存储验证码
        VerificationCodeUtils.storeCode(email, code);

        // 使用真实的邮件服务发送验证码
        boolean sendResult = mailService.sendVerificationCode(email, code);
        if (!sendResult) {
            System.err.println("向邮箱 " + email + " 发送验证码失败");
            return false;
        }
        
        System.out.println("向邮箱 " + email + " 发送验证码：" + code + "，发送成功");

        return true;
    }

    @Override
    public boolean verifyCode(String email, String code) {
        return VerificationCodeUtils.verifyCode(email, code);
    }

    @Override
    public User register(RegisterRequest registerRequest) {
        // 1. 验证密码一致性
        if (!registerRequest.getPassword().equals(registerRequest.getConfirmPassword())) {
            throw new IllegalArgumentException("两次输入的密码不一致");
        }

        // 2. 验证验证码
        if (!verifyCode(registerRequest.getEmail(), registerRequest.getCode())) {
            throw new IllegalArgumentException("验证码错误或已过期");
        }

        // 3. 检查用户名是否已存在
        if (userRepository.existsByUsername(registerRequest.getUsername())) {
            throw new IllegalArgumentException("该用户名已被注册");
        }

        // 4. 检查邮箱是否已存在
        if (userRepository.existsByEmail(registerRequest.getEmail())) {
            throw new IllegalArgumentException("该邮箱已被注册");
        }

        // 5. 检查学号/工号是否已存在
        if (userRepository.existsByStudentId(registerRequest.getStudentId())) {
            throw new IllegalArgumentException("该学号/工号已被注册");
        }

        // 6. 创建用户对象
        String emailType = StringUtils.hasText(registerRequest.getEmailType()) ? registerRequest.getEmailType().toLowerCase() : "normal";
        boolean campusEmail = "campus".equals(emailType) || isCampusEmailDomain(registerRequest.getEmail());
        if (!campusEmail) {
            if (!StringUtils.hasText(registerRequest.getStudentIdImageUrl())) {
                throw new IllegalArgumentException("普通邮箱注册需上传学生证/工作证照片");
            }
        }

        // 6. 创建用户对象
        User user = new User();
        user.setUsername(registerRequest.getUsername());
        // 7. 加密密码
        user.setPassword(passwordEncoder.encode(registerRequest.getPassword()));
        user.setEmail(registerRequest.getEmail());
        user.setStudentId(registerRequest.getStudentId());
        user.setStudentIdImageUrl(registerRequest.getStudentIdImageUrl());
        // 8. 设置初始状态
        user.setCreditScore(60);
        user.setUserLevel(User.UserLevel.normal);

        if (campusEmail) {
            // 校园邮箱：直接审核通过
            markApproved(user, null);
        } else {
            // 普通邮箱：进入审核
            user.setIsVerified(false);
            user.setRegistrationStatus(User.RegistrationStatus.PENDING);
        }
        user.setIsNewUser(true);
        user.setNewUserUntil(LocalDateTime.now().plusDays(3)); // 新用户3天后解除限制

        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());

        // 9. 保存用户
        return userRepository.save(user);
    }

    /**
     * 验证是否为校园邮箱
     * @param email 邮箱
     * @return 验证结果
     */
    private boolean isCampusEmail(String email) {
        if (!StringUtils.hasText(email)) {
            return false;
        }
        
        // 临时修改：允许所有邮箱格式，包括QQ邮箱，用于测试
        // 注释掉校园邮箱验证逻辑
        // String[] campusDomains = {".edu", "university.edu", "college.edu"};
        // for (String domain : campusDomains) {
        //     if (email.endsWith(domain)) {
        //         return true;
        //     }
        // }
        // return false;
        
        // 允许所有有效邮箱格式
        return email.contains("@") && email.contains(".");
    }

    @Override
    public LoginResponse login(LoginRequest loginRequest) {
        //1. 查找用户
        User user = userRepository.findByEmail(loginRequest.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("邮箱或密码错误"));

        //2. 验证密码
        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPassword())) {
            throw new IllegalArgumentException("邮箱或密码错误");
        }

        //3. 检查用户状态
        if (user.getRegistrationStatus() == User.RegistrationStatus.PENDING) {
            // 校园邮箱若仍为待审核，则自动通过，避免误锁
            if (isCampusEmailDomain(user.getEmail())) {
                markApproved(user, null);
                userRepository.save(user);
            } else {
                // 兼容老账号：创建时间早于当前一天的，直接放行
                if (user.getCreatedAt() != null && user.getCreatedAt().isBefore(LocalDateTime.now().minusDays(1))) {
                    markApproved(user, null);
                    userRepository.save(user);
                } else {
                    throw new IllegalArgumentException("账号正在审核中，请耐心等待管理员处理");
                }
             }
         }
        if (user.getRegistrationStatus() == User.RegistrationStatus.REJECTED) {
            String reason = user.getRejectionReason();
            if (reason != null && !reason.isEmpty()) {
                throw new IllegalArgumentException("账号审核未通过，原因：" + reason);
            } else {
                throw new IllegalArgumentException("账号审核未通过，请联系管理员");
            }
        }
        // 3.1 首先检查用户是否被管理员手动冻结或因信用分过低而被冻结
        if (user.getUserLevel() == User.UserLevel.frozen) {
            // 如果有冻结截止日期，检查是否已过期
            if (user.getFrozenUntil() != null) {
                if (user.getFrozenUntil().isAfter(LocalDateTime.now())) {
                    // 冻结期未过，拒绝登录
                    String unfrozenDate = user.getFrozenUntil().toLocalDate().toString();
                    throw new IllegalArgumentException("账号已被冻结，解冻日期：" + unfrozenDate);
                } else {
                    // 冻结期已过，自动解封
                    user.setFrozenUntil(null);
                    user.setUserLevel(User.UserLevel.normal);
                    userRepository.save(user);
                }
            } else {
                // 没有冻结截止日期，表示被管理员永久冻结
                throw new IllegalArgumentException("账号已被管理员冻结，请联系管理员处理");
            }
        }

        // 3.2 检查信用分是否过低（低于40分自动冻结）
        if (user.getCreditScore() < 40 && user.getUserLevel() != User.UserLevel.frozen) {
            // 信用分过低，自动冻结账号
            user.setFrozenUntil(LocalDateTime.now().plusDays(365));
            user.setUserLevel(User.UserLevel.frozen);
            userRepository.save(user);
            String unfrozenDate = user.getFrozenUntil().toLocalDate().toString();
            throw new IllegalArgumentException("因信用分过低，账号已被冻结，解冻日期：" + unfrozenDate);
        }

        //4. 生成Token，携带角色
        String token = jwtTokenProvider.generateToken(user.getId(), user.getEmail(), user.getRole().name());

        //5. 返回登录响应
        return new LoginResponse(
                token,
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getAvatarUrl(),
                user.getCreditScore(),
                user.getUserLevel().name(),
                user.getIsNewUser(),
                user.getRole().name()
        );
    }

    @Override
    public boolean sendPasswordResetCode(String email) {
        // 1. 检查邮箱是否存在
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null) {
            throw new IllegalArgumentException("该邮箱未注册");
        }

        // 2. 检查账号状态
        if (user.getUserLevel() == User.UserLevel.frozen) {
            throw new IllegalArgumentException("账号已被冻结，无法重���密码");
        }

        // 3. 生成验证码
        String code = VerificationCodeUtils.generateCode();
        System.out.println("生成验证码: " + code + ", 邮箱: " + email);

        // 4. 存储验证码（使用password_reset前缀区分）
        try {
            VerificationCodeUtils.storeCode("password_reset_" + email, code);
            System.out.println("验证码存储成功");
        } catch (Exception e) {
            System.err.println("验证码存储失败: " + e.getMessage());
            e.printStackTrace();
            throw new IllegalArgumentException("验证码生成失败，请重试");
        }

        // 5. 发送邮件
        boolean sendResult = mailService.sendPasswordResetCode(email, code);
        if (!sendResult) {
            System.err.println("向邮箱 " + email + " 发送密码重置验证码失败");
            return false;
        }

        System.out.println("向邮箱 " + email + " 发送密码重置验证码：" + code);
        return true;
    }

    @Override
    public boolean resetPassword(String email, String code, String newPassword) {
        // 1. 验证验证码
        if (!VerificationCodeUtils.verifyCode("password_reset_" + email, code)) {
            throw new IllegalArgumentException("验证码错误或已过期");
        }

        // 2. 查找用户
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));

        // 3. 更新密码
        user.setPassword(passwordEncoder.encode(newPassword));
        user.setUpdatedAt(LocalDateTime.now());
        userRepository.save(user);

        // 4. 清除验证码（验证成功后才清除）
        VerificationCodeUtils.clearCode("password_reset_" + email);

        return true;
    }
}
