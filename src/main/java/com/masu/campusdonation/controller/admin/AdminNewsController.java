package com.masu.campusdonation.controller.admin;

import com.masu.campusdonation.dto.ApiResponse;
import com.masu.campusdonation.dto.NewsRequest;
import com.masu.campusdonation.dto.NewsResponse;
import com.masu.campusdonation.security.CustomUserDetails;
import com.masu.campusdonation.service.NewsService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/news")
public class AdminNewsController {
    
    private final NewsService newsService;
    
    public AdminNewsController(NewsService newsService) {
        this.newsService = newsService;
    }
    
    @PostMapping
    public ApiResponse<NewsResponse> createNews(
            @RequestBody NewsRequest request,
            Authentication authentication) {
        
        CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();
        Long authorId = userDetails.getId();
        com.masu.campusdonation.entity.News news = newsService.createNews(request, authorId);
        
        NewsResponse response = new NewsResponse();
        response.setId(news.getId());
        response.setTitle(news.getTitle());
        response.setContent(news.getContent());
        response.setCoverImage(news.getCoverImage());
        response.setAuthorId(news.getAuthorId());
        response.setViewCount(news.getViewCount());
        response.setCreatedAt(news.getCreatedAt());
        response.setUpdatedAt(news.getUpdatedAt());
        response.setIsPublished(news.getIsPublished());
        
        return ApiResponse.success(response);
    }
    
    @PutMapping("/{id}")
    public ApiResponse<NewsResponse> updateNews(
            @PathVariable Long id,
            @RequestBody NewsRequest request) {
        
        com.masu.campusdonation.entity.News news = newsService.updateNews(id, request);
        
        NewsResponse response = new NewsResponse();
        response.setId(news.getId());
        response.setTitle(news.getTitle());
        response.setContent(news.getContent());
        response.setCoverImage(news.getCoverImage());
        response.setAuthorId(news.getAuthorId());
        response.setViewCount(news.getViewCount());
        response.setCreatedAt(news.getCreatedAt());
        response.setUpdatedAt(news.getUpdatedAt());
        response.setIsPublished(news.getIsPublished());
        
        return ApiResponse.success(response);
    }
    
    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteNews(@PathVariable Long id) {
        newsService.deleteNews(id);
        return ApiResponse.success();
    }
    
    @GetMapping
    public ApiResponse<Page<NewsResponse>> getAllNews(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<NewsResponse> newsPage = newsService.getAllNews(pageable);
        
        return ApiResponse.success(newsPage);
    }
    
    @GetMapping("/{id}")
    public ApiResponse<NewsResponse> getNewsById(@PathVariable Long id) {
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