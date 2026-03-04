package com.masu.campusdonation.controller;

import com.masu.campusdonation.dto.ApiResponse;
import com.masu.campusdonation.dto.ForgotPasswordRequest;
import com.masu.campusdonation.dto.LoginRequest;
import com.masu.campusdonation.dto.LoginResponse;
import com.masu.campusdonation.dto.RegisterRequest;
import com.masu.campusdonation.dto.ResetPasswordRequest;
import com.masu.campusdonation.dto.SendCodeRequest;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    /**
     * 发送验证码
     * @param request 发送验证码请求
     * @return 响应结果
     */
    @PostMapping("/send-code")
    public ApiResponse<?> sendCode(@Validated @RequestBody SendCodeRequest request) {
        boolean success = authService.sendVerificationCode(request.getEmail());
        if (success) {
            return ApiResponse.success("验证码发送成功", null);
        } else {
            // 提示可能的原因（邮箱不存在/拒收或格式问题）
            return ApiResponse.error("发送验证码失败，邮箱不存在/被拒收或格式有误，请确认邮箱可用后重试");
        }
    }

    /**
     * 用户注册
     * @param request 注册请求
     * @return 响应结果
     */
    @PostMapping("/register")
    public ApiResponse<?> register(@Validated @RequestBody RegisterRequest request) {
        try {
            User user = authService.register(request);
            // 构建响应数据，不包含敏感信息
            UserResponse userResponse = new UserResponse();
            userResponse.setId(user.getId());
            userResponse.setUsername(user.getUsername());
            userResponse.setEmail(user.getEmail());
            userResponse.setStudentId(user.getStudentId());
            userResponse.setCreditScore(user.getCreditScore());
            userResponse.setUserLevel(user.getUserLevel().name());
            userResponse.setIsNewUser(user.getIsNewUser());
            userResponse.setNewUserUntil(user.getNewUserUntil());
            userResponse.setRole(user.getRole().name());
            
            return ApiResponse.success("注册成功", userResponse);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(500, "注册失败，请稍后重试");
        }
    }

    /**
     * 用户登录
     * @param request 登录请求
     * @return 响应结果
     */
    @PostMapping("/login")
    public ApiResponse<?> login(@Validated @RequestBody LoginRequest request) {
        try {
            LoginResponse response = authService.login(request);
            return ApiResponse.success("登录成功", response);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(500, "登录失败，请稍后重试");
        }
    }

    /**
     * 发送重置密码验证码
     * @param request 发送验证码请求
     * @return 响应结果
     */
    @PostMapping("/send-reset-code")
    public ApiResponse<?> sendResetCode(@Validated @RequestBody SendCodeRequest request) {
        try {
            boolean success = authService.sendPasswordResetCode(request.getEmail());
            if (success) {
                return ApiResponse.success("验证码发送成功，请查收邮件", null);
            } else {
                return ApiResponse.error("验证码发送失败，请稍后重试");
            }
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(500, "验证码发送失败，请稍后重试");
        }
    }

    /**
     * 重置密码
     * @param request 重置密码请求
     * @return 响应结果
     */
    @PostMapping("/reset-password")
    public ApiResponse<?> resetPassword(@Validated @RequestBody ResetPasswordRequest request) {
        try {
            // 验证两次密码是否一致
            if (!request.getNewPassword().equals(request.getConfirmPassword())) {
                return ApiResponse.error(400, "两次输入的密码不一致");
            }

            // 调用服务层重置密码
            boolean success = authService.resetPassword(
                request.getEmail(),
                request.getCode(),
                request.getNewPassword()
            );

            if (success) {
                return ApiResponse.success("密码重置成功", null);
            } else {
                return ApiResponse.error("密码重置失败");
            }
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            return ApiResponse.error(500, "密码重置失败，请稍后重试");
        }
    }

    /**
     * 用户响应DTO，不包含敏感信息
     */
    private static class UserResponse {
        private Long id;
        private String username;
        private String email;
        private String studentId;
        private Integer creditScore;
        private String userLevel;
        private Boolean isNewUser;
        private String role;
        private java.time.LocalDateTime newUserUntil;

        // Getters and Setters
        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }

        public String getEmail() {
            return email;
        }

        public void setEmail(String email) {
            this.email = email;
        }

        public String getStudentId() {
            return studentId;
        }

        public void setStudentId(String studentId) {
            this.studentId = studentId;
        }

        public Integer getCreditScore() {
            return creditScore;
        }

        public void setCreditScore(Integer creditScore) {
            this.creditScore = creditScore;
        }

        public String getUserLevel() {
            return userLevel;
        }

        public void setUserLevel(String userLevel) {
            this.userLevel = userLevel;
        }

        public Boolean getIsNewUser() {
            return isNewUser;
        }

        public void setIsNewUser(Boolean isNewUser) {
            this.isNewUser = isNewUser;
        }

        public String getRole() {
            return role;
        }

        public void setRole(String role) {
            this.role = role;
        }

        public java.time.LocalDateTime getNewUserUntil() {
            return newUserUntil;
        }

        public void setNewUserUntil(java.time.LocalDateTime newUserUntil) {
            this.newUserUntil = newUserUntil;
        }
    }
}
