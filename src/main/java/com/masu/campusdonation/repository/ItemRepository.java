package com.masu.campusdonation.repository;

import com.masu.campusdonation.entity.Item;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ItemRepository extends JpaRepository<Item, Long>, JpaSpecificationExecutor<Item> {

    List<Item> findByUserId(Long userId);

    List<Item> findByStatus(Item.Status status);

    List<Item> findByCategory(Item.Category category);

    List<Item> findByUserIdAndStatus(Long userId, Item.Status status);

    List<Item> findTop10ByOrderByCreatedAtDesc();

    Page<Item> findAllByOrderByCreatedAtDesc(Pageable pageable);

    long countByStatus(Item.Status status);

    /**
     * 统计用户发布的物品数量
     */
    long countByUserId(Long userId);

    /**
     * 按关键词搜索（标题或描述）
     */
    @Query("SELECT i FROM Item i WHERE (i.title LIKE %:keyword% OR i.description LIKE %:keyword%) AND i.status = :status")
    Page<Item> searchByKeyword(@Param("keyword") String keyword, @Param("status") Item.Status status, Pageable pageable);

    /**
     * 增加浏览量
     */
    @Modifying
    @Query("UPDATE Item i SET i.viewCount = i.viewCount + 1 WHERE i.id = :id")
    void incrementViewCount(@Param("id") Long id);

    /**
     * 增加点赞数
     */
    @Modifying
    @Query("UPDATE Item i SET i.likeCount = i.likeCount + 1 WHERE i.id = :id")
    void incrementLikeCount(@Param("id") Long id);

    /**
     * 减少点赞数
     */
    @Modifying
    @Query("UPDATE Item i SET i.likeCount = i.likeCount - 1 WHERE i.id = :id AND i.likeCount > 0")
    void decrementLikeCount(@Param("id") Long id);

    /**
     * 增加分享数
     */
    @Modifying
    @Query("UPDATE Item i SET i.shareCount = i.shareCount + 1 WHERE i.id = :id")
    void incrementShareCount(@Param("id") Long id);

    /**
     * 统计用户在指定时间之后发布的物品数量
     */
    @Query("SELECT COUNT(i) FROM Item i WHERE i.user.id = ?1 AND i.createdAt >= ?2")
    long countByUserIdAndCreatedAtAfter(Long userId, LocalDateTime createdAt);

    long countByCreatedAtAfter(LocalDateTime createdAt);

    /**
     * 获取热门推荐物品
     * 综合计算热门度：浏览量、点赞量、认领申请数、新鲜度
     */
    @Query("SELECT i FROM Item i LEFT JOIN Claim c ON c.item.id = i.id " +
           "WHERE i.status = :status " +
           "GROUP BY i.id " +
           "ORDER BY " +
           "(i.viewCount * 0.3 + i.likeCount * 0.4 + COUNT(c.id) * 0.2 + " +
           "CASE WHEN i.createdAt >= :recentDate THEN 10 ELSE 0 END) DESC")
    Page<Item> findHotItems(@Param("status") Item.Status status,
                            @Param("recentDate") LocalDateTime recentDate,
                            Pageable pageable);

    /**
     * 按分类获取热门推荐物品
     */
    @Query("SELECT i FROM Item i LEFT JOIN Claim c ON c.item.id = i.id " +
           "WHERE i.status = :status AND i.category = :category " +
           "GROUP BY i.id " +
           "ORDER BY " +
           "(i.viewCount * 0.3 + i.likeCount * 0.4 + COUNT(c.id) * 0.2 + " +
           "CASE WHEN i.createdAt >= :recentDate THEN 10 ELSE 0 END) DESC")
    Page<Item> findHotItemsByCategory(@Param("status") Item.Status status,
                                      @Param("category") Item.Category category,
                                      @Param("recentDate") LocalDateTime recentDate,
                                      Pageable pageable);

    /**
     * 按分类统计物品数量（用于饼图）
     */
    @Query("SELECT i.category, COUNT(i) FROM Item i GROUP BY i.category")
    List<Object[]> countByCategory();

    /**
     * 按状态统计物品数量
     */
    @Query("SELECT i.status, COUNT(i) FROM Item i GROUP BY i.status")
    List<Object[]> countByStatus();
}
