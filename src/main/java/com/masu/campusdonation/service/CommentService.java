package com.masu.campusdonation.service;

import com.masu.campusdonation.dto.CommentResponse;
import com.masu.campusdonation.dto.AuditResult;
import com.masu.campusdonation.entity.Comment;
import com.masu.campusdonation.entity.CommentLike;
import com.masu.campusdonation.entity.Item;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.CommentLikeRepository;
import com.masu.campusdonation.repository.CommentRepository;
import com.masu.campusdonation.repository.ItemRepository;
import com.masu.campusdonation.repository.UserRepository;
import com.masu.campusdonation.service.NotificationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 评论服务
 */
@Service
@Slf4j
public class CommentService {

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private CommentLikeRepository commentLikeRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AIAuditService aiAuditService;

    @Autowired
    private NotificationService notificationService;

    /**
     * 发表评论
     */
    @Transactional
    public CommentResponse createComment(Long itemId, String content, Long parentId, User user) {
        AuditResult auditResult = aiAuditService.auditComment(content);
        if (!auditResult.isPass()) {
            throw new IllegalArgumentException("评论未通过审核: " + auditResult.getReason());
        }
        // 验证物品是否存在
        Item item = itemRepository.findById(itemId)
                .orElseThrow(() -> new IllegalArgumentException("物品不存在"));

        // 如果是回复评论，验证父评论是否存在
        Comment parentComment = null;
        if (parentId != null) {
            parentComment = commentRepository.findById(parentId)
                    .orElseThrow(() -> new IllegalArgumentException("父评论不存在"));

            // 确保父评论属于同一个物品
            if (!parentComment.getItem().getId().equals(itemId)) {
                throw new IllegalArgumentException("父评论不属于该物品");
            }
        }

        // 创建评论
        Comment comment = new Comment();
        comment.setItem(item);
        comment.setUser(user);
        comment.setParent(parentComment);
        comment.setContent(content);
        comment.setLikeCount(0);
        comment.setIsDeleted(false);
        comment.setCreatedAt(LocalDateTime.now());
        comment.setUpdatedAt(LocalDateTime.now());

        Comment savedComment = commentRepository.save(comment);
        log.info("用户 {} 对物品 {} 发表了评论 {}", user.getId(), itemId, savedComment.getId());
        // 发送通知
        if (parentId != null && parentComment != null) {
            // 回复评论：通知被回复的用户
            if (!parentComment.getUser().getId().equals(user.getId())) {
                notificationService.createCommentReplyNotification(
                        parentComment.getUser().getId(),
                        itemId,
                        savedComment.getId(),
                        item.getTitle(),
                        user.getUsername()
                );
            }
        } else {
            // 直接评论物品：通知物品发布者
            if (!item.getUser().getId().equals(user.getId())) {
                notificationService.createCommentNotification(
                        item.getUser().getId(),
                        itemId,
                        savedComment.getId(),
                        item.getTitle(),
                        user.getUsername()
                );
            }
        }

        return convertToResponse(savedComment, user.getId());
    }

    /**
     * 获取物品的评论列表（分页）
     */
    @Transactional(readOnly = true)
    public List<CommentResponse> getItemComments(Long itemId, Long currentUserId) {
        // 获取所有一级评论（未被删除的）
        List<Comment> topLevelComments = commentRepository.findByItemIdAndParentIdIsNull(itemId).stream()
                .filter(comment -> !comment.getIsDeleted())
                .collect(Collectors.toList());

        // 转换为响应DTO，并递归获取回复
        return topLevelComments.stream()
                .map(comment -> convertToResponseWithReplies(comment, currentUserId))
                .collect(Collectors.toList());
    }

    /**
     * 更新评论
     */
    @Transactional
    public CommentResponse updateComment(Long commentId, String content, User user) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new IllegalArgumentException("评论不存在"));

        // 验证权限
        if (!comment.getUser().getId().equals(user.getId())) {
            throw new IllegalArgumentException("无权限修改该评论");
        }

        // 检查是否已删除
        if (comment.getIsDeleted()) {
            throw new IllegalArgumentException("评论已被删除");
        }

        AuditResult auditResult = aiAuditService.auditComment(content);
        if (!auditResult.isPass()) {
            throw new IllegalArgumentException("评论未通过审核: " + auditResult.getReason());
        }

        comment.setContent(content);
        comment.setUpdatedAt(LocalDateTime.now());

        Comment updatedComment = commentRepository.save(comment);
        log.info("用户 {} 更新了评论 {}", user.getId(), commentId);

        return convertToResponse(updatedComment, user.getId());
    }

    /**
     * 删除评论（软删除）
     */
    @Transactional
    public void deleteComment(Long commentId, User user) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new IllegalArgumentException("评论不存在"));

        // 验证权限（评论作者或物品发布者可以删除）
        if (!comment.getUser().getId().equals(user.getId()) &&
            !comment.getItem().getUser().getId().equals(user.getId())) {
            throw new IllegalArgumentException("无权限删除该评论");
        }

        // 软删除
        comment.setIsDeleted(true);
        comment.setDeletedAt(LocalDateTime.now());
        commentRepository.save(comment);

        log.info("用户 {} 删除了评论 {}", user.getId(), commentId);
    }

    /**
     * 点赞评论
     */
    @Transactional
    public CommentResponse likeComment(Long commentId, User user) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new IllegalArgumentException("评论不存在"));

        // 检查是否已点赞
        Optional<CommentLike> existingLike = commentLikeRepository.findByCommentIdAndUserId(commentId, user.getId());

        if (existingLike.isPresent()) {
            throw new IllegalArgumentException("已经点赞过该评论");
        }

        // 创建点赞记录
        CommentLike like = new CommentLike();
        like.setComment(comment);
        like.setUser(user);
        like.setCreatedAt(LocalDateTime.now());
        commentLikeRepository.save(like);

        // 更新点赞数
        comment.setLikeCount(comment.getLikeCount() + 1);
        Comment updatedComment = commentRepository.save(comment);

        log.info("用户 {} 点赞了评论 {}", user.getId(), commentId);

        return convertToResponse(updatedComment, user.getId());
    }

    /**
     * 取消点赞评论
     */
    @Transactional
    public CommentResponse unlikeComment(Long commentId, User user) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new IllegalArgumentException("评论不存在"));

        // 查找点赞记录
        CommentLike like = commentLikeRepository.findByCommentIdAndUserId(commentId, user.getId())
                .orElseThrow(() -> new IllegalArgumentException("未点赞该评论"));

        // 删除点赞记录
        commentLikeRepository.delete(like);

        // 更新点赞数
        comment.setLikeCount(Math.max(0, comment.getLikeCount() - 1));
        Comment updatedComment = commentRepository.save(comment);

        log.info("用户 {} 取消点赞评论 {}", user.getId(), commentId);

        return convertToResponse(updatedComment, user.getId());
    }

    /**
     * 获取用户的评论列表
     */
    @Transactional(readOnly = true)
    public List<CommentResponse> getUserComments(Long userId) {
        List<Comment> comments = commentRepository.findByUserId(userId).stream()
                .filter(comment -> !comment.getIsDeleted())
                .collect(Collectors.toList());

        return comments.stream()
                .map(comment -> convertToResponse(comment, userId))
                .collect(Collectors.toList());
    }

    /**
     * 转换为响应DTO（带回复）
     */
    private CommentResponse convertToResponseWithReplies(Comment comment, Long currentUserId) {
        CommentResponse response = convertToResponse(comment, currentUserId);

        // 获取回复列表
        List<Comment> replies = commentRepository.findByParentId(comment.getId()).stream()
                .filter(reply -> !reply.getIsDeleted())
                .collect(Collectors.toList());

        response.setReplies(replies.stream()
                .map(reply -> convertToResponseWithReplies(reply, currentUserId))
                .collect(Collectors.toList()));

        return response;
    }

    /**
     * 转换为响应DTO（不包含回复）
     */
    private CommentResponse convertToResponse(Comment comment, Long currentUserId) {
        CommentResponse response = new CommentResponse();
        response.setId(comment.getId());
        response.setContent(comment.getContent());
        response.setLikeCount(comment.getLikeCount());
        response.setCreatedAt(comment.getCreatedAt());
        response.setUpdatedAt(comment.getUpdatedAt());

        // 用户信息
        User user = comment.getUser();
        CommentResponse.UserBasicInfo userInfo = new CommentResponse.UserBasicInfo();
        userInfo.setId(user.getId());
        userInfo.setUsername(user.getUsername());
        userInfo.setAvatarUrl(user.getAvatarUrl());
        userInfo.setCreditScore(user.getCreditScore());
        userInfo.setAverageRating(user.getAverageRating());
        response.setUser(userInfo);

        // 检查当前用户是否点赞
        if (currentUserId != null) {
            boolean isLiked = commentLikeRepository.findByCommentIdAndUserId(comment.getId(), currentUserId).isPresent();
            response.setLiked(isLiked);
        } else {
            response.setLiked(false);
        }

        return response;
    }
}

