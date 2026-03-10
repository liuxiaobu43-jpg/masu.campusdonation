package com.masu.campusdonation.service;

import com.masu.campusdonation.dto.NewsRequest;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

@Service
public class QwenService {
    
    @Value("${ali.qiwen.access-key-id}")
    private String accessKeyId;
    
    @Value("${ali.qiwen.access-key-secret}")
    private String accessKeySecret;
    
    @Value("${ali.qiwen.model}")
    private String model;
    

    
    /**
     * 使用通义千问自动识别新闻内容
     * @param content 输入内容（可以是新闻文本、链接等）
     * @return 识别后的新闻请求对象
     */
    public NewsRequest autoRecognizeNews(String content) {
        try {
            // 检查是否是本地HTML文件路径
            if (content.trim().endsWith(".html") || content.trim().endsWith(".htm")) {
                return parseLocalHtmlFile(content);
            }
            
            // 检查是否是URL
            if (content.trim().startsWith("http://") || content.trim().startsWith("https://")) {
                return parseUrlContent(content);
            }
            
            // 直接处理文本内容
            return parseTextContent(content);
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        // 如果识别失败，返回空对象
        NewsRequest newsRequest = new NewsRequest();
        newsRequest.setTitle("未识别标题");
        newsRequest.setContent(content);
        newsRequest.setCoverImage("");
        newsRequest.setIsPublished(false);
        return newsRequest;
    }
    
    /**
     * 解析本地HTML文件
     * @param filePath HTML文件路径
     * @return 新闻请求对象
     */
    private NewsRequest parseLocalHtmlFile(String filePath) throws Exception {
        // 使用Jsoup解析本地HTML文件
        File htmlFile = new File(filePath);
        Document doc = Jsoup.parse(htmlFile, "UTF-8");
        
        // 提取标题
        String title = extractTitle(doc);
        
        // 提取正文
        String content = extractContent(doc);
        
        // 提取封面图片
        String coverImage = extractCoverImage(doc);
        
        // 创建新闻请求对象
        NewsRequest newsRequest = new NewsRequest();
        newsRequest.setTitle(title);
        newsRequest.setContent(content);
        newsRequest.setCoverImage(coverImage);
        newsRequest.setIsPublished(false);
        return newsRequest;
    }
    
    /**
     * 从HTML文档中提取标题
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
     * 从HTML文档中提取正文内容
     * @param doc HTML文档
     * @return 正文内容
     */
    private String extractContent(Document doc) {
        // 尝试从main标签提取
        Element main = doc.selectFirst("main");
        if (main != null) {
            return cleanContent(main.html());
        }
        
        // 尝试从article标签提取
        Element article = doc.selectFirst("article");
        if (article != null) {
            return cleanContent(article.html());
        }
        
        // 尝试从div标签提取（通常正文会在某个div中）
        Elements divs = doc.select("div");
        Element bestDiv = null;
        int maxTextLength = 0;
        
        for (Element div : divs) {
            int textLength = div.text().length();
            if (textLength > maxTextLength && textLength > 200) {
                maxTextLength = textLength;
                bestDiv = div;
            }
        }
        
        if (bestDiv != null) {
            return cleanContent(bestDiv.html());
        }
        
        // 如果都没找到，返回整个body的内容
        Element body = doc.body();
        if (body != null) {
            return cleanContent(body.html());
        }
        
        return "";
    }
    
    /**
     * 清理内容，移除无用标签和过长内容
     * @param content 原始内容
     * @return 清理后的内容
     */
    private String cleanContent(String content) {
        // 移除脚本标签
        content = content.replaceAll("<script[^>]*>.*?</script>", "");
        // 移除样式标签
        content = content.replaceAll("<style[^>]*>.*?</style>", "");
        // 移除注释
        content = content.replaceAll("<!--.*?-->", "");
        // 移除多余的空白字符
        content = content.replaceAll("\\s+", " ");
        // 限制内容长度，避免数据库错误
        if (content.length() > 60000) {
            content = content.substring(0, 60000) + "...";
        }
        // 进一步限制长度，确保不超过 TEXT 类型的限制
        if (content.length() > 65000) {
            content = content.substring(0, 65000) + "...";
        }
        return content;
    }
    
    /**
     * 从HTML文档中提取封面图片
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
     * 解析URL内容
     * @param url URL地址
     * @return 新闻请求对象
     */
    private NewsRequest parseUrlContent(String url) throws Exception {
        // 简化实现：直接返回基于URL的新闻信息
        NewsRequest newsRequest = new NewsRequest();
        newsRequest.setTitle("从URL解析的新闻");
        newsRequest.setContent(url);
        newsRequest.setCoverImage("");
        newsRequest.setIsPublished(false);
        return newsRequest;
    }
    
    /**
     * 解析文本内容
     * @param content 文本内容
     * @return 新闻请求对象
     */
    private NewsRequest parseTextContent(String content) throws Exception {
        // 简化实现：直接返回文本内容作为新闻
        NewsRequest newsRequest = new NewsRequest();
        newsRequest.setTitle(extractTitleFromContent(content));
        newsRequest.setContent(content);
        newsRequest.setCoverImage("");
        newsRequest.setIsPublished(false);
        return newsRequest;
    }
    
    /**
     * 从文件路径中提取标题
     * @param filePath 文件路径
     * @return 标题
     */
    private String extractTitleFromFilePath(String filePath) {
        // 提取文件名（不含扩展名）作为标题
        String fileName = filePath.substring(filePath.lastIndexOf("\\") + 1);
        if (fileName.contains(".")) {
            fileName = fileName.substring(0, fileName.lastIndexOf("."));
        }
        return fileName;
    }
    
    /**
     * 从内容中提取标题
     * @param content 内容
     * @return 标题
     */
    private String extractTitleFromContent(String content) {
        // 提取前50个字符作为标题
        if (content.length() > 50) {
            return content.substring(0, 50) + "...";
        }
        return content;
    }
}
