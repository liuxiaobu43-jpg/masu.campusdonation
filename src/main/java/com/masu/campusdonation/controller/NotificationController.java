package com.masu.campusdonation.controller;

import com.masu.campusdonation.dto.ApiResponse;
import com.masu.campusdonation.entity.Notification;
import com.masu.campusdonation.security.CustomUserDetails;
import com.masu.campusdonation.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/notifications")
@Slf4j
public class NotificationController {

    @Autowired
    private NotificationService notificationService;

    /**
     * 获取用户的所有通知
     * GET /api/notifications
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<Notification>>> getNotifications(
            Authentication authentication) {
        try {
            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            Long userId = userDetails.getId();

            List<Notification> notifications = notificationService.getUserNotifications(userId);
            return ResponseEntity.ok(ApiResponse.success("查询成功", notifications));
        } catch (Exception e) {
            log.error("获取通知列表失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * 获取用户的未读通知
     * GET /api/notifications/unread
     */
    @GetMapping("/unread")
    public ResponseEntity<ApiResponse<List<Notification>>> getUnreadNotifications(
            Authentication authentication) {
        try {
            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            Long userId = userDetails.getId();

            List<Notification> notifications = notificationService.getUnreadNotifications(userId);
            return ResponseEntity.ok(ApiResponse.success("查询成功", notifications));
        } catch (Exception e) {
            log.error("获取未读通知失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * 获取未读通知数量（按类型分组）
     * GET /api/notifications/unread-count
     */
    @GetMapping("/unread-count")
    public ResponseEntity<ApiResponse<Map<String, Long>>> getUnreadCount(
            Authentication authentication) {
        try {
            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            Long userId = userDetails.getId();

            List<Notification> unreadNotifications = notificationService.getUnreadNotifications(userId);

            // 按类型统计未读数量
            Map<String, Long> countMap = new HashMap<>();
            countMap.put("total", (long) unreadNotifications.size());
            countMap.put("claim_application", unreadNotifications.stream()
                    .filter(n -> n.getType() == Notification.Type.claim_application)
                    .count());
            countMap.put("claim_approved", unreadNotifications.stream()
                    .filter(n -> n.getType() == Notification.Type.claim_approved)
                    .count());
            countMap.put("claim_rejected", unreadNotifications.stream()
                    .filter(n -> n.getType() == Notification.Type.claim_rejected)
                    .count());
            countMap.put("comment", unreadNotifications.stream()
                    .filter(n -> n.getType() == Notification.Type.comment)
                    .count());
            countMap.put("message", unreadNotifications.stream()
                    .filter(n -> n.getType() == Notification.Type.message)
                    .count());

            return ResponseEntity.ok(ApiResponse.success("查询成功", countMap));
        } catch (Exception e) {
            log.error("获取未读通知数量失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * 标记通知为已读
     * PUT /api/notifications/{id}/read
     */
    @PutMapping("/{id}/read")
    public ResponseEntity<ApiResponse<Void>> markAsRead(
            @PathVariable Long id,
            Authentication authentication) {
        try {
            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            Long userId = userDetails.getId();

            notificationService.markAsRead(id, userId);
            return ResponseEntity.ok(ApiResponse.success("标记成功", null));
        } catch (Exception e) {
            log.error("标记通知为已读失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * 标记所有通知为已读
     * PUT /api/notifications/read-all
     */
    @PutMapping("/read-all")
    public ResponseEntity<ApiResponse<Void>> markAllAsRead(
            Authentication authentication) {
        try {
            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
            Long userId = userDetails.getId();

            notificationService.markAllAsRead(userId);
            return ResponseEntity.ok(ApiResponse.success("标记成功", null));
        } catch (Exception e) {
            log.error("标记所有通知为已读失败", e);
            return ResponseEntity.badRequest()
                    .body(ApiResponse.error(e.getMessage()));
        }
    }
}