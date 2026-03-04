package com.masu.campusdonation.repository;

import com.masu.campusdonation.entity.CommentLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface CommentLikeRepository extends JpaRepository<CommentLike, Long> {

    Optional<CommentLike> findByCommentIdAndUserId(Long commentId, Long userId);

    List<CommentLike> findByCommentId(Long commentId);

    List<CommentLike> findByUserId(Long userId);

    long countByCommentId(Long commentId);
}
