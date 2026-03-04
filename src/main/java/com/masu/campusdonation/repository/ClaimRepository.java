package com.masu.campusdonation.repository;

import com.masu.campusdonation.entity.Claim;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ClaimRepository extends JpaRepository<Claim, Long> {

    List<Claim> findByApplicantId(Long applicantId);

    List<Claim> findByItemId(Long itemId);

    List<Claim> findByApplicantIdAndStatus(Long applicantId, Claim.Status status);

    List<Claim> findByItemIdAndStatus(Long itemId, Claim.Status status);

    boolean existsByItemIdAndApplicantId(Long itemId, Long applicantId);

    boolean existsByApplicantIdAndItemId(Long applicantId, Long itemId);

    /**
     * 统计用户的认领申请数量
     */
    long countByApplicantId(Long applicantId);

    /**
     * 统计物品的认领申请数量
     */
    long countByItemId(Long itemId);

    /**
     * 统计用户指定状态的申请数量
     */
    long countByApplicantIdAndStatus(Long applicantId, Claim.Status status);

    /**
     * 统计用户在指定时间之后的申请数量
     */
    @Query("SELECT COUNT(c) FROM Claim c WHERE c.applicant.id = ?1 AND c.createdAt >= ?2")
    long countByApplicantIdAndCreatedAtAfter(Long applicantId, LocalDateTime createdAt);

    /**
     * 查找超过指定时间仍未处理的待审核申请
     */
    @Query("SELECT c FROM Claim c WHERE c.status = 'PENDING' AND c.createdAt <= :cutoff")
    List<Claim> findPendingBefore(@Param("cutoff") LocalDateTime cutoff);

    /**
     * 查找已通过但超过指定时间未完成的申请（用于自动完成）
     */
    @Query("SELECT c FROM Claim c WHERE c.status = 'APPROVED' AND c.approvedAt <= :cutoff")
    List<Claim> findApprovedBefore(@Param("cutoff") LocalDateTime cutoff);

    /**
     * 检查用户是否有该物品的有效申请（PENDING、APPROVED 或 PENDING_RATING），用于防止重复申请
     */
    @Query("SELECT COUNT(c) > 0 FROM Claim c WHERE c.applicant.id = :applicantId AND c.item.id = :itemId AND c.status IN ('PENDING', 'APPROVED', 'PENDING_RATING')")
    boolean existsActiveClaimByApplicantIdAndItemId(@Param("applicantId") Long applicantId, @Param("itemId") Long itemId);

    /**
     * 获取用户对特定物品的所有申请
     */
    @Query("SELECT c FROM Claim c WHERE c.applicant.id = :applicantId AND c.item.id = :itemId")
    List<Claim> findByApplicantIdAndItemId(@Param("applicantId") Long applicantId, @Param("itemId") Long itemId);

    /**
     * 删除用户对特定物品的旧申请（REJECTED、CANCELLED 状态）
     */
    @Modifying(clearAutomatically = true)
    @Query("DELETE FROM Claim c WHERE c.applicant.id = :applicantId AND c.item.id = :itemId AND c.status IN ('REJECTED', 'CANCELLED')")
    void deleteOldClaims(@Param("applicantId") Long applicantId, @Param("itemId") Long itemId);

    /**
     * 按状态统计申请数量
     */
    long countByStatus(Claim.Status status);
    
    /**
     * 统计多个物品的指定状态申请数量
     */
    long countByItemIdInAndStatus(List<Long> itemIds, Claim.Status status);
}
