package com.masu.campusdonation.service.impl;

import com.masu.campusdonation.dto.NewsRequest;
import com.masu.campusdonation.dto.NewsResponse;
import com.masu.campusdonation.entity.News;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.NewsRepository;
import com.masu.campusdonation.repository.UserRepository;
import com.masu.campusdonation.service.NewsService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import javax.persistence.EntityNotFoundException;

@Service
public class NewsServiceImpl implements NewsService {
    
    private final NewsRepository newsRepository;
    private final UserRepository userRepository;
    
    public NewsServiceImpl(NewsRepository newsRepository, UserRepository userRepository) {
        this.newsRepository = newsRepository;
        this.userRepository = userRepository;
    }
    
    @Override
    public News createNews(NewsRequest request, Long authorId) {
        News news = new News();
        news.setTitle(request.getTitle());
        news.setContent(request.getContent());
        news.setCoverImage(request.getCoverImage());
        news.setAuthorId(authorId);
        news.setIsPublished(request.getIsPublished() != null ? request.getIsPublished() : false);
        return newsRepository.save(news);
    }
    
    @Override
    public News updateNews(Long id, NewsRequest request) {
        News news = newsRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("新闻不存在"));
        
        if (request.getTitle() != null) {
            news.setTitle(request.getTitle());
        }
        if (request.getContent() != null) {
            news.setContent(request.getContent());
        }
        if (request.getCoverImage() != null) {
            news.setCoverImage(request.getCoverImage());
        }
        if (request.getIsPublished() != null) {
            news.setIsPublished(request.getIsPublished());
        }
        
        return newsRepository.save(news);
    }
    
    @Override
    public void deleteNews(Long id) {
        News news = newsRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("新闻不存在"));
        newsRepository.delete(news);
    }
    
    @Override
    public News getNewsById(Long id) {
        return newsRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("新闻不存在"));
    }
    
    @Override
    public Page<NewsResponse> getPublishedNews(Pageable pageable) {
        return newsRepository.findByIsPublishedTrue(pageable)
                .map(this::toNewsResponse);
    }
    
    @Override
    public Page<NewsResponse> getAllNews(Pageable pageable) {
        return newsRepository.findAll(pageable)
                .map(this::toNewsResponse);
    }
    
    @Override
    public void incrementViewCount(Long id) {
        News news = newsRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("新闻不存在"));
        news.setViewCount(news.getViewCount() + 1);
        newsRepository.save(news);
    }
    
    private NewsResponse toNewsResponse(News news) {
        NewsResponse response = new NewsResponse();
        response.setId(news.getId());
        response.setTitle(news.getTitle());
        response.setContent(news.getContent());
        response.setCoverImage(news.getCoverImage());
        response.setAuthorId(news.getAuthorId());
        
        if (news.getAuthor() != null) {
            response.setAuthorName(news.getAuthor().getUsername());
        } else {
            User user = userRepository.findById(news.getAuthorId()).orElse(null);
            if (user != null) {
                response.setAuthorName(user.getUsername());
            }
        }
        
        response.setViewCount(news.getViewCount());
        response.setCreatedAt(news.getCreatedAt());
        response.setUpdatedAt(news.getUpdatedAt());
        response.setIsPublished(news.getIsPublished());
        
        return response;
    }
}