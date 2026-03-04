package com.masu.campusdonation.service;

import com.masu.campusdonation.dto.ItemResponse;
import com.masu.campusdonation.entity.Item;
import com.masu.campusdonation.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface ItemService {

    /**
     * 发布物品
     * @param item 物品对象
     * @param user 发布者
     * @return 发布后的物品
     */
    Item createItem(Item item, User user);

    /**
     * 根据ID查找物品
     * @param id 物品ID
     * @return 物品对象
     */
    Optional<Item> findById(Long id);

    /**
     * 根据ID查找物品并增加浏览量
     * @param id 物品ID
     * @return 物品对象
     */
    Optional<Item> findByIdAndIncrementView(Long id);

    /**
     * 根据用户ID查找物品列表
     * @param userId 用户ID
     * @return 物品列表
     */
    List<Item> findByUserId(Long userId);

    /**
     * 更新物品信息
     * @param itemId 物品ID
     * @param item 物品对象
     * @param user 操作者
     * @return 更新后的物品
     */
    Item updateItem(Long itemId, Item item, User user);

    /**
     * 下架物品（软删除）
     * @param id 物品ID
     * @param reason 下架原因
     * @param user 操作者
     */
    void removeItem(Long id, String reason, User user);

    /**
     * 重新上架物品
     * @param id 物品ID
     * @param user 操作者
     * @return 上架后的物品
     */
    Item relistItem(Long id, User user);

    /**
     * 根据状态查找物品列表
     * @param status 物品状态
     * @return 物品列表
     */
    List<Item> findByStatus(Item.Status status);

    /**
     * 根据分类查找物品列表
     * @param category 物品分类
     * @return 物品列表
     */
    List<Item> findByCategory(Item.Category category);

    /**
     * 获取最新发布的物品列表
     * @param limit 数量限制
     * @return 物品列表
     */
    List<Item> findLatestItems(int limit);

    /**
     * 分页查询物品列表（带筛选）
     * @param category 分类
     * @param conditionLevel 新旧程度
     * @param status 状态
     * @param minCreditScore 最低信用分
     * @param keyword 关键词
     * @param pageable 分页参数
     * @return 物品分页列表
     */
    Page<Item> findItemsWithFilters(Item.Category category, Item.ConditionLevel conditionLevel,
                                    Item.Status status, Integer minCreditScore,
                                    String keyword, Pageable pageable);

    /**
     * 点赞或取消点赞物品
     * @param itemId 物品ID
     * @param userId 用户ID
     * @return 是否已点赞
     */
    boolean toggleLike(Long itemId, Long userId);

    /**
     * 检查用户是否点赞了物品
     * @param itemId 物品ID
     * @param userId 用户ID
     * @return 是否已点赞
     */
    boolean isLikedByUser(Long itemId, Long userId);

    /**
     * 获取用户的物品列表（用于个人中心）
     * @param userId 用户ID
     * @return 物品响应列表
     */
    List<ItemResponse> getUserItems(Long userId);

    /**
     * 获取热门推荐物品
     * @param pageable 分页参数
     * @return 热门物品分页列表
     */
    Page<Item> findHotItems(Pageable pageable);

    /**
     * 按分类获取热门推荐物品
     * @param category 分类
     * @param pageable 分页参数
     * @return 热门物品分页列表
     */
    Page<Item> findHotItemsByCategory(Item.Category category, Pageable pageable);

    /**
     * 收藏或取消收藏物品
     * @param itemId 物品ID
     * @param userId 用户ID
     * @return 是否已收藏
     */
    boolean toggleFavorite(Long itemId, Long userId);

    /**
     * 检查用户是否收藏了物品
     * @param itemId 物品ID
     * @param userId 用户ID
     * @return 是否已收藏
     */
    boolean isFavoritedByUser(Long itemId, Long userId);

    /**
     * 获取用户的收藏列表
     * @param userId 用户ID
     * @return 收藏列表
     */
    List<Item> getUserFavorites(Long userId);

    /**
     * 获取物品的收藏数量
     * @param itemId 物品ID
     * @return 收藏数量
     */
    long getFavoriteCount(Long itemId);

    /**
     * 增加物品的分享次数
     * @param itemId 物品ID
     * @return 更新后的分享次数
     */
    int incrementShareCount(Long itemId);

    /**
     * 获取物品的分享次数
     * @param itemId 物品ID
     * @return 分享次数
     */
    int getShareCount(Long itemId);

    /**
     * 更新物品状态
     * @param id 物品ID
     * @param status 新状态
     * @return 更新后的物品
     */
    Item updateItemStatus(Long id, Item.Status status);
}