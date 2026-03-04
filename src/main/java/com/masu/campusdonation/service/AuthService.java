package com.masu.campusdonation.service;

import com.masu.campusdonation.dto.LoginRequest;
import com.masu.campusdonation.dto.LoginResponse;
import com.masu.campusdonation.dto.RegisterRequest;
import com.masu.campusdonation.entity.User;

public interface AuthService {

    /**
     * 发送邮箱验证码
     * @param email 邮箱地址
     * @return 发送结果
     */
    boolean sendVerificationCode(String email);

    /**
     * 验证邮箱验证码
     * @param email 邮箱地址
     * @param code 验证码
     * @return 验证结果
     */
    boolean verifyCode(String email, String code);

    /**
     * 用户注册
     * @param registerRequest 注册请求
     * @return 注册成功的用户
     */
    User register(RegisterRequest registerRequest);

    /**
     * 用户登录
     * @param loginRequest 登录请求
     * @return 登录响应（包含Token）
     */
    LoginResponse login(LoginRequest loginRequest);

    /**
     * 发送密码重置验证码
     * @param email 邮箱地址
     * @return 发送结果
     */
    boolean sendPasswordResetCode(String email);

    /**
     * 重置密码
     * @param email 邮箱地址
     * @param code 验证码
     * @param newPassword 新密码
     * @return 重置结果
     */
    boolean resetPassword(String email, String code, String newPassword);
}
