package com.masu.campusdonation.service.impl;

import com.masu.campusdonation.dto.RatingRequest;
import com.masu.campusdonation.dto.RatingResponse;
import com.masu.campusdonation.entity.Claim;
import com.masu.campusdonation.entity.Item;
import com.masu.campusdonation.entity.Rating;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.ClaimRepository;
import com.masu.campusdonation.repository.CreditHistoryRepository;
import com.masu.campusdonation.repository.RatingRepository;
import com.masu.campusdonation.repository.UserRepository;
import com.masu.campusdonation.service.RatingService;
import com.masu.campusdonation.utils.EnumUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class RatingServiceImpl implements RatingService {

    @Autowired
    private RatingRepository ratingRepository;

    @Autowired
    private ClaimRepository claimRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CreditHistoryRepository creditHistoryRepository;

    @Override
    public RatingResponse rateByReceiver(Long claimId, RatingRequest request, User receiver) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new IllegalArgumentException("认领申请不存在"));

        if (!claim.getApplicant().getId().equals(receiver.getId())) {
            throw new IllegalArgumentException("只有认领者才能评价捐赠者");
        }

        // 新流程：允许在 PENDING_RATING 或 COMPLETED 状态下评价
        if (claim.getStatus() != Claim.Status.COMPLETED && claim.getStatus() != Claim.Status.PENDING_RATING) {
            throw new IllegalArgumentException("当前状态无法评价，请先确认领取");
        }

        Optional<Rating> existingRating = ratingRepository.findByClaimIdAndRaterId(claimId, receiver.getId());
        if (existingRating.isPresent()) {
            throw new IllegalArgumentException("您已经评价过该捐赠者");
        }

        Rating rating = new Rating();
        rating.setClaim(claim);
        rating.setItem(claim.getItem());
        rating.setRater(receiver);
        rating.setRated(claim.getItem().getUser());
        rating.setRating(request.getRating());
        rating.setComment(request.getComment());
        rating.setType(Rating.RatingType.RECEIVER_TO_DONOR);

        Rating savedRating = ratingRepository.save(rating);

        // 评价后尝试将认领标记为已完成
        tryCompleteClaim(claim);

        updateUserRatingStats(claim.getItem().getUser().getId());

        if (request.getRating() >= 4) {
            addGoodRatingCredit(claim.getItem().getUser(), claim.getItem().getTitle());
        }

        return convertToResponse(savedRating);
    }

    @Override
    public RatingResponse rateByDonor(Long claimId, RatingRequest request, User donor) {
        Claim claim = claimRepository.findById(claimId)
                .orElseThrow(() -> new IllegalArgumentException("认领申请不存在"));

        if (!claim.getItem().getUser().getId().equals(donor.getId())) {
            throw new IllegalArgumentException("只有捐赠者才能评价认领者");
        }

        // 新流程：允许在 PENDING_RATING 或 COMPLETED 状态下评价
        if (claim.getStatus() != Claim.Status.COMPLETED && claim.getStatus() != Claim.Status.PENDING_RATING) {
            throw new IllegalArgumentException("当前状态无法评价，请先确认领取");
        }

        // 检查是否已经评价过
        Optional<Rating> existingRating = ratingRepository.findByClaimIdAndRaterId(claimId, donor.getId());
        if (existingRating.isPresent()) {
            throw new IllegalArgumentException("您已经评价过该认领者");
        }

        // 创建评价
        Rating rating = new Rating();
        rating.setClaim(claim);
        rating.setItem(claim.getItem());
        rating.setRater(donor); // 捐赠者是评价者
        rating.setRated(claim.getApplicant()); // 认领者是被评价者
        rating.setRating(request.getRating());
        rating.setComment(request.getComment());
        rating.setType(Rating.RatingType.DONOR_TO_RECEIVER);

        Rating savedRating = ratingRepository.save(rating);

        // 评价后尝试将认领标记为已完成
        tryCompleteClaim(claim);

        // 更新被评价者（认领者）的评分统计
        updateUserRatingStats(claim.getApplicant().getId());

        // 好评加分逻辑：4-5分为好评，给被评价者+3分
        if (request.getRating() >= 4) {
            addGoodRatingCredit(claim.getApplicant(), claim.getItem().getTitle());
        }

        return convertToResponse(savedRating);
    }

    @Override
    public List<RatingResponse> getUserReceivedRatings(Long userId) {
        List<Rating> ratings = ratingRepository.findByRatedIdOrderByCreatedAtDesc(userId);
        return ratings.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<RatingResponse> getUserGivenRatings(Long userId) {
        List<Rating> ratings = ratingRepository.findByRaterIdOrderByCreatedAtDesc(userId);
        return ratings.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<RatingResponse> getClaimRatings(Long claimId) {
        List<Rating> ratings = ratingRepository.findByClaimId(claimId);
        return ratings.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public void updateUserRatingStats(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));

        // 统计总评价数
        long totalRatings = ratingRepository.countByRatedId(userId);
        user.setTotalRatings((int) totalRatings);

        // 计算平均评分
        if (totalRatings > 0) {
            Double avgRating = ratingRepository.calculateAverageRating(userId);
            user.setAverageRating(avgRating != null ? avgRating : 0.0);
        } else {
            user.setAverageRating(0.0);
        }

        // 统计好评数和差评数
        long goodRatings = ratingRepository.countGoodRatings(userId);
        long badRatings = ratingRepository.countBadRatings(userId);
        user.setGoodRatingCount((int) goodRatings);
        user.setBadRatingCount((int) badRatings);

        userRepository.save(user);
    }

    @Override
    public List<RatingResponse> getUserAsDonorRatings(Long userId) {
        // 获取用户作为捐赠者的评价（即被评价者是该用户，评价类型是 RECEIVER_TO_DONOR）
        List<Rating> ratings = ratingRepository.findByRatedIdAndTypeOrderByCreatedAtDesc(userId, Rating.RatingType.RECEIVER_TO_DONOR);
        return ratings.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public List<RatingResponse> getUserAsReceiverRatings(Long userId) {
        // 获取用户作为领取者的评价（即被评价者是该用户，评价类型是 DONOR_TO_RECEIVER）
        List<Rating> ratings = ratingRepository.findByRatedIdAndTypeOrderByCreatedAtDesc(userId, Rating.RatingType.DONOR_TO_RECEIVER);
        return ratings.stream()
                .map(this::convertToResponse)
                .collect(Collectors.toList());
    }

    /**
     * 评价提交后：若双方都已评价，则将认领标记为 COMPLETED
     */
    private void tryCompleteClaim(Claim claim) {
        // 已完成则无需重复处理
        if (claim.getStatus() == Claim.Status.COMPLETED) {
            return;
        }
        if (claim.getStatus() == Claim.Status.PENDING_RATING) {
            // 检查双方是否都已评价
            List<Rating> ratings = ratingRepository.findByClaimId(claim.getId());

            boolean donorRated = ratings.stream()
                .anyMatch(r -> r.getType() == Rating.RatingType.DONOR_TO_RECEIVER);

            boolean receiverRated = ratings.stream()
                .anyMatch(r -> r.getType() == Rating.RatingType.RECEIVER_TO_DONOR);

            // 只有双方都评价后，才标记为已完成
            if (donorRated && receiverRated) {
                claim.setStatus(Claim.Status.COMPLETED);
                claim.setCompletedAt(LocalDateTime.now());
                claim.setUpdatedAt(LocalDateTime.now());
                claimRepository.save(claim);
            }
        }
    }

    /**
     * 好评加分：+3分
     */
    private void addGoodRatingCredit(User user, String itemTitle) {
        int creditChange = 3;
        int oldScore = user.getCreditScore();
        int newScore = oldScore + creditChange;

        user.setCreditScore(newScore);
        user.setGoodRatingCount(user.getGoodRatingCount() + 1);
        userRepository.save(user);

        // 记录信用分历史
        com.masu.campusdonation.entity.CreditHistory history = new com.masu.campusdonation.entity.CreditHistory();
        history.setUser(user);
        history.setChangeAmount(creditChange);
        history.setBalanceAfter(newScore);
        history.setDescription("获得好评（物品：" + itemTitle + "）");
        history.setChangeType(com.masu.campusdonation.entity.CreditHistory.ChangeType.GOOD_RATING);
        creditHistoryRepository.save(history);
    }

    /**
     * 转换为响应DTO
     */
    private RatingResponse convertToResponse(Rating rating) {
        RatingResponse response = new RatingResponse();
        response.setId(rating.getId());
        response.setClaimId(rating.getClaim().getId());
        response.setItemId(rating.getItem().getId());
        response.setRating(rating.getRating());
        response.setComment(rating.getComment());
        response.setType(EnumUtil.toSnakeCase(rating.getType()));
        response.setCreatedAt(rating.getCreatedAt());

          // 设置物品信息
        if (rating.getItem() != null) {
            response.setItemTitle(rating.getItem().getTitle());
            java.util.List<String> images = rating.getItem().getImages();
            if (images != null && !images.isEmpty()) {
                response.setItemImage(images.get(0));
            }
        }

        // 设置评价者信息
        RatingResponse.UserBasicInfo raterInfo = new RatingResponse.UserBasicInfo();
        raterInfo.setId(rating.getRater().getId());
        raterInfo.setUsername(rating.getRater().getUsername());
        raterInfo.setAvatarUrl(rating.getRater().getAvatarUrl());
        raterInfo.setCreditScore(rating.getRater().getCreditScore());
        raterInfo.setAverageRating(rating.getRater().getAverageRating());
        response.setRater(raterInfo);

        // 设置被评价者信息
        RatingResponse.UserBasicInfo ratedInfo = new RatingResponse.UserBasicInfo();
        ratedInfo.setId(rating.getRated().getId());
        ratedInfo.setUsername(rating.getRated().getUsername());
        ratedInfo.setAvatarUrl(rating.getRated().getAvatarUrl());
        ratedInfo.setCreditScore(rating.getRated().getCreditScore());
        ratedInfo.setAverageRating(rating.getRated().getAverageRating());
        response.setRated(ratedInfo);

        return response;
    }
}

