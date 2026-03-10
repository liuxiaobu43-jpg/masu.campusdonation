package com.masu.campusdonation.controller.admin;

import com.masu.campusdonation.dto.AdminItemDetailDTO;
import com.masu.campusdonation.dto.ApiResponse;
import com.masu.campusdonation.dto.PageResponse;
import com.masu.campusdonation.entity.AuditRecord;
import com.masu.campusdonation.entity.Item;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.AuditRecordRepository;
import com.masu.campusdonation.repository.ClaimRepository;
import com.masu.campusdonation.repository.CommentRepository;
import com.masu.campusdonation.service.ItemService;
import com.masu.campusdonation.service.NotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/items")
public class AdminItemController {

    @Autowired
    private ItemService itemService;

    @Autowired
    private AuditRecordRepository auditRecordRepository;

    @Autowired
    private ClaimRepository claimRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private NotificationService notificationService;

    /**
     * 获取物品列表（带分页和筛选）
     */
    @GetMapping
    public ApiResponse<?> getItemList(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {
        try {
            // 参数验证
            if (page < 1) page = 1;
            if (limit < 1 || limit > 100) limit = 20;

            Pageable pageable = PageRequest.of(page - 1, limit, Sort.by(Sort.Direction.DESC, "createdAt"));

            // 转换参数
            Item.Category itemCategory = null;
            if (category != null && !category.isEmpty()) {
                try {
                    itemCategory = Item.Category.valueOf(category);
                } catch (IllegalArgumentException e) {
                    // 忽略无效的分类
                }
            }

            Item.Status itemStatus = null;
            if (status != null && !status.isEmpty()) {
                try {
                    itemStatus = Item.Status.valueOf(status);
                } catch (IllegalArgumentException e) {
                    // 忽略无效的状态
                }
            }

            // 查询物品
            Page<Item> itemPage = itemService.findItemsWithFilters(
                    itemCategory, null, itemStatus, null, keyword, pageable
            );

            // 转换为响应格式
            List<Item> items = itemPage.getContent();
            PageResponse<Item> response = new PageResponse<>(
                    items, itemPage.getTotalElements(), page, limit
            );

            return ApiResponse.success("获取物品列表成功", response);
        } catch (Exception e) {
            System.err.println("获取物品列表失败: " + e.getMessage());
            return ApiResponse.error(500, "获取物品列表失败: " + e.getMessage());
        }
    }

    /**
     * 更新物品状态
     */
    @PostMapping("/{id}/status")
    public ApiResponse<?> updateItemStatus(
            @PathVariable Long id,
            @RequestParam Item.Status status) {
        try {
            Item item = itemService.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("物品不存在"));
            
            // 检查是否是下架操作
            if (status == Item.Status.REMOVED) {
                // 发送下架通知
                if (item.getUser() != null) {
                    notificationService.createItemRemovedNotification(
                            item.getUser().getId(),
                            item.getId(),
                            item.getTitle()
                    );
                }
            }
            
            item = itemService.updateItemStatus(id, status);
            return ApiResponse.success("物品状态更新成功", item);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "更新物品状态失败: " + e.getMessage());
        }
    }

    /**
     * 获取物品详情（包含审核记录）
     */
    @GetMapping("/{id}/detail")
    public ApiResponse<?> getItemDetail(@PathVariable Long id) {
        try {
            Item item = itemService.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("物品不存在"));

            // 获取审核记录
            List<AuditRecord> auditRecords = auditRecordRepository.findByItemIdOrderByCreatedAtDesc(id);

            // 获取发布者信息
            AdminItemDetailDTO.UserBasicInfo publisher = new AdminItemDetailDTO.UserBasicInfo();
            User user = item.getUser();
            if (user != null) {
                publisher.setId(user.getId());
                publisher.setUsername(user.getUsername());
                publisher.setEmail(user.getEmail());
                publisher.setStudentId(user.getStudentId());
                publisher.setCreditScore(user.getCreditScore());
                publisher.setUserLevel(user.getUserLevel() != null ? user.getUserLevel().name() : null);
            }

            // 获取物品统计
            AdminItemDetailDTO.ItemStats stats = new AdminItemDetailDTO.ItemStats();
            stats.setViewCount(item.getViewCount());
            stats.setLikeCount(item.getLikeCount());
            stats.setShareCount(item.getShareCount());
            stats.setClaimCount((int) claimRepository.countByItemId(id));
            stats.setCommentCount((int) commentRepository.countByItemId(id));

            // 组装结果
            AdminItemDetailDTO detail = new AdminItemDetailDTO();
            detail.setItem(item);
            detail.setAuditRecords(auditRecords);
            detail.setPublisher(publisher);
            detail.setStats(stats);

            return ApiResponse.success("获取物品详情成功", detail);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "获取物品详情失败: " + e.getMessage());
        }
    }

    /**
     * 管理员人工审核物品（通过/拒绝）
     */
    @PostMapping("/{id}/review")
    public ApiResponse<?> reviewItem(
            @PathVariable Long id,
            @RequestParam Boolean pass,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal User admin) {
        try {
            Item item = itemService.findById(id)
                    .orElseThrow(() -> new IllegalArgumentException("物品不存在"));

            // 保存人工审核记录
            AuditRecord record = new AuditRecord();
            record.setItemId(id);
            record.setAuditType("MANUAL");
            record.setAuditContent(item.getTitle() + " | " + item.getDescription());
            record.setPass(pass);
            record.setReason(reason != null ? reason : (pass ? "管理员审核通过" : "管理员审核拒绝"));
            record.setConfidence(10);
            record.setOptimizationSuggestion(pass ? "继续保持" : "请根据拒绝原因修改后重新发布");

            if (admin != null) {
                record.setAuditorId(admin.getId());
                record.setAuditorName(admin.getUsername());
            }

            auditRecordRepository.save(record);

            // 更新物品状态
            Item.Status newStatus = pass ? Item.Status.AVAILABLE : Item.Status.REJECTED;
            if (!pass && reason != null) {
                item.setRemoveReason(reason);
            }
            item = itemService.updateItemStatus(id, newStatus);

            return ApiResponse.success("审核完成", item);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "审核失败: " + e.getMessage());
        }
    }

    /**
     * 批量下架物品
     */
    @PostMapping("/batch/remove")
    public ApiResponse<?> batchRemoveItems(
            @RequestBody List<Long> itemIds,
            @RequestParam String reason) {
        try {
            int successCount = 0;
            for (Long id : itemIds) {
                try {
                    Item item = itemService.findById(id).orElse(null);
                    if (item != null) {
                        // 发送下架通知
                        if (item.getUser() != null) {
                            notificationService.createItemRemovedNotification(
                                    item.getUser().getId(),
                                    item.getId(),
                                    item.getTitle()
                            );
                        }
                        itemService.updateItemStatus(id, Item.Status.REMOVED);
                        item.setRemoveReason(reason);
                        itemService.updateItemStatus(id, item.getStatus());
                        successCount++;
                    }
                } catch (Exception e) {
                    System.err.println("下架物品失败 ID=" + id + ": " + e.getMessage());
                }
            }
            return ApiResponse.success("批量下架完成，成功: " + successCount + "/" + itemIds.size());
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "批量下架失败: " + e.getMessage());
        }
    }

    /**
     * 获取最近的审核记录
     */
    @GetMapping("/audit-records")
    public ApiResponse<?> getAuditRecords() {
        try {
            List<AuditRecord> records = auditRecordRepository.findTop100ByOrderByCreatedAtDesc();
            return ApiResponse.success("获取审核记录成功", records);
        } catch (Exception e) {
            e.printStackTrace();
            return ApiResponse.error(500, "获取审核记录失败: " + e.getMessage());
        }
    }
}
