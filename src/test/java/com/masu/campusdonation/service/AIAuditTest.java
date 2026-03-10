package com.masu.campusdonation.service;

import com.masu.campusdonation.dto.AuditResult;
import com.masu.campusdonation.entity.Item;
import com.masu.campusdonation.service.impl.AIAuditServiceImpl;
import org.junit.jupiter.api.Test;

public class AIAuditTest {

    @Test
    public void testAuditItem() {
        // 创建AIAuditServiceImpl实例
        AIAuditServiceImpl aiAuditService = new AIAuditServiceImpl();
        
        // 设置配置
        try {
            // 反射设置属性
            java.lang.reflect.Field accessKeyIdField = AIAuditServiceImpl.class.getDeclaredField("accessKeyId");
            accessKeyIdField.setAccessible(true);
            accessKeyIdField.set(aiAuditService, "YOUR_ACCESS_KEY_ID");

            java.lang.reflect.Field accessKeySecretField = AIAuditServiceImpl.class.getDeclaredField("accessKeySecret");
            accessKeySecretField.setAccessible(true);
            accessKeySecretField.set(aiAuditService, "YOUR_ACCESS_KEY_SECRET");

            java.lang.reflect.Field modelField = AIAuditServiceImpl.class.getDeclaredField("model");
            modelField.setAccessible(true);
            modelField.set(aiAuditService, "qwen-turbo");

            // 调用init方法
            java.lang.reflect.Method initMethod = AIAuditServiceImpl.class.getDeclaredMethod("init");
            initMethod.setAccessible(true);
            initMethod.invoke(aiAuditService);

            // 测试物品审核
            Item item = new Item();
            item.setTitle("测试物品");
            item.setDescription("这是一个测试物品的描述，内容完整，没有违规信息。");
            item.setCategory(Item.Category.TEXTBOOK);

            AuditResult result = aiAuditService.auditItem(item);
            System.out.println("Item audit result: " + result);
            System.out.println("Pass: " + result.isPass());
            System.out.println("Reason: " + result.getReason());
            System.out.println("Confidence: " + result.getConfidence());
            System.out.println("Optimization suggestion: " + result.getOptimizationSuggestion());

        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("测试失败，错误原因: " + e.getMessage());
        }
    }

    @Test
    public void testAuditImage() {
        // 创建AIAuditServiceImpl实例
        AIAuditServiceImpl aiAuditService = new AIAuditServiceImpl();
        
        // 设置配置
        try {
            // 反射设置属性
            java.lang.reflect.Field accessKeyIdField = AIAuditServiceImpl.class.getDeclaredField("accessKeyId");
            accessKeyIdField.setAccessible(true);
            accessKeyIdField.set(aiAuditService, "YOUR_ACCESS_KEY_ID");

            java.lang.reflect.Field accessKeySecretField = AIAuditServiceImpl.class.getDeclaredField("accessKeySecret");
            accessKeySecretField.setAccessible(true);
            accessKeySecretField.set(aiAuditService, "YOUR_ACCESS_KEY_SECRET");

            java.lang.reflect.Field modelField = AIAuditServiceImpl.class.getDeclaredField("model");
            modelField.setAccessible(true);
            modelField.set(aiAuditService, "qwen-turbo");

            // 调用init方法
            java.lang.reflect.Method initMethod = AIAuditServiceImpl.class.getDeclaredMethod("init");
            initMethod.setAccessible(true);
            initMethod.invoke(aiAuditService);

            // 测试图片审核
            String imageUrl = "https://example.com/test.jpg";

            AuditResult result = aiAuditService.auditImage(imageUrl);
            System.out.println("Image audit result: " + result);
            System.out.println("Pass: " + result.isPass());
            System.out.println("Reason: " + result.getReason());
            System.out.println("Confidence: " + result.getConfidence());
            System.out.println("Optimization suggestion: " + result.getOptimizationSuggestion());

        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("测试失败，错误原因: " + e.getMessage());
        }
    }
}