package com.masu.campusdonation.controller;

import com.masu.campusdonation.dto.*;
import com.masu.campusdonation.security.CustomUserDetails;
import com.masu.campusdonation.service.UserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户个人中心控制器
 */
@RestController
@RequestMapping("/api/v1/users")
@Slf4j
public class UserController {

    @Autowired
    private UserService userService;

    /**
     * 获取当前用户信息
     * GET /api/v1/users/profile
     */
    @GetMapping("/profile")
    public ApiResponse<UserProfileResponse> getProfile(Authentication authentication) {
        try {
            // 从UserDetails中获取用户ID
            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            Long userId = userDetails.getId();
            
            UserProfileResponse profile = userService.getUserProfile(userId);
            return ApiResponse.success("获取成功", profile);
        } catch (Exception e) {
            log.error("获取用户信息失败", e);
            return ApiResponse.error(500, "获取用户信息失败: " + e.getMessage());
        }
    }

    /**
     * 更新个人信息
     * PUT /api/v1/users/profile
     */
    @PutMapping("/profile")
    public ApiResponse<UserProfileResponse> updateProfile(
            @Validated @RequestBody UpdateProfileRequest request,
            Authentication authentication) {
        try {
            // 从UserDetails中获取用户ID
            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            Long userId = userDetails.getId();
            
            UserProfileResponse profile = userService.updateProfile(userId, request);
            return ApiResponse.success("更新成功", profile);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            log.error("更新个人信息失败", e);
            return ApiResponse.error(500, "更新失败: " + e.getMessage());
        }
    }

    /**
     * 修改密码
     * PUT /api/v1/users/password
     */
    @PutMapping("/password")
    public ApiResponse<Void> changePassword(
            @Validated @RequestBody ChangePasswordRequest request,
            Authentication authentication) {
        try {
            // 从UserDetails中获取用户ID
            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            Long userId = userDetails.getId();
            
            userService.changePassword(userId, request);
            return ApiResponse.success("密码修改成功", null);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            log.error("修改密码失败", e);
            return ApiResponse.error(500, "修改密码失败: " + e.getMessage());
        }
    }

    /**
     * 获取信用分变动历史
     * GET /api/v1/users/credit-history
     */
    @GetMapping("/credit-history")
    public ApiResponse<List<CreditHistoryResponse>> getCreditHistory(Authentication authentication) {
        try {
            // 从UserDetails中获取用户ID
            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            Long userId = userDetails.getId();
            
            List<CreditHistoryResponse> history = userService.getCreditHistory(userId);
            return ApiResponse.success("获取成功", history);
        } catch (Exception e) {
            log.error("获取信用分历史失败", e);
            return ApiResponse.error(500, "获取失败: " + e.getMessage());
        }
    }

    /**
     * 获取我的捐赠记录
     * GET /api/v1/users/donations
     */
    @GetMapping("/donations")
    public ApiResponse<List<ItemResponse>> getMyDonations(Authentication authentication) {
        try {
            // 从UserDetails中获取用户ID
            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            Long userId = userDetails.getId();
            
            List<ItemResponse> donations = userService.getUserDonations(userId);
            return ApiResponse.success("获取成功", donations);
        } catch (Exception e) {
            log.error("获取捐赠记录失败", e);
            return ApiResponse.error(500, "获取失败: " + e.getMessage());
        }
    }

    /**
     * 获取指定用户的公开信息
     * GET /api/v1/users/{userId}
     */
    @GetMapping("/{userId}")
    public ApiResponse<UserProfileResponse> getUserById(@PathVariable Long userId) {
        try {
            UserProfileResponse profile = userService.getUserProfile(userId);
            // 隐藏敏感信息
            profile.setEmail(null);
            profile.setPhone(null);
            profile.setStudentId(null);
            return ApiResponse.success("获取成功", profile);
        } catch (Exception e) {
            log.error("获取用户信息失败", e);
            return ApiResponse.error(500, "获取失败: " + e.getMessage());
        }
    }
}

