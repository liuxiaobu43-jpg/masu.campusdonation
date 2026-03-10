package com.masu.campusdonation.service;

import com.masu.campusdonation.dto.NewsRequest;
import com.masu.campusdonation.dto.NewsResponse;
import com.masu.campusdonation.entity.News;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface NewsService {
    
    News createNews(NewsRequest request, Long authorId);
    
    News updateNews(Long id, NewsRequest request);
    
    void deleteNews(Long id);
    
    News getNewsById(Long id);
    
    Page<NewsResponse> getPublishedNews(Pageable pageable);
    
    Page<NewsResponse> getAllNews(Pageable pageable);
    
    void incrementViewCount(Long id);
}