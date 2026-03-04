package com.masu.campusdonation.repository;

import com.masu.campusdonation.entity.ItemFavorite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ItemFavoriteRepository extends JpaRepository<ItemFavorite, Long> {

    Optional<ItemFavorite> findByItemIdAndUserId(Long itemId, Long userId);

    boolean existsByItemIdAndUserId(Long itemId, Long userId);

    void deleteByItemIdAndUserId(Long itemId, Long userId);

    List<ItemFavorite> findByUserIdOrderByCreatedAtDesc(Long userId);

    long countByItemId(Long itemId);

    long countByUserId(Long userId);
}
