package com.masu.campusdonation.repository;

import com.masu.campusdonation.entity.Rating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RatingRepository extends JpaRepository<Rating, Long> {

    /**
     * 查找特定认领申请和评价者的评价
     */
    Optional<Rating> findByClaimIdAndRaterId(Long claimId, Long raterId);

    /**
     * 查找用户收到的所有评价
     */
    List<Rating> findByRatedIdOrderByCreatedAtDesc(Long ratedId);

    /**
     * 查找用户发出的所有评价
     */
    List<Rating> findByRaterIdOrderByCreatedAtDesc(Long raterId);

    /**
     * 统计用户收到的评价数量
     */
    long countByRatedId(Long ratedId);

    /**
     * 计算用户的平均评分
     */
    @Query("SELECT AVG(r.rating) FROM Rating r WHERE r.rated.id = :userId")
    Double calculateAverageRating(@Param("userId") Long userId);

    /**
     * 统计用户的好评数（4-5分）
     */
    @Query("SELECT COUNT(r) FROM Rating r WHERE r.rated.id = :userId AND r.rating >= 4")
    long countGoodRatings(@Param("userId") Long userId);

    /**
     * 统计用户的差评数（1-2分）
     */
    @Query("SELECT COUNT(r) FROM Rating r WHERE r.rated.id = :userId AND r.rating <= 2")
    long countBadRatings(@Param("userId") Long userId);

    /**
     * 查找特定认领申请的所有评价
     */
    List<Rating> findByClaimId(Long claimId);

    /**
     * 检查特定认领申请是否已有双方评价
     */
    @Query("SELECT COUNT(r) FROM Rating r WHERE r.claim.id = :claimId")
    long countByClaimId(@Param("claimId") Long claimId);

    /**
     * 根据被评价者ID和评价类型查询评价
     */
    List<Rating> findByRatedIdAndTypeOrderByCreatedAtDesc(Long ratedId, Rating.RatingType type);
}

