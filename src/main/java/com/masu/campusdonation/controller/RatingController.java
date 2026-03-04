package com.masu.campusdonation.controller;

import com.masu.campusdonation.dto.ApiResponse;
import com.masu.campusdonation.dto.RatingRequest;
import com.masu.campusdonation.dto.RatingResponse;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.UserRepository;
import com.masu.campusdonation.security.CustomUserDetails;
import com.masu.campusdonation.service.RatingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 评价控制器
 */
@RestController
@RequestMapping("/api/v1/ratings")
public class RatingController {

    @Autowired
    private RatingService ratingService;

    @Autowired
    private UserRepository userRepository;

    /**
     * 认领者评价捐赠者
     */
    @PostMapping("/claims/{claimId}/rate-donor")
    public ApiResponse<?> rateDonor(
            @PathVariable Long claimId,
            @Validated @RequestBody RatingRequest request,
            Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);
            RatingResponse response = ratingService.rateByReceiver(claimId, request, currentUser);
            return ApiResponse.success("评价成功", response);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "评价失败: " + e.getMessage());
        }
    }

    /**
     * 捐赠者评价认领者
     */
    @PostMapping("/claims/{claimId}/rate-receiver")
    public ApiResponse<?> rateReceiver(
            @PathVariable Long claimId,
            @Validated @RequestBody RatingRequest request,
            Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);
            RatingResponse response = ratingService.rateByDonor(claimId, request, currentUser);
            return ApiResponse.success("评价成功", response);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "评价失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户收到的评价
     */
    @GetMapping("/received")
    public ApiResponse<?> getReceivedRatings(Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);
            List<RatingResponse> ratings = ratingService.getUserReceivedRatings(currentUser.getId());
            return ApiResponse.success("获取评价列表成功", ratings);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "获取评价列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户发出的评价
     */
    @GetMapping("/given")
    public ApiResponse<?> getGivenRatings(Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);
            List<RatingResponse> ratings = ratingService.getUserGivenRatings(currentUser.getId());
            return ApiResponse.success("获取评价列表成功", ratings);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "获取评价列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取特定认领申请的评价
     */
    @GetMapping("/claims/{claimId}")
    public ApiResponse<?> getClaimRatings(@PathVariable Long claimId) {
        try {
            List<RatingResponse> ratings = ratingService.getClaimRatings(claimId);
            return ApiResponse.success("获取评价成功", ratings);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "获取评价失败: " + e.getMessage());
        }
    }

    /**
     * 获取指定用户作为捐赠者的评价
     */
    @GetMapping("/users/{userId}/as-donor")
    public ApiResponse<?> getUserAsDonorRatings(@PathVariable Long userId) {
        try {
            List<RatingResponse> ratings = ratingService.getUserAsDonorRatings(userId);
            return ApiResponse.success("获取评价成功", ratings);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "获取评价失败: " + e.getMessage());
        }
    }

    /**
     * 获取指定用户作为领取者的评价
     */
    @GetMapping("/users/{userId}/as-receiver")
    public ApiResponse<?> getUserAsReceiverRatings(@PathVariable Long userId) {
        try {
            List<RatingResponse> ratings = ratingService.getUserAsReceiverRatings(userId);
            return ApiResponse.success("获取评价成功", ratings);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "获取评价失败: " + e.getMessage());
        }
    }

    /**
     * 获取当前登录用户作为捐赠者的评价
     */
    @GetMapping("/users/me/as-donor")
    public ApiResponse<?> getCurrentUserAsDonorRatings(Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);
            List<RatingResponse> ratings = ratingService.getUserAsDonorRatings(currentUser.getId());
            return ApiResponse.success("获取评价成功", ratings);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "获取评价失败: " + e.getMessage());
        }
    }

    /**
     * 获取当前登录用户作为领取者的评价
     */
    @GetMapping("/users/me/as-receiver")
    public ApiResponse<?> getCurrentUserAsReceiverRatings(Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);
            List<RatingResponse> ratings = ratingService.getUserAsReceiverRatings(currentUser.getId());
            return ApiResponse.success("获取评价成功", ratings);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "获取评价失败: " + e.getMessage());
        }
    }

    /**
     * 获取当前登录用户
     */
    private User getCurrentUser(Authentication authentication) {
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        Long userId = userDetails.getId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
    }
}

