package com.masu.campusdonation.repository;

import com.masu.campusdonation.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CommentRepository extends JpaRepository<Comment, Long> {

    List<Comment> findByItemId(Long itemId);

    List<Comment> findByParentId(Long parentId);

    List<Comment> findByUserId(Long userId);

    List<Comment> findByItemIdAndParentIdIsNull(Long itemId);

    long countByItemId(Long itemId);
}
