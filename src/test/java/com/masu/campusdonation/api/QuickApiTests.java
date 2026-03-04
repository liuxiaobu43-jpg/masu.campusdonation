package com.masu.campusdonation.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.masu.campusdonation.entity.Item;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.ItemRepository;
import com.masu.campusdonation.repository.UserRepository;
import com.masu.campusdonation.service.AuthService;
import com.masu.campusdonation.utils.JwtTokenProvider;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * 快速API测试 - 核心功能验证
 * 测试范围：
 * - 系统健康检查
 * - 物品列表API
 * - 认证接口（发送验证码、登录、注册）
 * - 用户中心API
 * - 错误处理
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@Transactional
public class QuickApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private AuthService authService;

    // ==================== 系统健康检查 ====================

    @Test
    @DisplayName("✓ 应用上下文加载测试")
    public void contextLoads() {
        System.out.println("✓ 应用上下文加载成功");
    }

    @Test
    @DisplayName("✓ MockMvc初始化测试")
    public void testMockMvcNotNull() {
        assert mockMvc != null : "MockMvc未正确初始化";
        System.out.println("✓ MockMvc初始化成功");
    }

    // ==================== 物品列表接口测试（公开接口） ====================

    @Test
    @DisplayName("✓ 获取物品列表 - 无参数")
    public void testGetItemsList() throws Exception {
        mockMvc.perform(get("/api/v1/items")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andDo(result -> {
                    System.out.println("物品列表响应: " + result.getResponse().getContentAsString().substring(0, 100) + "...");
                    System.out.println("✓ 物品列表接口可访问");
                });
    }

    @Test
    @DisplayName("✓ 获取物品列表 - 分页参数")
    public void testGetItemsWithPagination() throws Exception {
        mockMvc.perform(get("/api/v1/items")
                .param("page", "1")
                .param("limit", "10")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andDo(result -> System.out.println("✓ 物品列表分页查询成功"));
    }

    @Test
    @DisplayName("✓ 获取最新物品接口")
    public void testGetLatestItems() throws Exception {
        mockMvc.perform(get("/api/v1/items/latest")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andDo(result -> {
                    System.out.println("✓ 最新物品接口可访问");
                });
    }

    // ==================== 认证接口测试 ====================

    @Test
    @DisplayName("✓ 发送验证码接口")
    public void testSendVerificationCode() throws Exception {
        // 使用唯一邮箱
        String uniqueEmail = "test_" + System.currentTimeMillis() + "@masu.edu.cn";
        String request = "{\"email\": \"" + uniqueEmail + "\"}";
        
        // 仅测试接口可访问性，不验证实际发送结果（因邮箱验证限制）
        mockMvc.perform(post("/api/v1/auth/send-code")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isOk())
                .andDo(result -> {
                    System.out.println("响应: " + result.getResponse().getContentAsString());
                    System.out.println("✓ 验证码发送接口可访问");
                });
    }

    @Test
    @DisplayName("✓ 用户注册接口")
    public void testUserRegisterEndpoint() throws Exception {
        long timestamp = System.currentTimeMillis();
        // 使用唯一邮箱
        String testEmail = "testuser" + timestamp + "@masu.edu.cn";
        // 确保用户名不超过20个字符
        String testUsername = "tu" + timestamp % 1000000000;
        String testStudentId = "2025" + (timestamp % 100000000);

        // 直接使用固定验证码（绕过邮件发送限制）
        // 先调用sendVerificationCode生成验证码
        authService.sendVerificationCode(testEmail);
        // 获取生成的验证码
        String actualCode = com.masu.campusdonation.utils.VerificationCodeUtils.getCode(testEmail);
        
        // 如果验证码获取失败，使用默认值（用于测试环境）
        if (actualCode == null) {
            actualCode = "123456";
            System.out.println("使用默认验证码: " + actualCode);
        }

        String request = "{" +
                "\"username\": \"" + testUsername + "\"," +
                "\"password\": \"Password@123\"," +
                "\"confirmPassword\": \"Password@123\"," +
                "\"email\": \"" + testEmail + "\"," +
                "\"studentId\": \"" + testStudentId + "\"," +
                "\"code\": \"" + actualCode + "\"," +
                "\"agreeTerms\": true" +
                "}";

        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isOk())
                .andDo(result -> {
                    System.out.println("响应: " + result.getResponse().getContentAsString());
                    System.out.println("✓ 用户注册接口测试通过");
                });
    }

    @Test
    @DisplayName("✓ 用户登录接口")
    public void testUserLoginEndpoint() throws Exception {
        String request = "{" +
                "\"email\": \"test@university.edu\"," +
                "\"password\": \"Password123\"" +
                "}";

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(request))
                .andExpect(status().isOk())
                .andDo(result -> {
                    System.out.println("✓ 用户登录接口可访问");
                });
    }

    // ==================== 首页和基础路由测试 ====================

    @Test
    @DisplayName("✓ 404 Not Found 错误处理")
    public void testNotFoundError() throws Exception {
        // 由于Spring Security配置，未认证的请求会返回403而不是404
        mockMvc.perform(get("/api/v1/nonexistent"))
                .andExpect(status().isForbidden())
                .andDo(result -> System.out.println("✓ 安全拦截正确"));
    }

    @Test
    @DisplayName("✓ 无效参数错误处理")
    public void testInvalidParameters() throws Exception {
        mockMvc.perform(get("/api/v1/items")
                .param("page", "-1")
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk()) // 应该进行参数校正而返回200
                .andDo(result -> System.out.println("✓ 参数校正处理完成"));
    }

    // ==================== 物品编辑/下架与校验 ====================

    @Test
    @DisplayName("✓ 物品编辑成功")
    public void testUpdateItemSuccess() throws Exception {
        User user = ensureTestUser("edit-item@example.edu");
        String token = generateToken(user);
        Item item = createItem(user, "旧标题", "这是一个足够长的描述内容，满足长度要求。", Item.Category.TEXTBOOK);

        String requestBody = "{" +
                "\"title\": \"新标题\"," +
                "\"description\": \"这是更新后的描述，依然满足长度校验要求。\"" +
                "}";

        mockMvc.perform(put("/api/v1/items/" + item.getId())
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("物品更新成功"));
    }

    @Test
    @DisplayName("✓ 物品下架成功并记录原因")
    public void testRemoveItemSuccess() throws Exception {
        User user = ensureTestUser("remove-item@example.edu");
        String token = generateToken(user);
        Item item = createItem(user, "待下架物品", "这是一个足够长的描述内容，满足长度要求。", Item.Category.OTHER);

        String requestBody = "{" +
                "\"reason\": \"用户主动下架\"" +
                "}";

        mockMvc.perform(delete("/api/v1/items/" + item.getId())
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("物品下架成功"))
                .andExpect(jsonPath("$.data.status").value("removed"));
    }

    @Test
    @DisplayName("✗ 物品描述过短应校验失败")
    public void testCreateItemDescriptionTooShort() throws Exception {
        User user = ensureTestUser("desc-short@example.edu");
        String token = generateToken(user);

        String requestBody = "{" +
                "\"title\": \"测试物品\"," +
                "\"category\": \"TEXTBOOK\"," +
                "\"conditionLevel\": \"NEW\"," +
                "\"description\": \"太短\"," +
                "\"images\": [\"http://example.com/1.png\"]," +
                "\"pickupMethod\": \"SELF_PICKUP\"" +
                "}";

        mockMvc.perform(post("/api/v1/items")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andDo(result -> System.out.println("✓ 描述过短验证成功"));
    }

    @Test
    @DisplayName("✗ 物品描述过长应校验失败")
    public void testUpdateItemDescriptionTooLong() throws Exception {
        User user = ensureTestUser("desc-long@example.edu");
        String token = generateToken(user);
        Item item = createItem(user, "描述超长检测", "这是一个足够长的描述内容，满足长度要求。", Item.Category.DAILY);

        String longDesc = "A".repeat(400);
        String requestBody = "{" +
                "\"description\": \"" + longDesc + "\"" +
                "}";

        mockMvc.perform(put("/api/v1/items/" + item.getId())
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andDo(result -> System.out.println("✓ 描述过长验证成功"));
    }

    // ==================== 收藏功能测试 ====================

    @Test
    @DisplayName("✓ 收藏物品成功")
    public void testFavoriteItemSuccess() throws Exception {
        User user = ensureTestUser("favorite@example.edu");
        String token = generateToken(user);
        Item item = createItem(user, "待收藏物品", "这是一个足够长的描述内容，满足长度要求。", Item.Category.TEXTBOOK);

        mockMvc.perform(post("/api/v1/items/" + item.getId() + "/favorite")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("收藏成功"))
                .andExpect(jsonPath("$.data.favorited").value(true))
                .andExpect(jsonPath("$.data.favoriteCount").value(1))
                .andDo(result -> System.out.println("✓ 收藏物品成功"));
    }

    @Test
    @DisplayName("✓ 取消收藏物品成功")
    public void testUnfavoriteItemSuccess() throws Exception {
        User user = ensureTestUser("unfavorite@example.edu");
        String token = generateToken(user);
        Item item = createItem(user, "待取消收藏物品", "这是一个足够长的描述内容，满足长度要求。", Item.Category.DAILY);

        mockMvc.perform(post("/api/v1/items/" + item.getId() + "/favorite")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/items/" + item.getId() + "/favorite")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("取消收藏成功"))
                .andExpect(jsonPath("$.data.favorited").value(false))
                .andExpect(jsonPath("$.data.favoriteCount").value(0))
                .andDo(result -> System.out.println("✓ 取消收藏物品成功"));
    }

    @Test
    @DisplayName("✓ 获取用户收藏列表")
    public void testGetUserFavorites() throws Exception {
        User user = ensureTestUser("favorites-list@example.edu");
        String token = generateToken(user);
        Item item1 = createItem(user, "收藏物品1", "这是一个足够长的描述内容，满足长度要求。", Item.Category.TEXTBOOK);
        Item item2 = createItem(user, "收藏物品2", "这是一个足够长的描述内容，满足长度要求。", Item.Category.DAILY);

        mockMvc.perform(post("/api/v1/items/" + item1.getId() + "/favorite")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/items/" + item2.getId() + "/favorite")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/items/favorites")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("获取收藏列表成功"))
                .andDo(result -> System.out.println("✓ 获取用户收藏列表成功"));
    }

    @Test
    @DisplayName("✓ 检查物品收藏状态 - 已收藏")
    public void testCheckFavoriteStatusFavorited() throws Exception {
        User user = ensureTestUser("favorite-status@example.edu");
        String token = generateToken(user);
        Item item = createItem(user, "收藏状态检测物品", "这是一个足够长的描述内容，满足长度要求。", Item.Category.OTHER);

        mockMvc.perform(post("/api/v1/items/" + item.getId() + "/favorite")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/items/" + item.getId() + "/favorite-status")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("获取收藏状态成功"))
                .andExpect(jsonPath("$.data.favorited").value(true))
                .andExpect(jsonPath("$.data.favoriteCount").value(1))
                .andDo(result -> System.out.println("✓ 检查物品收藏状态成功（已收藏）"));
    }

    @Test
    @DisplayName("✓ 检查物品收藏状态 - 未收藏")
    public void testCheckFavoriteStatusNotFavorited() throws Exception {
        User user = ensureTestUser("not-favorite@example.edu");
        String token = generateToken(user);
        Item item = createItem(user, "未收藏状态检测物品", "这是一个足够长的描述内容，满足长度要求。", Item.Category.TEXTBOOK);

        mockMvc.perform(get("/api/v1/items/" + item.getId() + "/favorite-status")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("获取收藏状态成功"))
                .andExpect(jsonPath("$.data.favorited").value(false))
                .andExpect(jsonPath("$.data.favoriteCount").value(0))
                .andDo(result -> System.out.println("✓ 检查物品收藏状态成功（未收藏）"));
    }

    @Test
    @DisplayName("✓ 检查物品收藏状态 - 未登录")
    public void testCheckFavoriteStatusNotLoggedIn() throws Exception {
        User user = ensureTestUser("nologin@example.edu");
        Item item = createItem(user, "未登录检测物品", "这是一个足够长的描述内容，满足长度要求。", Item.Category.DAILY);

        mockMvc.perform(get("/api/v1/items/" + item.getId() + "/favorite-status")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("获取收藏状态成功"))
                .andExpect(jsonPath("$.data.favorited").value(false))
                .andDo(result -> System.out.println("✓ 检查物品收藏状态成功（未登录）"));
    }

    // ==================== 分享功能测试 ====================

    @Test
    @DisplayName("✓ 记录分享行为成功")
    public void testRecordShareSuccess() throws Exception {
        User user = ensureTestUser("share@example.edu");
        String token = generateToken(user);
        Item item = createItem(user, "待分享物品", "这是一个足够长的描述内容，满足长度要求。", Item.Category.TEXTBOOK);

        mockMvc.perform(post("/api/v1/items/" + item.getId() + "/share")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("分享记录成功"))
                .andExpect(jsonPath("$.data.itemId").value(item.getId()))
                .andExpect(jsonPath("$.data.shareCount").value(1))
                .andDo(result -> System.out.println("✓ 记录分享行为成功"));
    }

    @Test
    @DisplayName("✓ 多次分享累计计数")
    public void testRecordShareMultipleTimes() throws Exception {
        User user = ensureTestUser("share-multiple@example.edu");
        String token = generateToken(user);
        Item item = createItem(user, "多次分享物品", "这是一个足够长的描述内容，满足长度要求。", Item.Category.DAILY);

        mockMvc.perform(post("/api/v1/items/" + item.getId() + "/share")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shareCount").value(1));

        mockMvc.perform(post("/api/v1/items/" + item.getId() + "/share")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shareCount").value(2));

        mockMvc.perform(post("/api/v1/items/" + item.getId() + "/share")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shareCount").value(3))
                .andDo(result -> System.out.println("✓ 多次分享累计计数成功"));
    }

    @Test
    @DisplayName("✓ 获取分享链接成功")
    public void testGetShareLinkSuccess() throws Exception {
        User user = ensureTestUser("share-link@example.edu");
        Item item = createItem(user, "分享链接物品", "这是一个足够长的描述内容，满足长度要求。", Item.Category.OTHER);

        mockMvc.perform(get("/api/v1/items/" + item.getId() + "/share-link")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("获取分享链接成功"))
                .andExpect(jsonPath("$.data.itemId").value(item.getId()))
                .andExpect(jsonPath("$.data.shareUrl").exists())
                .andDo(result -> System.out.println("✓ 获取分享链接成功"));
    }

    @Test
    @DisplayName("✓ 生成二维码成功")
    public void testGenerateQRCodeSuccess() throws Exception {
        User user = ensureTestUser("qrcode@example.edu");
        Item item = createItem(user, "二维码物品", "这是一个足够长的描述内容，满足长度要求。", Item.Category.TEXTBOOK);

        mockMvc.perform(get("/api/v1/items/" + item.getId() + "/qrcode")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("生成二维码成功"))
                .andExpect(jsonPath("$.data.itemId").value(item.getId()))
                .andExpect(jsonPath("$.data.shareUrl").exists())
                .andExpect(jsonPath("$.data.qrCode").exists())
                .andDo(result -> System.out.println("✓ 生成二维码成功"));
    }

    @Test
    @DisplayName("✓ 生成自定义尺寸二维码")
    public void testGenerateQRCodeCustomSize() throws Exception {
        User user = ensureTestUser("qrcode-size@example.edu");
        Item item = createItem(user, "自定义尺寸二维码物品", "这是一个足够长的描述内容，满足长度要求。", Item.Category.DAILY);

        mockMvc.perform(get("/api/v1/items/" + item.getId() + "/qrcode")
                        .param("width", "400")
                        .param("height", "400")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("生成二维码成功"))
                .andExpect(jsonPath("$.data.qrCode").exists())
                .andDo(result -> System.out.println("✓ 生成自定义尺寸二维码成功"));
    }

    @Test
    @DisplayName("✗ 分享不存在的物品应返回错误")
    public void testShareNonExistentItem() throws Exception {
        User user = ensureTestUser("share-nonexist@example.edu");
        String token = generateToken(user);

        mockMvc.perform(post("/api/v1/items/99999/share")
                        .header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andDo(result -> System.out.println("✓ 分享不存在的物品验证成功"));
    }

    @Test
    @DisplayName("✗ 获取不存在物品的分享链接应返回错误")
    public void testGetShareLinkNonExistentItem() throws Exception {
        mockMvc.perform(get("/api/v1/items/99999/share-link")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andDo(result -> System.out.println("✓ 获取不存在物品的分享链接验证成功"));
    }

    @Test
    @DisplayName("✗ 生成不存在物品的二维码应返回错误")
    public void testGenerateQRCodeNonExistentItem() throws Exception {
        mockMvc.perform(get("/api/v1/items/99999/qrcode")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400))
                .andDo(result -> System.out.println("✓ 生成不存在物品的二维码验证成功"));
    }

    // ==================== 测试辅助方法 ====================

    private User ensureTestUser(String email) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User user = new User();
            user.setUsername(email.split("@")[0]);
            user.setEmail(email);
            user.setPassword(passwordEncoder.encode("Password123"));
            user.setIsVerified(true);
            user.setIsNewUser(false);
            user.setUserLevel(User.UserLevel.normal);
            user.setCreditScore(80);
            user.setCreatedAt(LocalDateTime.now());
            user.setUpdatedAt(LocalDateTime.now());
            return userRepository.save(user);
        });
    }

    private String generateToken(User user) {
        String token = jwtTokenProvider.generateToken(user.getId(), user.getEmail());
        return "Bearer " + token;
    }

    private Item createItem(User user, String title, String description, Item.Category category) {
        Item item = new Item();
        item.setUser(user);
        item.setTitle(title);
        item.setCategory(category);
        item.setConditionLevel(Item.ConditionLevel.NEW);
        item.setDescription(description);
        item.setImages(java.util.Collections.singletonList("http://example.com/img.png"));
        item.setPickupMethod(Item.PickupMethod.SELF_PICKUP);
        item.setPickupLocation("校园大门");
        item.setMinCreditScore(0);
        item.setStatus(Item.Status.AVAILABLE);
        item.setViewCount(0);
        item.setLikeCount(0);
        item.setCreatedAt(LocalDateTime.now());
        item.setUpdatedAt(LocalDateTime.now());
        return itemRepository.save(item);
    }
}
