package com.masu.campusdonation.controller;

import com.masu.campusdonation.dto.*;
import com.masu.campusdonation.entity.Item;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.ItemRepository;
import com.masu.campusdonation.repository.ClaimRepository;
import com.masu.campusdonation.repository.UserRepository;
import com.masu.campusdonation.security.CustomUserDetails;
import com.masu.campusdonation.service.AIAuditService;
import com.masu.campusdonation.service.ItemService;
import com.masu.campusdonation.service.QRCodeService;
import com.masu.campusdonation.utils.EnumUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/v1/items")
public class ItemController {

    @Autowired
    private ItemService itemService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private ClaimRepository claimRepository;

    @Autowired
    private QRCodeService qrCodeService;

    @Autowired
    private AIAuditService aiAuditService;

    /**
     * 发布物品
     */
    @PostMapping
    public ApiResponse<?> createItem(@Validated @RequestBody ItemCreateRequest request, Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);

            // 构建物品对象
            Item item = new Item();
            item.setTitle(request.getTitle());
            item.setCategory(EnumUtil.parse(Item.Category.class, request.getCategory()));
            item.setConditionLevel(EnumUtil.parse(Item.ConditionLevel.class, request.getConditionLevel()));
            item.setDescription(request.getDescription());
            item.setPickupMethod(EnumUtil.parse(Item.PickupMethod.class, request.getPickupMethod()));
            item.setPickupLocation(request.getPickupLocation());
            if (request.getMinCreditScore() != null) {
                item.setMinCreditScore(request.getMinCreditScore());
            }

            // 设置图片列表
            if (request.getImages() != null && request.getImages().length > 0) {
                item.setImages(java.util.Arrays.asList(request.getImages()));
            }

            // 发布物品
            Item createdItem = itemService.createItem(item, currentUser);
            ItemResponse response = convertToResponse(createdItem);

            return ApiResponse.success("物品发布成功", response);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "物品发布失败: " + e.getMessage());
        }
    }

    /**
     * 获取物品列表
     */
    @GetMapping
    public ApiResponse<?> getItems(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String conditionLevel,
            @RequestParam(required = false) String pickupMethod,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer minCreditScore,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit,
            @RequestParam(defaultValue = "createdAt") String sortBy,
            @RequestParam(defaultValue = "desc") String order) {
        try {
            // 参数验证
            if (page < 1) page = 1;
            if (limit < 1 || limit > 100) limit = 20;

            Sort.Direction sortDirection = "asc".equalsIgnoreCase(order) ? Sort.Direction.ASC : Sort.Direction.DESC;
            Pageable pageable = PageRequest.of(page - 1, limit, Sort.by(sortDirection, sortBy));

            // 解析枚举值
            Item.Category categoryEnum = category != null ? EnumUtil.parse(Item.Category.class, category) : null;
            Item.ConditionLevel conditionLevelEnum = conditionLevel != null ? EnumUtil.parse(Item.ConditionLevel.class, conditionLevel) : null;
            Item.PickupMethod pickupMethodEnum = pickupMethod != null ? EnumUtil.parse(Item.PickupMethod.class, pickupMethod) : null;
            Item.Status statusEnum = status != null ? EnumUtil.parse(Item.Status.class, status) : null;

            Page<Item> items = itemService.findItemsWithFilters(
                categoryEnum, conditionLevelEnum, statusEnum, minCreditScore, keyword, pageable
            );

            List<ItemResponse> responses = items.getContent().stream()
                    .map(this::convertToResponse)
                    .collect(Collectors.toList());

            PageResponse<ItemResponse> response = new PageResponse<>(
                responses, items.getTotalElements(), page, limit
            );

            return ApiResponse.success("获取物品列表成功", response);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, "参数错误: " + e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "获取物品列表失败: " + e.getMessage());
        }
    }

    /**
     * 根据ID获取物品详情
     */
    @GetMapping("/{id}")
    public ApiResponse<?> getItemById(@PathVariable Long id) {
        try {
            // 获取物品并增加浏览量
            Item item = itemService.findByIdAndIncrementView(id)
                    .orElseThrow(() -> new IllegalArgumentException("物品不存在"));

            ItemResponse response = convertToResponse(item);
            return ApiResponse.success("获取物品详情成功", response);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(404, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "获取物品详情失败: " + e.getMessage());
        }
    }

    /**
     * 更新物品信息
     */
    @PutMapping("/{id}")
    public ApiResponse<?> updateItem(
            @PathVariable Long id,
            @Validated @RequestBody ItemUpdateRequest request,
            Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);

            // 构建物品对象
            Item item = new Item();
            item.setTitle(request.getTitle());
            if (request.getCategory() != null) {
                item.setCategory(EnumUtil.parse(Item.Category.class, request.getCategory()));
            }
            if (request.getConditionLevel() != null) {
                item.setConditionLevel(EnumUtil.parse(Item.ConditionLevel.class, request.getConditionLevel()));
            }
            item.setDescription(request.getDescription());
            if (request.getImages() != null) {
                item.setImages(java.util.Arrays.asList(request.getImages()));
            }
            if (request.getPickupMethod() != null) {
                item.setPickupMethod(EnumUtil.parse(Item.PickupMethod.class, request.getPickupMethod()));
            }
            item.setPickupLocation(request.getPickupLocation());
            item.setMinCreditScore(request.getMinCreditScore());

            // 更新物品
            Item updatedItem = itemService.updateItem(id, item, currentUser);
            ItemResponse response = convertToResponse(updatedItem);

            return ApiResponse.success("物品更新成功", response);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "物品更新失败: " + e.getMessage());
        }
    }

    /**
     * 下架物品
     */
    @DeleteMapping("/{id}")
    public ApiResponse<?> removeItem(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, String> body,
            Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);
            String reason = body != null ? body.get("reason") : "用户主动下架";

            itemService.removeItem(id, reason, currentUser);

            Map<String, Object> result = new HashMap<>();
            result.put("itemId", id);
            result.put("status", "removed");

            return ApiResponse.success("物品下架成功", result);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "物品下架失败: " + e.getMessage());
        }
    }

    /**
     * 重新上架物品
     * 
     * @apiNote 只有物品所有者才能将已下架的物品重新上架
     * @param id 物品ID
     * @param authentication 用户认证信息
     * @return 重新上架后的物品信息
     */
    @PostMapping("/{id}/relist")
    public ApiResponse<?> relistItem(@PathVariable Long id, Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);
            Item item = itemService.relistItem(id, currentUser);

            ItemResponse response = convertToResponse(item);
            return ApiResponse.success("物品重新上架成功", response);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "物品重新上架失败: " + e.getMessage());
        }
    }

    /**
     * 点赞/取消点赞物品
     */
    @PostMapping("/{id}/like")
    public ApiResponse<?> toggleLike(@PathVariable Long id, Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);
            boolean isLiked = itemService.toggleLike(id, currentUser.getId());

            // 获取最新的点赞数
            Optional<Item> itemOptional = itemService.findById(id);
            int likeCount = itemOptional.map(Item::getLikeCount).orElse(0);

            Map<String, Object> result = new HashMap<>();
            result.put("liked", isLiked);
            result.put("likeCount", likeCount);

            return ApiResponse.success(isLiked ? "点赞成功" : "取消点赞成功", result);     
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "操作失败: " + e.getMessage());
        }
    }

    /**
     * 收藏/取消收藏物品
     */
    @PostMapping("/{id}/favorite")
    public ApiResponse<?> toggleFavorite(@PathVariable Long id, Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);
            boolean isFavorited = itemService.toggleFavorite(id, currentUser.getId());      

            // 获取最新的收藏数
            long favoriteCount = itemService.getFavoriteCount(id);

            Map<String, Object> result = new HashMap<>();
            result.put("favorited", isFavorited);
            result.put("favoriteCount", favoriteCount);

            return ApiResponse.success(isFavorited ? "收藏成功" : "取消收藏成功", result); 
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "操作失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户的收藏列表
     */
    @GetMapping("/favorites")
    public ApiResponse<?> getUserFavorites(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit,
            Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);

            // 参数验证
            if (page < 1) page = 1;
            if (limit < 1 || limit > 100) limit = 20;

            // 获取收藏列表
            List<Item> favorites = itemService.getUserFavorites(currentUser.getId());

            // 手动分页
            int start = (page - 1) * limit;
            int end = Math.min(start + limit, favorites.size());
            List<Item> pagedFavorites = favorites.subList(start, end);

            // 转换为响应DTO
            List<ItemResponse> responses = pagedFavorites.stream()
                    .map(this::convertToResponse)
                    .collect(Collectors.toList());

            PageResponse<ItemResponse> response = new PageResponse<>(
                responses, favorites.size(), page, limit
            );

            return ApiResponse.success("获取收藏列表成功", response);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "获取收藏列表失败: " + e.getMessage());
        }
    }

    /**
     * 检查物品是否被当前用户收藏
     */
    @GetMapping("/{id}/favorite-status")
    public ApiResponse<?> checkFavoriteStatus(@PathVariable Long id, Authentication authentication) {
        try {
            if (authentication == null) {
                Map<String, Object> result = new HashMap<>();
                result.put("favorited", false);
                result.put("favoriteCount", itemService.getFavoriteCount(id));
                return ApiResponse.success("获取收藏状态成功", result);
            }

            User currentUser = getCurrentUser(authentication);
            boolean isFavorited = itemService.isFavoritedByUser(id, currentUser.getId());  
            long favoriteCount = itemService.getFavoriteCount(id);

            Map<String, Object> result = new HashMap<>();
            result.put("favorited", isFavorited);
            result.put("favoriteCount", favoriteCount);

            return ApiResponse.success("获取收藏状态成功", result);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "获取收藏状态失败: " + e.getMessage());
        }
    }

    /**
     * 记录分享行为
     */
    @PostMapping("/{id}/share")
    public ApiResponse<?> recordShare(@PathVariable Long id) {
        try {
            int shareCount = itemService.incrementShareCount(id);

            Map<String, Object> result = new HashMap<>();
            result.put("itemId", id);
            result.put("shareCount", shareCount);

            return ApiResponse.success("分享记录成功", result);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "记录分享失败: " + e.getMessage());
        }
    }

    /**
     * 获取物品分享链接
     */
    @GetMapping("/{id}/share-link")
    public ApiResponse<?> getShareLink(@PathVariable Long id) {
        try {
            itemService.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("物品不存在"));        

            String shareUrl = qrCodeService.generateItemShareUrl(id);

            Map<String, Object> result = new HashMap<>();
            result.put("itemId", id);
            result.put("shareUrl", shareUrl);

            return ApiResponse.success("获取分享链接成功", result);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "获取分享链接失败: " + e.getMessage());
        }
    }

    /**
     * 生成物品分享二维码
     */
    @GetMapping("/{id}/qrcode")
    public ApiResponse<?> generateQRCode(
            @PathVariable Long id,
            @RequestParam(defaultValue = "300") int width,
            @RequestParam(defaultValue = "300") int height) {
        try {
            itemService.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("物品不存在"));        

            String shareUrl = qrCodeService.generateItemShareUrl(id);
            String qrCodeBase64 = qrCodeService.generateQRCodeBase64(shareUrl, width, height);

            Map<String, Object> result = new HashMap<>();
            result.put("itemId", id);
            result.put("shareUrl", shareUrl);
            result.put("qrCode", qrCodeBase64);

            return ApiResponse.success("生成二维码成功", result);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "生成二维码失败: " + e.getMessage());
        }
    }

    /**
     * 获取最新发布的物品列表
     */
    @GetMapping("/latest")
    public ApiResponse<?> getLatestItems() {
        try {
            List<Item> items = itemService.findLatestItems(10);
            List<ItemResponse> responses = items.stream()
                    .map(this::convertToResponse)
                    .collect(Collectors.toList());

            return ApiResponse.success("获取最新物品成功", responses);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "获取最新物品失败: " + e.getMessage());
        }
    }

    /**
     * 获取热门推荐物品
     * 综合浏览量、点赞量、认领数和发布时间计算热门度
     */
    @GetMapping("/hot")
    public ApiResponse<?> getHotItems(
            @RequestParam(required = false) String category,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {
        try {
            // 参数验证
            if (page < 1) page = 1;
            if (limit < 1 || limit > 100) limit = 20;

            Pageable pageable = PageRequest.of(page - 1, limit);

            Page<Item> itemPage;
            if (category != null && !category.isEmpty()) {
                // 按分类获取热门推荐
                Item.Category categoryEnum = EnumUtil.parse(Item.Category.class, category);
                itemPage = itemService.findHotItemsByCategory(categoryEnum, pageable);     
            } else {
                // 获取所有热门推荐
                itemPage = itemService.findHotItems(pageable);
            }

            List<ItemResponse> items = itemPage.getContent().stream()
                    .map(this::convertToResponse)
                    .collect(Collectors.toList());

            PageResponse<ItemResponse> response = new PageResponse<>(
                items, itemPage.getTotalElements(), page, limit
            );

            return ApiResponse.success("获取热门推荐成功", response);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, "参数错误: " + e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "获取热门推荐失败: " + e.getMessage());
        }
    }

    /**
     * 搜索物品
     */
    @GetMapping("/search")
    public ApiResponse<?> searchItems(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {
        try {
            if (keyword == null || keyword.trim().isEmpty()) {
                return ApiResponse.error(400, "搜索关键词不能为空");
            }

            Pageable pageable = PageRequest.of(page - 1, limit, Sort.by(Sort.Direction.DESC, "createdAt"));

            Page<Item> itemPage = itemService.findItemsWithFilters(
                null, null, Item.Status.AVAILABLE, null, keyword, pageable
            );

            List<ItemResponse> items = itemPage.getContent().stream()
                    .map(this::convertToResponse)
                    .collect(Collectors.toList());

            PageResponse<ItemResponse> response = new PageResponse<>(
                items, itemPage.getTotalElements(), page, limit
            );

            return ApiResponse.success("搜索成功", response);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "搜索失败: " + e.getMessage());
        }
    }


    /**
     * 审核图片内容
     */
    @PostMapping("/audit-image")
    public ApiResponse<?> auditImage(@RequestBody Map<String, String> request) { 
        try {
            String imageUrl = request.get("imageUrl");

            if (imageUrl == null || imageUrl.trim().isEmpty()) {
                return ApiResponse.error(400, "图片URL不能为空");
            }

            com.masu.campusdonation.dto.AuditResult result = aiAuditService.auditImage(imageUrl);

            return ApiResponse.success("图片审核完成", result);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "图片审核失败: " + e.getMessage());
        }
    }

    /**
     * 获取当前登录用户
     */
    private User getCurrentUser(Authentication authentication) {
        // 从UserDetails中获取用户ID
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal(); 
        Long userId = userDetails.getId();

        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
    }

    /**
     * 转换Item为ItemResponse
     */
    private ItemResponse convertToResponse(Item item) {
        ItemResponse response = new ItemResponse();
        response.setId(item.getId());
        response.setTitle(item.getTitle());
        response.setCategory(EnumUtil.toSnakeCase(item.getCategory()));
        response.setConditionLevel(EnumUtil.toSnakeCase(item.getConditionLevel()));        
        response.setDescription(item.getDescription());
        response.setImages(item.getImages());
        response.setPickupMethod(EnumUtil.toSnakeCase(item.getPickupMethod()));
        response.setPickupLocation(item.getPickupLocation());
        response.setMinCreditScore(item.getMinCreditScore());
        response.setStatus(EnumUtil.toSnakeCase(item.getStatus()));
        response.setViewCount(item.getViewCount());
        response.setLikeCount(item.getLikeCount());
        response.setShareCount(item.getShareCount());
        response.setCreatedAt(item.getCreatedAt());
        response.setUpdatedAt(item.getUpdatedAt());

        // 设置用户信息
        if (item.getUser() != null) {
            ItemResponse.UserBasicInfo userInfo = new ItemResponse.UserBasicInfo();        
            userInfo.setId(item.getUser().getId());
            userInfo.setUsername(item.getUser().getUsername());
            userInfo.setAvatarUrl(item.getUser().getAvatarUrl());
            userInfo.setCreditScore(item.getUser().getCreditScore());
            userInfo.setUserLevel(EnumUtil.toSnakeCase(item.getUser().getUserLevel()));    
            
            // 计算捐赠次数和领取次数
            long donationCount = itemRepository.countByUserId(item.getUser().getId());
            long claimCount = claimRepository.countByApplicantId(item.getUser().getId());
            userInfo.setDonationCount((int) donationCount);
            userInfo.setClaimCount((int) claimCount);
            
            response.setUser(userInfo);
        }

        return response;
    }
}