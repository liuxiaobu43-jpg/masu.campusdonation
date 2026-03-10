package com.masu.campusdonation.repository;

import com.masu.campusdonation.entity.News;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface NewsRepository extends JpaRepository<News, Long> {
    
    Page<News> findByIsPublishedTrue(Pageable pageable);
    
    Page<News> findAll(Pageable pageable);
}