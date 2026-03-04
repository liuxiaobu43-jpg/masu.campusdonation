package com.masu.campusdonation.repository;

import com.masu.campusdonation.entity.ItemLike;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ItemLikeRepository extends JpaRepository<ItemLike, Long> {

    Optional<ItemLike> findByItemIdAndUserId(Long itemId, Long userId);

    boolean existsByItemIdAndUserId(Long itemId, Long userId);

    void deleteByItemIdAndUserId(Long itemId, Long userId);

    long countByItemId(Long itemId);
}

