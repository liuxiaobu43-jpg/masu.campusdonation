package com.masu.campusdonation.service;

import com.masu.campusdonation.dto.RatingRequest;
import com.masu.campusdonation.dto.RatingResponse;
import com.masu.campusdonation.entity.Rating;
import com.masu.campusdonation.entity.User;

import java.util.List;

public interface RatingService {

    /**
     * 认领者评价捐赠者
     * @param claimId 认领申请ID
     * @param request 评价请求
     * @param receiver 认领者
     * @return 评价响应
     */
    RatingResponse rateByReceiver(Long claimId, RatingRequest request, User receiver);

    /**
     * 捐赠者评价认领者
     * @param claimId 认领申请ID
     * @param request 评价请求
     * @param donor 捐赠者
     * @return 评价响应
     */
    RatingResponse rateByDonor(Long claimId, RatingRequest request, User donor);

    /**
     * 获取用户收到的评价列表
     * @param userId 用户ID
     * @return 评价列表
     */
    List<RatingResponse> getUserReceivedRatings(Long userId);

    /**
     * 获取用户发出的评价列表
     * @param userId 用户ID
     * @return 评价列表
     */
    List<RatingResponse> getUserGivenRatings(Long userId);

    /**
     * 获取特定认领申请的评价
     * @param claimId 认领申请ID
     * @return 评价列表
     */
    List<RatingResponse> getClaimRatings(Long claimId);

    /**
     * 更新用户的评分统计信息
     * @param userId 用户ID
     */
    void updateUserRatingStats(Long userId);

    /**
     * 获取用户作为捐赠者的评价列表
     * @param userId 用户ID
     * @return 评价列表
     */
    List<RatingResponse> getUserAsDonorRatings(Long userId);

    /**
     * 获取用户作为领取者的评价列表
     * @param userId 用户ID
     * @return 评价列表
     */
    List<RatingResponse> getUserAsReceiverRatings(Long userId);
}

