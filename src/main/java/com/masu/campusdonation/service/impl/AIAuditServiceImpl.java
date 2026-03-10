package com.masu.campusdonation.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.masu.campusdonation.dto.AuditResult;
import com.masu.campusdonation.entity.Item;
import com.masu.campusdonation.service.AIAuditService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class AIAuditServiceImpl implements AIAuditService {

    // 通义千问配置
    @Value("${ali.qiwen.access-key-id}")
    private String accessKeyId;

    @Value("${ali.qiwen.access-key-secret}")
    private String accessKeySecret;

    @Value("${ali.qiwen.model}")
    private String model;

    // HTTP请求配置
    private static final String DASHSCOPE_API_URL = "https://dashscope.aliyuncs.com/api/v1/services/aigc/text-generation/generation";    
    private ObjectMapper objectMapper;
    private String authorizationHeader;

    // 广告关键词列表（规则引擎降级用）
    private static final List<String> AD_KEYWORDS = List.of("微信", "加V", "扫码", "QQ", "联系方式", "电话", "手机号", "网址", "链接", "推广", "广告");

    // 敏感内容关键词列表（规则引擎降级用）
    private static final List<String> SENSITIVE_KEYWORDS = List.of("政治", "敏感", "暴力", "色情", "赌博", "毒品");

    // 虚假信息关键词列表（规则引擎降级用）- 仅检测明显的虚假宣传
    private static final List<String> FAKE_INFO_KEYWORDS = List.of("必中", "保证赚钱", "零风险", "包赚", "日入过万");

    private final Random random = new Random();

    @PostConstruct
    public void init() {
        // 初始化ObjectMapper
        objectMapper = new ObjectMapper();
        // 生成Authorization头部
        String credential = accessKeyId + ":" + accessKeySecret;
        this.authorizationHeader = "Basic " + Base64.getEncoder().encodeToString(credential.getBytes(StandardCharsets.UTF_8));
    }

    @Override
    public AuditResult auditItem(Item item) {
        try {
            // 1. 调用通义千问API进行审核
            String prompt = buildAuditPrompt(item);
            String aiResponse = callQwenAPI(prompt);
            
            // 2. 解析API响应
            return parseAIResponse(aiResponse);
        } catch (Exception e) {
            e.printStackTrace();
            // 大模型调用失败，降级到规则引擎审核
            System.out.println("大模型调用失败，降级到规则引擎审核: " + e.getMessage());
            return fallbackAudit(item);
        }
    }
    
    /**
     * 构建审核提示词 - 重点关注标题和描述
     */
    private String buildAuditPrompt(Item item) {
        return "请作为校园公益捐赠平台的AI审核员，严格审核以下物品的标题和描述信息：\n\n" +
               "【审核重点】\n" +
               "1. 标题审核（权重40%）：\n" +
               "   - 禁止包含任何联系方式（微信、QQ、手机号、邮箱等）\n" +
               "   - 标题需准确描述物品，不得包含广告推广词汇\n" +
               "   - 标题不得包含敏感词汇\n\n" +
               "2. 描述审核（权重60%）：\n" +
               "   - 严格禁止包含任何联系方式或引导线下交易的内容\n" +
               "   - 描述需真实详细，不得夸大、虚假宣传\n" +
               "   - 禁止包含政治、暴力、色情、赌博等敏感内容\n" +
               "   - 描述需与物品分类匹配，内容充实（至少包含物品状态、使用情况等信息）\n\n" +
               "【审核标准】\n" +
               "- 发现联系方式或广告内容：必须拒绝\n" +
               "- 发现敏感违规内容：必须拒绝\n" +
               "- 描述过于简单或与分类不符：拒绝并给出建议\n" +
               "- 虚假夸大宣传：拒绝并指出具体问题\n\n" +
               "【返回格式】\n" +
               "必须严格按照JSON格式返回，不能包含任何其他文字：\n" +
               "{\"pass\": true/false, \"reason\": \"具体审核原因（若不通过需明确指出问题）\", \"confidence\": 1-10, \"optimizationSuggestion\": \"优化建议\"}\n\n" +
               "【待审核内容】\n" +
               "标题：" + item.getTitle() + "\n" +
               "描述：" + item.getDescription() + "\n" +
               "分类：" + item.getCategory() + "\n";
    }
    
    /**
     * 调用通义千问API
     */
    private String callQwenAPI(String prompt) throws Exception {
        // 构建请求体
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", model);
        
        // 构建消息列表
        List<Map<String, String>> messages = new ArrayList<>();
        
        // 系统消息
        Map<String, String> systemMessage = new HashMap<>();
        systemMessage.put("role", "system");
        systemMessage.put("content", "你是一个严格的校园捐赠平台内容审核员");
        messages.add(systemMessage);
        
        // 用户消息
        Map<String, String> userMessage = new HashMap<>();
        userMessage.put("role", "user");
        userMessage.put("content", prompt);
        messages.add(userMessage);
        
        requestBody.put("messages", messages);
        
        // 配置参数
        requestBody.put("top_p", 0.8);
        requestBody.put("top_k", 50);
        requestBody.put("temperature", 0.5);
        requestBody.put("result_format", "message");
        
        // 将请求体转换为JSON字符串
        String jsonRequestBody = objectMapper.writeValueAsString(requestBody);
        
        // 创建HTTP连接
        URL url = new URL(DASHSCOPE_API_URL);
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "application/json");
        connection.setRequestProperty("Authorization", authorizationHeader);
        connection.setDoOutput(true);
        
        // 发送请求
        try (OutputStream os = connection.getOutputStream()) {
            byte[] input = jsonRequestBody.getBytes(StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
        }
        
        // 读取响应
        StringBuilder response = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
            String responseLine;
            while ((responseLine = br.readLine()) != null) {
                response.append(responseLine.trim());
            }
        }
        
        // 解析响应
        JsonNode jsonNode = objectMapper.readTree(response.toString());
        String aiResponse = jsonNode
                .path("output")
                .path("choices")
                .get(0)
                .path("message")
                .path("content")
                .asText();
        
        // 关闭连接
        connection.disconnect();
        
        return aiResponse;
    }
    
    /**
     * 解析AI响应
     */
    private AuditResult parseAIResponse(String aiResponse) {
        AuditResult result = new AuditResult();
        
        try {
            // 使用Jackson解析JSON响应
            JsonNode jsonNode = objectMapper.readTree(aiResponse);
            
            result.setPass(jsonNode.get("pass").asBoolean());
            result.setReason(jsonNode.get("reason").asText());
            result.setConfidence(jsonNode.get("confidence").asInt());
            result.setOptimizationSuggestion(jsonNode.get("optimizationSuggestion").asText());
        } catch (Exception e) {
            e.printStackTrace();
            // 解析失败时，设置默认结果
            result.setPass(true);
            result.setReason("AI响应解析失败，默认通过");
            result.setConfidence(5);
            result.setOptimizationSuggestion("建议完善物品描述");
        }
        
        return result;
    }
    
    /**
     * 降级方案：规则引擎审核 - 重点关注标题和描述
     */
    private AuditResult fallbackAudit(Item item) {
        AuditResult result = new AuditResult();
        List<String> reasons = new ArrayList<>();

        String title = item.getTitle();
        String description = item.getDescription();
        String fullContent = title + " " + description;

        // 1. 标题和描述的广告内容检测（最高优先级）
        if (containsAdContent(title)) {
            reasons.add("标题包含广告或联系方式");
        }
        if (containsAdContent(description)) {
            reasons.add("描述包含广告或联系方式");
        }

        // 2. 标题和描述的敏感内容检测
        if (containsSensitiveContent(title)) {
            reasons.add("标题包含敏感内容");
        }
        if (containsSensitiveContent(description)) {
            reasons.add("描述包含敏感内容");
        }

        // 3. 描述质量检测
        if (description.length() < 10) {
            reasons.add("描述过于简单，请详细说明物品状况、使用情况等信息（至少10个字符）");
        }

        // 4. 虚假信息检测
        if (containsFakeInfo(fullContent)) {
            reasons.add("物品描述可能包含虚假或夸大宣传");
        }

        // 5. 分类校正检测
        if (isCategoryMismatch(title, item.getCategory())) {
            reasons.add("物品分类与标题内容可能不匹配，建议重新选择合适的分类");
        }

        // 6. 设置审核结果
        if (reasons.isEmpty()) {
            result.setPass(true);
            result.setReason("审核通过");
            result.setConfidence(8 + random.nextInt(3)); // 8-10的置信度
            result.setOptimizationSuggestion("建议补充更多物品细节，如购买时间、使用频率等");
        } else {
            result.setPass(false);
            result.setReason("审核未通过：" + String.join("；", reasons));
            result.setConfidence(7 + random.nextInt(3)); // 7-9的置信度
            result.setOptimizationSuggestion("请修改违规内容后重新发布");
        }

        return result;
    }


    @Override
    public AuditResult auditImage(String imageUrl) {
        try {
            // 调用通义千问API进行图片审核（实际应结合OCR，这里简化处理）
            String prompt = buildImageAuditPrompt(imageUrl);
            String aiResponse = callQwenAPI(prompt);
            
            // 解析AI响应
            return parseAIResponse(aiResponse);
        } catch (Exception e) {
            e.printStackTrace();
            // 降级到模拟审核
            return fallbackImageAudit(imageUrl);
        }
    }
    
    /**
     * 构建图片审核提示词 - 重点审核图片内容
     */
    private String buildImageAuditPrompt(String imageUrl) {
        return "请作为校园公益捐赠平台的AI图片审核员，审核以下图片内容：\n\n" +
               "【审核重点】\n" +
               "1. 联系方式检测（最高优先级）：\n" +
               "   - 严格禁止包含二维码（微信/支付宝/QQ等）\n" +
               "   - 严格禁止包含手机号码\n" +
               "   - 严格禁止包含微信号、QQ号等文字联系方式\n\n" +
               "2. 内容合规性：\n" +
               "   - 图片需清晰展示捐赠物品本身\n" +
               "   - 禁止包含违规、敏感、不雅内容\n" +
               "   - 禁止包含广告宣传内容\n\n" +
               "3. 图片质量：\n" +
               "   - 建议使用清晰、光线良好的物品照片\n" +
               "   - 图片需真实反映物品状况\n\n" +
               "【返回格式】\n" +
               "必须严格按照JSON格式返回：\n" +
               "{\"pass\": true/false, \"reason\": \"具体审核原因（若检测到联系方式或违规内容需明确说明）\", \"confidence\": 1-10, \"optimizationSuggestion\": \"优化建议\"}\n\n" +
               "【待审核图片】\n" +
               "图片URL：" + imageUrl + "\n\n" +
               "注意：如果图片中包含任何形式的联系方式，必须拒绝通过。";
    }
    
    /**
     * 降级方案：模拟图片审核 - 基于规则的简单检测
     */
    private AuditResult fallbackImageAudit(String imageUrl) {
        AuditResult result = new AuditResult();
        
        // 检查图片URL格式和基本安全性
        if (imageUrl == null || imageUrl.trim().isEmpty()) {
            result.setPass(false);
            result.setReason("图片URL为空");
            result.setConfidence(10);
            result.setOptimizationSuggestion("请上传有效的物品图片");
            return result;
        }

        // 检查是否为支持的图片格式
        String lowerUrl = imageUrl.toLowerCase();
        boolean isValidImageFormat = lowerUrl.endsWith(".jpg") || lowerUrl.endsWith(".jpeg") ||
                                    lowerUrl.endsWith(".png") || lowerUrl.endsWith(".gif") ||
                                    lowerUrl.endsWith(".webp") || lowerUrl.endsWith(".bmp");

        if (!isValidImageFormat && !lowerUrl.contains("image")) {
            result.setPass(false);
            result.setReason("图片格式不支持，请上传 jpg、png、gif 等常见图片格式");
            result.setConfidence(9);
            result.setOptimizationSuggestion("建议使用 jpg 或 png 格式的图片");
            return result;
        }

        // 检查图片URL中是否包含二维码相关关键词
        if (containsQRCodeKeywords(lowerUrl)) {
            result.setPass(false);
            result.setReason("图片可能包含二维码，禁止上传含有联系方式的图片");
            result.setConfidence(8);
            result.setOptimizationSuggestion("请上传不包含二维码的物品图片");
            return result;
        }

        // AI 调用失败时，默认通过审核（生产环境建议）
        // 可以在这里添加更多基于规则的检测

        result.setPass(true);
        result.setReason("图片初步审核通过（降级模式）");
        result.setConfidence(7);
        result.setOptimizationSuggestion("建议使用清晰、光线良好的物品照片，确保图片中不包含任何联系方式");

        return result;
    }

    /**
     * 检测图片URL中是否包含二维码相关关键词
     */
    private boolean containsQRCodeKeywords(String imageUrl) {
        // 二维码相关关键词
        List<String> qrCodeKeywords = Arrays.asList(
            "qrcode", "qr-code", "qr_code", "二维码", "wechat", "weixin", "alipay", "qq", "contact", "phone", "mobile"
        );
        
        for (String keyword : qrCodeKeywords) {
            if (imageUrl.toLowerCase().contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public AuditResult auditComment(String comment) {
        try {
            // 调用通义千问API进行评论审核
            String prompt = buildCommentAuditPrompt(comment);
            String aiResponse = callQwenAPI(prompt);
            
            // 解析AI响应
            return parseAIResponse(aiResponse);
        } catch (Exception e) {
            e.printStackTrace();
            // 降级到模拟审核
            return fallbackCommentAudit(comment);
        }
    }
    
    /**
     * 构建评论审核提示词
     */
    private String buildCommentAuditPrompt(String comment) {
        return "请作为校园捐赠平台的评论审核员，审核以下评论内容：\n" +
               "审核规则：\n" +
               "1. 禁止包含广告内容，如微信、QQ、联系方式等\n" +
               "2. 禁止包含政治、暴力、色情等敏感内容\n" +
               "3. 禁止包含恶意评论，如辱骂、人身攻击等\n" +
               "4. 评论内容需文明、积极\n" +
               "\n返回格式（必须是合法JSON，不能包含其他内容）：\n" +
               "{\"pass\": true/false, \"reason\": \"审核原因\", \"confidence\": 1-10, \"optimizationSuggestion\": \"优化建议\"}\n" +
               "\n评论内容：" + comment;
    }
    
    /**
     * 降级方案：模拟评论审核
     */
    private AuditResult fallbackCommentAudit(String comment) {
        AuditResult result = new AuditResult();
        List<String> commentReasons = new ArrayList<>();
        
        // 广告内容检测
        if (containsAdContent(comment)) {
            commentReasons.add("评论包含广告内容");
        }
        
        // 敏感内容检测
        if (containsSensitiveContent(comment)) {
            commentReasons.add("评论包含敏感内容");
        }
        
        // 恶意评论检测
        if (containsMaliciousContent(comment)) {
            commentReasons.add("评论可能包含恶意内容");
        }
        
        if (commentReasons.isEmpty()) {
            result.setPass(true);
            result.setReason("评论审核通过");
            result.setConfidence(9 + random.nextInt(2));
        } else {
            result.setPass(false);
            result.setReason(String.join("；", commentReasons));
            result.setConfidence(7 + random.nextInt(3));
        }
        
        return result;
    }

    /**
     * 检测是否包含广告内容
     */
    private boolean containsAdContent(String content) {
        for (String keyword : AD_KEYWORDS) {
            if (content.contains(keyword)) {
                return true;
            }
        }
        
        // 检测联系方式格式
        Pattern phonePattern = Pattern.compile("1[3-9]\\d{9}");
        Matcher phoneMatcher = phonePattern.matcher(content);
        if (phoneMatcher.find()) {
            return true;
        }
        
        // 检测微信格式
        Pattern wechatPattern = Pattern.compile("[a-zA-Z][a-zA-Z0-9_-]{5,19}");
        Matcher wechatMatcher = wechatPattern.matcher(content);
        return wechatMatcher.find();
    }

    /**
     * 检测是否包含敏感内容
     */
    private boolean containsSensitiveContent(String content) {
        for (String keyword : SENSITIVE_KEYWORDS) {
            if (content.contains(keyword)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 检测是否包含虚假信息
     */
    private boolean containsFakeInfo(String content) {
        int fakeCount = 0;
        for (String keyword : FAKE_INFO_KEYWORDS) {
            if (content.contains(keyword)) {
                fakeCount++;
            }
        }
        return fakeCount >= 2; // 超过2个虚假关键词标记为可能虚假
    }

    /**
     * 检测分类是否匹配
     */
    private boolean isCategoryMismatch(String title, Item.Category category) {
        // 模拟分类匹配检测
        String lowerTitle = title.toLowerCase();
        
        switch (category) {
            case TEXTBOOK:
                return !lowerTitle.contains("书") && !lowerTitle.contains("课本") && !lowerTitle.contains("教材");
            case ELECTRONICS:
                return !lowerTitle.contains("电子") && !lowerTitle.contains("电脑") && !lowerTitle.contains("手机") && !lowerTitle.contains("平板");
            case CLOTHING:
                return !lowerTitle.contains("衣") && !lowerTitle.contains("裤") && !lowerTitle.contains("鞋") && !lowerTitle.contains("帽");
            case STATIONERY:
                return !lowerTitle.contains("笔") && !lowerTitle.contains("本") && !lowerTitle.contains("文具");
            default:
                return false;
        }
    }

    /**
     * 检测是否包含恶意内容
     */
    private boolean containsMaliciousContent(String comment) {
        String lowerComment = comment.toLowerCase();
        return lowerComment.contains("垃圾") || lowerComment.contains("太差") || lowerComment.contains("骗子") || lowerComment.contains("假的");
    }
}
