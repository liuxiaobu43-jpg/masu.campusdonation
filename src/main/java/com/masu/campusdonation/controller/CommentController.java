package com.masu.campusdonation.controller;

import com.masu.campusdonation.dto.*;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.UserRepository;
import com.masu.campusdonation.service.CommentService;
import com.masu.campusdonation.security.CustomUserDetails;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 评论控制器
 */
@RestController
@RequestMapping("/api/v1")
@Slf4j
public class CommentController {

    @Autowired
    private CommentService commentService;

    @Autowired
    private UserRepository userRepository;

    /**
     * 获取物品的评论列表
     * GET /api/v1/items/{itemId}/comments
     */
    @GetMapping("/items/{itemId}/comments")
    public ApiResponse<?> getItemComments(
            @PathVariable Long itemId,
            Authentication authentication) {
        try {
            Long currentUserId = null;
            if (authentication != null) {
                CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
                currentUserId = userDetails.getId();
            }

            List<CommentResponse> comments = commentService.getItemComments(itemId, currentUserId);
            return ApiResponse.success("获取评论列表成功", comments);
        } catch (Exception e) {
            log.error("获取评论列表失败", e);
            return ApiResponse.error(500, "获取评论列表失败: " + e.getMessage());
        }
    }

    /**
     * 发表评论
     * POST /api/v1/items/{itemId}/comments
     */
    @PostMapping("/items/{itemId}/comments")
    public ApiResponse<?> createComment(
            @PathVariable Long itemId,
            @Validated @RequestBody CommentCreateRequest request,
            Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);
            CommentResponse response = commentService.createComment(
                    itemId,
                    request.getContent(),
                    request.getParentId(),
                    currentUser
            );
            return ApiResponse.success("评论发表成功", response);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            log.error("发表评论失败", e);
            return ApiResponse.error(500, "发表评论失败: " + e.getMessage());
        }
    }

    /**
     * 更新评论
     * PUT /api/v1/comments/{commentId}
     */
    @PutMapping("/comments/{commentId}")
    public ApiResponse<?> updateComment(
            @PathVariable Long commentId,
            @Validated @RequestBody CommentUpdateRequest request,
            Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);
            CommentResponse response = commentService.updateComment(
                    commentId,
                    request.getContent(),
                    currentUser
            );
            return ApiResponse.success("评论更新成功", response);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            log.error("更新评论失败", e);
            return ApiResponse.error(500, "更新评论失败: " + e.getMessage());
        }
    }

    /**
     * 删除评论
     * DELETE /api/v1/comments/{commentId}
     */
    @DeleteMapping("/comments/{commentId}")
    public ApiResponse<?> deleteComment(
            @PathVariable Long commentId,
            Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);
            commentService.deleteComment(commentId, currentUser);
            return ApiResponse.success("评论删除成功", null);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            log.error("删除评论失败", e);
            return ApiResponse.error(500, "删除评论失败: " + e.getMessage());
        }
    }

    /**
     * 点赞评论
     * POST /api/v1/comments/{commentId}/like
     */
    @PostMapping("/comments/{commentId}/like")
    public ApiResponse<?> likeComment(
            @PathVariable Long commentId,
            Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);
            CommentResponse response = commentService.likeComment(commentId, currentUser);
            return ApiResponse.success("点赞成功", response);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            log.error("点赞评论失败", e);
            return ApiResponse.error(500, "点赞评论失败: " + e.getMessage());
        }
    }

    /**
     * 取消点赞评论
     * DELETE /api/v1/comments/{commentId}/like
     */
    @DeleteMapping("/comments/{commentId}/like")
    public ApiResponse<?> unlikeComment(
            @PathVariable Long commentId,
            Authentication authentication) {
        try {
            User currentUser = getCurrentUser(authentication);
            CommentResponse response = commentService.unlikeComment(commentId, currentUser);
            return ApiResponse.success("取消点赞成功", response);
        } catch (IllegalArgumentException e) {
            return ApiResponse.error(400, e.getMessage());
        } catch (Exception e) {
            log.error("取消点赞评论失败", e);
            return ApiResponse.error(500, "取消点赞评论失败: " + e.getMessage());
        }
    }

    /**
     * 获取用户的评论列表
     * GET /api/v1/users/{userId}/comments
     */
    @GetMapping("/users/{userId}/comments")
    public ApiResponse<?> getUserComments(@PathVariable Long userId) {
        try {
            List<CommentResponse> comments = commentService.getUserComments(userId);
            return ApiResponse.success("获取用户评论列表成功", comments);
        } catch (Exception e) {
            log.error("获取用户评论列表失败", e);
            return ApiResponse.error(500, "获取用户评论列表失败: " + e.getMessage());
        }
    }

    /**
     * 获取当前登录用户
     */
    private User getCurrentUser(Authentication authentication) {
        if (authentication == null) {
            throw new IllegalArgumentException("未登录");
        }
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        Long userId = userDetails.getId();
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));
    }
}

