package com.masu.campusdonation.controller;

import com.masu.campusdonation.dto.ApiResponse;
import com.masu.campusdonation.dto.NewsResponse;
import com.masu.campusdonation.service.NewsService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/news")
public class NewsController {
    
    private final NewsService newsService;
    
    public NewsController(NewsService newsService) {
        this.newsService = newsService;
    }
    
    @GetMapping
    public ApiResponse<Page<NewsResponse>> getNews(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<NewsResponse> newsPage = newsService.getPublishedNews(pageable);
        
        return ApiResponse.success(newsPage);
    }
    
    @GetMapping("/{id}")
    public ApiResponse<NewsResponse> getNewsById(@PathVariable Long id) {
        newsService.incrementViewCount(id);
        // 转换实体为响应DTO
        com.masu.campusdonation.entity.News newsEntity = newsService.getNewsById(id);
        NewsResponse news = new NewsResponse();
        news.setId(newsEntity.getId());
        news.setTitle(newsEntity.getTitle());
        news.setContent(newsEntity.getContent());
        news.setCoverImage(newsEntity.getCoverImage());
        news.setAuthorId(newsEntity.getAuthorId());
        if (newsEntity.getAuthor() != null) {
            news.setAuthorName(newsEntity.getAuthor().getUsername());
        }
        news.setViewCount(newsEntity.getViewCount());
        news.setCreatedAt(newsEntity.getCreatedAt());
        news.setUpdatedAt(newsEntity.getUpdatedAt());
        news.setIsPublished(newsEntity.getIsPublished());
        return ApiResponse.success(news);
    }
}