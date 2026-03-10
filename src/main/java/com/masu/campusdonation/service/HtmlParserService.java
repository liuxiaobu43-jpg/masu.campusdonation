package com.masu.campusdonation.service;

import com.masu.campusdonation.dto.NewsRequest;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Service
public class HtmlParserService {
    
    /**
     * 解析HTML文件，提取新闻内容
     * @param file HTML文件
     * @return 新闻请求对象
     * @throws IOException 解析错误
     */
    public NewsRequest parseHtmlFile(MultipartFile file) throws IOException {
        // 读取文件内容
        String htmlContent = new String(file.getBytes(), StandardCharsets.UTF_8);
        
        // 解析HTML
        Document doc = Jsoup.parse(htmlContent);
        
        // 提取标题
        String title = extractTitle(doc);
        
        // 提取正文
        String content = extractContent(doc);
        
        // 提取图片（这里暂时返回空，后续可以处理图片上传）
        String coverImage = extractCoverImage(doc);
        
        // 创建新闻请求对象
        NewsRequest newsRequest = new NewsRequest();
        newsRequest.setTitle(title);
        newsRequest.setContent(content);
        newsRequest.setCoverImage(coverImage);
        newsRequest.setIsPublished(false); // 默认设为草稿
        
        return newsRequest;
    }
    
    /**
     * 提取HTML标题
     * @param doc HTML文档
     * @return 标题
     */
    private String extractTitle(Document doc) {
        // 首先尝试从title标签提取
        String title = doc.title();
        if (title != null && !title.trim().isEmpty()) {
            return title;
        }
        
        // 尝试从h1标签提取
        Element h1 = doc.selectFirst("h1");
        if (h1 != null) {
            return h1.text();
        }
        
        // 尝试从h2标签提取
        Element h2 = doc.selectFirst("h2");
        if (h2 != null) {
            return h2.text();
        }
        
        return "未识别标题";
    }
    
    /**
     * 提取HTML正文内容
     * @param doc HTML文档
     * @return 正文内容
     */
    private String extractContent(Document doc) {
        // 尝试从main标签提取
        Element main = doc.selectFirst("main");
        if (main != null) {
            return main.html();
        }
        
        // 尝试从article标签提取
        Element article = doc.selectFirst("article");
        if (article != null) {
            return article.html();
        }
        
        // 尝试从div标签提取（通常正文会在某个div中）
        Elements divs = doc.select("div");
        for (Element div : divs) {
            // 选择内容较长的div作为正文
            if (div.text().length() > 200) {
                return div.html();
            }
        }
        
        // 如果都没找到，返回整个body的内容
        Element body = doc.body();
        if (body != null) {
            return body.html();
        }
        
        return "";
    }
    
    /**
     * 提取封面图片
     * @param doc HTML文档
     * @return 图片URL
     */
    private String extractCoverImage(Document doc) {
        // 尝试提取第一个图片
        Element img = doc.selectFirst("img");
        if (img != null) {
            String src = img.attr("src");
            if (src != null && !src.trim().isEmpty()) {
                return src;
            }
        }
        
        return "";
    }
    
    /**
     * 提取HTML中的所有图片
     * @param doc HTML文档
     * @return 图片URL列表
     */
    public List<String> extractImages(Document doc) {
        List<String> images = new ArrayList<>();
        Elements imgElements = doc.select("img");
        for (Element img : imgElements) {
            String src = img.attr("src");
            if (src != null && !src.trim().isEmpty()) {
                images.add(src);
            }
        }
        return images;
    }
}