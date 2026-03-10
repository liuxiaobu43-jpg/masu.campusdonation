package com.masu.campusdonation.service.impl;

import com.masu.campusdonation.dto.ItemResponse;
import com.masu.campusdonation.dto.AuditResult;
import com.masu.campusdonation.entity.AuditRecord;
import com.masu.campusdonation.entity.Item;
import com.masu.campusdonation.entity.ItemFavorite;
import com.masu.campusdonation.entity.ItemLike;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.AuditRecordRepository;
import com.masu.campusdonation.repository.ItemFavoriteRepository;
import com.masu.campusdonation.repository.ItemLikeRepository;
import com.masu.campusdonation.repository.ItemRepository;
import com.masu.campusdonation.repository.UserRepository;
import com.masu.campusdonation.service.AIAuditService;
import com.masu.campusdonation.service.ItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import javax.persistence.EntityManager;
import javax.persistence.criteria.Predicate;
import javax.transaction.Transactional;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ItemServiceImpl implements ItemService {

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ItemLikeRepository itemLikeRepository;

    @Autowired
    private ItemFavoriteRepository itemFavoriteRepository;

    @Autowired
    private AIAuditService aiAuditService;

    @Autowired
    private AuditRecordRepository auditRecordRepository;

    @Autowired
    private EntityManager entityManager;

    @Override
    public Item createItem(Item item, User user) {
        // 验证用户
        if (user == null || user.getId() == null) {
            throw new IllegalArgumentException("发布者不能为空");
        }
        
        User existingUser = userRepository.findById(user.getId())
                .orElseThrow(() -> new IllegalArgumentException("发布者不存在"));
        
        // 验证用户是否为新用户
        if (existingUser.getIsNewUser() != null && existingUser.getIsNewUser()) {
            throw new IllegalArgumentException("新用户暂时不能发布物品，请完成新手引导");
        }

        // 验证用户等级
        if (existingUser.getUserLevel() == User.UserLevel.frozen) {
            throw new IllegalArgumentException("账号已冻结，无法发布物品");
        }

        // 检查每日发布限制
        checkDailyPublishLimit(existingUser);

        // AI内容审核
        AuditResult auditResult = aiAuditService.auditItem(item);
        if (!auditResult.isPass()) {
            throw new IllegalArgumentException("物品发布失败，内容违规: " + auditResult.getReason());
        }

        // AI图片审核
        if (item.getImages() != null && !item.getImages().isEmpty()) {
            for (String imageUrl : item.getImages()) {
                AuditResult imageAudit = aiAuditService.auditImage(imageUrl);
                if (!imageAudit.isPass()) {
                    throw new IllegalArgumentException("物品发布失败，图片违规: " + imageAudit.getReason());
                }
            }
        }

        // 设置物品信息
        item.setUser(existingUser);
        item.setStatus(Item.Status.AVAILABLE);
        item.setViewCount(0);
        item.setLikeCount(0);

        // 保存物品
        Item savedItem = itemRepository.save(item);

        // 保存审核记录
        saveAuditRecord(savedItem, auditResult, null, null);

        return savedItem;
    }

    @Override
    public Optional<Item> findById(Long id) {
        return itemRepository.findById(id);
    }

    @Override
    public Optional<Item> findByIdAndIncrementView(Long id) {
        Optional<Item> itemOptional = itemRepository.findById(id);
        if (itemOptional.isPresent()) {
            itemRepository.incrementViewCount(id);
            // 重新查询以获取更新后的数据
            return itemRepository.findById(id);
        }
        return itemOptional;
    }

    @Override
    public List<Item> findByUserId(Long userId) {
        return itemRepository.findByUserId(userId);
    }

    @Override
    public Item updateItem(Long itemId, Item item, User user) {
        // 验证物品是否存在
        Item existingItem = itemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("物品不存在"));
        
        // 验证权限：只有发布者可以编辑
        if (!existingItem.getUser().getId().equals(user.getId())) {
            throw new IllegalArgumentException("无权限编辑此物品");
        }

        // 只有可认领状态才能编辑
        if (existingItem.getStatus() != Item.Status.AVAILABLE) {
            throw new IllegalArgumentException("只有可认领状态的物品才能编辑");
        }

        // 构建临时对象用于审核
        Item tempItem = new Item();
        tempItem.setTitle(item.getTitle() != null ? item.getTitle() : existingItem.getTitle());
        tempItem.setDescription(item.getDescription() != null ? item.getDescription() : existingItem.getDescription());
        tempItem.setCategory(item.getCategory() != null ? item.getCategory() : existingItem.getCategory());

        // AI内容审核
        AuditResult auditResult = aiAuditService.auditItem(tempItem);
        if (!auditResult.isPass()) {
            throw new IllegalArgumentException("物品更新失败，内容违规: " + auditResult.getReason());
        }

        // AI图片审核
        if (item.getImages() != null && !item.getImages().isEmpty()) {
            for (String imageUrl : item.getImages()) {
                AuditResult imageAudit = aiAuditService.auditImage(imageUrl);
                if (!imageAudit.isPass()) {
                    throw new IllegalArgumentException("物品更新失败，图片违规: " + imageAudit.getReason());
                }
            }
        }

        // 更新物品信息
        if (item.getTitle() != null) {
            existingItem.setTitle(item.getTitle());
        }
        if (item.getCategory() != null) {
            existingItem.setCategory(item.getCategory());
        }
        if (item.getConditionLevel() != null) {
            existingItem.setConditionLevel(item.getConditionLevel());
        }
        if (item.getDescription() != null) {
            existingItem.setDescription(item.getDescription());
        }
        if (item.getImages() != null) {
            existingItem.setImages(item.getImages());
        }
        if (item.getPickupMethod() != null) {
            existingItem.setPickupMethod(item.getPickupMethod());
        }
        if (item.getPickupLocation() != null) {
            existingItem.setPickupLocation(item.getPickupLocation());
        }
        if (item.getMinCreditScore() != null) {
            existingItem.setMinCreditScore(item.getMinCreditScore());
        }

        return itemRepository.save(existingItem);
    }

    @Override
    public void removeItem(Long id, String reason, User user) {
        // 验证物品是否存在
        Item existingItem = itemRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("物品不存在"));
        
        // 验证权限
        if (!existingItem.getUser().getId().equals(user.getId())) {
            throw new IllegalArgumentException("无权限下架此物品");
        }

        // 只有可领取状态才能下架，已被认领的物品不能下架
        if (existingItem.getStatus() == Item.Status.RESERVED) {
            throw new IllegalArgumentException("物品已被认领，无法下架");
        }
        if (existingItem.getStatus() == Item.Status.DONATED) {
            throw new IllegalArgumentException("物品已完成捐赠，无法下架");
        }
        if (existingItem.getStatus() == Item.Status.REMOVED) {
            throw new IllegalArgumentException("物品已经是下架状态");
        }

        // 更新状态为已下架
        existingItem.setStatus(Item.Status.REMOVED);
        existingItem.setRemoveReason(reason);
        existingItem.setRemovedAt(LocalDateTime.now());

        itemRepository.save(existingItem);
    }

    @Override
    public Item relistItem(Long id, User user) {
        // 验证物品是否存在
        Item existingItem = itemRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("物品不存在"));

        // 验证权限
        if (!existingItem.getUser().getId().equals(user.getId())) {
            throw new IllegalArgumentException("无权限重新上架此物品");
        }

        // 只有已下架的物品才能重新上架
        if (existingItem.getStatus() != Item.Status.REMOVED) {
            throw new IllegalArgumentException("只有已下架的物品才能重新上架");
        }

        // 更新状态为可认领
        existingItem.setStatus(Item.Status.AVAILABLE);
        existingItem.setRemoveReason(null);
        existingItem.setRemovedAt(null);

        return itemRepository.save(existingItem);
    }

    @Override
    public List<Item> findByStatus(Item.Status status) {
        return itemRepository.findByStatus(status);
    }

    @Override
    public List<Item> findByCategory(Item.Category category) {
        return itemRepository.findByCategory(category);
    }

    @Override
    public List<Item> findLatestItems(int limit) {
        try {
            return itemRepository.findTop10ByOrderByCreatedAtDesc();
        } catch (Exception e) {
            System.err.println("获取最新物品失败: " + e.getMessage());
            e.printStackTrace();
            return java.util.Collections.emptyList();
        }
    }

    @Override
    public Page<Item> findItemsWithFilters(Item.Category category, Item.ConditionLevel conditionLevel,
                                          Item.Status status, Integer minCreditScore,
                                          String keyword, Pageable pageable) {
        Specification<Item> spec = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // 分类筛选
            if (category != null) {
                predicates.add(criteriaBuilder.equal(root.get("category"), category));
            }

            // 新旧程度筛选
            if (conditionLevel != null) {
                predicates.add(criteriaBuilder.equal(root.get("conditionLevel"), conditionLevel));
            }

            // 状态筛选（默认只显示可认领的）
            if (status != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            } else {
                predicates.add(criteriaBuilder.equal(root.get("status"), Item.Status.AVAILABLE));
            }

            // 信用分筛选
            if (minCreditScore != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("minCreditScore"), minCreditScore));
            }

            // 关键词搜索
            if (keyword != null && !keyword.trim().isEmpty()) {
                String likePattern = "%" + keyword.trim() + "%";
                Predicate titlePredicate = criteriaBuilder.like(root.get("title"), likePattern);
                Predicate descPredicate = criteriaBuilder.like(root.get("description"), likePattern);
                predicates.add(criteriaBuilder.or(titlePredicate, descPredicate));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };

        return itemRepository.findAll(spec, pageable);
    }

    @Override
    public boolean toggleLike(Long itemId, Long userId) {
        // 验证物品是否存在
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("物品不存在"));

        // 验证用户是否存在
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));

        // 检查是否已点赞
        Optional<ItemLike> existingLike = itemLikeRepository.findByItemIdAndUserId(itemId, userId);

        if (existingLike.isPresent()) {
            // 已点赞，取消点赞
            itemLikeRepository.delete(existingLike.get());
            itemRepository.decrementLikeCount(itemId);
            return false;
        } else {
            // 未点赞，添加点赞
            ItemLike itemLike = new ItemLike();
            itemLike.setItem(item);
            itemLike.setUser(user);
            itemLikeRepository.save(itemLike);
            itemRepository.incrementLikeCount(itemId);
            return true;
        }
    }

    @Override
    public boolean isLikedByUser(Long itemId, Long userId) {
        return itemLikeRepository.existsByItemIdAndUserId(itemId, userId);
    }

    /**
     * 检查用户每日发布限制
     */
    private void checkDailyPublishLimit(User user) {
        LocalDateTime startOfDay = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0).withNano(0);

        // 查询今天已发布的物品数量
        Specification<Item> spec = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(criteriaBuilder.equal(root.get("user").get("id"), user.getId()));
            predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("createdAt"), startOfDay));
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };

        long todayCount = itemRepository.count(spec);

        // 根据用户等级判断限制
        int dailyLimit = getDailyPublishLimit(user.getUserLevel());

        if (todayCount >= dailyLimit) {
            throw new IllegalArgumentException("今日发布物品数量已达上限（" + dailyLimit + "件）");
        }
    }

    /**
     * 获取用户每日发布限制
     */
    private int getDailyPublishLimit(User.UserLevel userLevel) {
        if (userLevel == null) {
            return 3;
        }
        switch (userLevel) {
            case observer:
                return 1;
            case normal:
                return 3;
            case good:
                return 5;
            case excellent:
                return Integer.MAX_VALUE;
            default:
                return 0;
        }
    }

    @Override
    public List<ItemResponse> getUserItems(Long userId) {
        List<Item> itemList = itemRepository.findByUserId(userId);
        List<ItemResponse> responses = new ArrayList<>();
        for (Item item : itemList) {
            responses.add(convertToItemResponse(item));
        }
        return responses;
    }

    /**
     * 将Item实体转换为ItemResponse
     */
    private ItemResponse convertToItemResponse(Item item) {
        ItemResponse response = new ItemResponse();
        response.setId(item.getId());
        response.setTitle(item.getTitle());
        response.setCategory(item.getCategory().name());
        response.setConditionLevel(item.getConditionLevel().name());
        response.setDescription(item.getDescription());
        response.setImages(item.getImages());
        response.setPickupMethod(item.getPickupMethod().name());
        response.setPickupLocation(item.getPickupLocation());
        response.setMinCreditScore(item.getMinCreditScore());
        response.setStatus(item.getStatus().name());
        response.setViewCount(item.getViewCount());
        response.setLikeCount(item.getLikeCount());
        response.setCreatedAt(item.getCreatedAt());
        response.setUpdatedAt(item.getUpdatedAt());

        User itemUser = item.getUser();
        if (itemUser != null) {
            ItemResponse.UserBasicInfo userInfo = new ItemResponse.UserBasicInfo();
            userInfo.setId(itemUser.getId());
            userInfo.setUsername(itemUser.getUsername());
            userInfo.setAvatarUrl(itemUser.getAvatarUrl());
            userInfo.setCreditScore(itemUser.getCreditScore());
            userInfo.setUserLevel(itemUser.getUserLevel().name());
            response.setUser(userInfo);
        }

        return response;
    }

    @Override
    public Page<Item> findHotItems(Pageable pageable) {
        // 计算7天前的时间（最近一周的物品认为是"新鲜"的）
        LocalDateTime recentDate = LocalDateTime.now().minusDays(7);
        return itemRepository.findHotItems(Item.Status.AVAILABLE, recentDate, pageable);
    }

    @Override
    public Page<Item> findHotItemsByCategory(Item.Category category, Pageable pageable) {
        // 计算7天前的时间
        LocalDateTime recentDate = LocalDateTime.now().minusDays(7);
        return itemRepository.findHotItemsByCategory(Item.Status.AVAILABLE, category, recentDate, pageable);
    }

    @Override
    public boolean toggleFavorite(Long itemId, Long userId) {
        // 验证物品是否存在
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("物品不存在"));

        // 验证用户是否存在
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));

        // 检查是否已收藏
        Optional<ItemFavorite> existingFavorite = itemFavoriteRepository.findByItemIdAndUserId(itemId, userId);

        if (existingFavorite.isPresent()) {
            // 已收藏，取消收藏
            itemFavoriteRepository.delete(existingFavorite.get());
            return false;
        } else {
            // 未收藏，添加收藏
            ItemFavorite itemFavorite = new ItemFavorite();
            itemFavorite.setItem(item);
            itemFavorite.setUser(user);
            itemFavoriteRepository.save(itemFavorite);
            return true;
        }
    }

    @Override
    public boolean isFavoritedByUser(Long itemId, Long userId) {
        return itemFavoriteRepository.existsByItemIdAndUserId(itemId, userId);
    }

    @Override
    public List<Item> getUserFavorites(Long userId) {
        List<com.masu.campusdonation.entity.ItemFavorite> favorites = itemFavoriteRepository.findByUserIdOrderByCreatedAtDesc(userId);
        List<Item> items = new ArrayList<>();
        for (com.masu.campusdonation.entity.ItemFavorite favorite : favorites) {
            items.add(favorite.getItem());
        }
        return items;
    }

    @Override
    public long getFavoriteCount(Long itemId) {
        return itemFavoriteRepository.countByItemId(itemId);
    }

    @Override
    public int incrementShareCount(Long itemId) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("物品不存在"));

        itemRepository.incrementShareCount(itemId);

        entityManager.flush();
        entityManager.refresh(item);

        return item.getShareCount();
    }

    @Override
    public Item updateItemStatus(Long id, Item.Status status) {
        // 验证物品是否存在
        Item existingItem = itemRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("物品不存在"));
        
        // 更新状态
        existingItem.setStatus(status);
        
        return itemRepository.save(existingItem);
    }

    /**
     * 保存审核记录
     */
    private void saveAuditRecord(Item item, AuditResult auditResult, Long auditorId, String auditorName) {
        try {
            AuditRecord record = new AuditRecord();
            record.setItemId(item.getId());
            record.setAuditType(auditResult.getAuditType() != null ? auditResult.getAuditType() : "AI");
            record.setAuditContent(item.getTitle() + " | " + item.getDescription());
            record.setPass(auditResult.isPass());
            record.setReason(auditResult.getReason());
            record.setConfidence(auditResult.getConfidence());
            record.setOptimizationSuggestion(auditResult.getOptimizationSuggestion());
            record.setAuditorId(auditorId);
            record.setAuditorName(auditorName);

            auditRecordRepository.save(record);
        } catch (Exception e) {
            // 审核记录保存失败不影响主流程
            System.err.println("保存审核记录失败: " + e.getMessage());
        }
    }

    @Override
    public int getShareCount(Long itemId) {
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("物品不存在"));
        return item.getShareCount();
    }
}
