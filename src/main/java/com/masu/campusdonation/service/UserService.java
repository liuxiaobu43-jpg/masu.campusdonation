package com.masu.campusdonation.service;

import com.masu.campusdonation.dto.*;
import com.masu.campusdonation.entity.User;

import java.util.List;
import java.util.Optional;

public interface UserService {

    User registerUser(User user);

    Optional<User> findById(Long id);

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    Optional<User> findByStudentId(String studentId);

    User updateUser(User user);

    void deleteUser(Long id);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByStudentId(String studentId);

    User updateCreditScore(Long userId, Integer changeAmount, String description);

    // 新增：个人中心相关方法

    /**
     * 获取用户详细信息
     */
    UserProfileResponse getUserProfile(Long userId);

    /**
     * 更新用户个人信息
     */
    UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request);

    /**
     * 修改密码
     */
    void changePassword(Long userId, ChangePasswordRequest request);

    /**
     * 获取用户信用分变动历史
     */
    List<CreditHistoryResponse> getCreditHistory(Long userId);

    /**
     * 获取用户捐赠记录
     */
    List<ItemResponse> getUserDonations(Long userId);
}
