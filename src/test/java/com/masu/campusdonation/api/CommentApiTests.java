package com.masu.campusdonation.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.masu.campusdonation.entity.Item;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.ItemRepository;
import com.masu.campusdonation.repository.UserRepository;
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
 * 评论模块API测试
 * 测试范围：
 * - 发表评论
 * - 回复评论
 * - 点赞/取消点赞评论
 * - 删除评论
 * - 查看物品评论
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@Transactional
public class CommentApiTests {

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

    // ==================== 评论模块测试 ====================

    @Test
    @DisplayName("✓ 发表评论成功")
    public void testCreateCommentSuccess() throws Exception {
        // 创建测试用户和物品
        User owner = ensureTestUser("comment-owner@example.edu");
        User commenter = ensureTestUser("commenter@example.edu");
        Item item = createItem(owner, "带评论物品", "这是一个带评论的测试物品", Item.Category.TEXTBOOK);
        String token = generateToken(commenter);

        // 构建请求体
        String requestBody = "{" +
                "\"content\": \"这是一条测试评论\"" +
                "}";

        mockMvc.perform(post("/api/v1/items/{itemId}/comments", item.getId())
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("评论发表成功"))
                .andExpect(jsonPath("$.data.content").value("这是一条测试评论"))
                .andDo(result -> System.out.println("✓ 发表评论成功"));
    }

    @Test
    @DisplayName("✓ 回复评论成功")
    public void testReplyCommentSuccess() throws Exception {
        // 创建测试用户和物品
        User owner = ensureTestUser("reply-owner@example.edu");
        User commenter1 = ensureTestUser("reply-commenter1@example.edu");
        User commenter2 = ensureTestUser("reply-commenter2@example.edu");
        Item item = createItem(owner, "带回复物品", "这是一个带回复的测试物品", Item.Category.DAILY);
        String token1 = generateToken(commenter1);
        String token2 = generateToken(commenter2);

        // 先发表一条评论
        String commentBody = "{" +
                "\"content\": \"这是一条可回复的评论\"" +
                "}";

        String commentResponse = mockMvc.perform(post("/api/v1/items/{itemId}/comments", item.getId())
                .header("Authorization", token1)
                .contentType(MediaType.APPLICATION_JSON)
                .content(commentBody))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // 解析响应获取commentId
        Long commentId = objectMapper.readTree(commentResponse).get("data").get("id").asLong();

        // 回复该评论
        String replyBody = "{" +
                "\"content\": \"这是对评论的回复\"," +
                "\"parentId\": " + commentId +
                "}";

        mockMvc.perform(post("/api/v1/items/{itemId}/comments", item.getId())
                .header("Authorization", token2)
                .contentType(MediaType.APPLICATION_JSON)
                .content(replyBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("评论发表成功"))
                .andExpect(jsonPath("$.data.content").value("这是对评论的回复"))
                .andDo(result -> System.out.println("✓ 回复评论成功"));
    }

    @Test
    @DisplayName("✓ 点赞评论成功")
    public void testLikeCommentSuccess() throws Exception {
        // 创建测试用户和物品
        User owner = ensureTestUser("like-owner@example.edu");
        User commenter = ensureTestUser("like-commenter@example.edu");
        User liker = ensureTestUser("liker@example.edu");
        Item item = createItem(owner, "可点赞物品", "这是一个可点赞评论的测试物品", Item.Category.OTHER);
        String token1 = generateToken(commenter);
        String token2 = generateToken(liker);

        // 先发表一条评论
        String commentBody = "{" +
                "\"content\": \"这是一条可点赞的评论\"" +
                "}";

        String commentResponse = mockMvc.perform(post("/api/v1/items/{itemId}/comments", item.getId())
                .header("Authorization", token1)
                .contentType(MediaType.APPLICATION_JSON)
                .content(commentBody))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // 解析响应获取commentId
        Long commentId = objectMapper.readTree(commentResponse).get("data").get("id").asLong();

        // 点赞评论
        mockMvc.perform(post("/api/v1/comments/{commentId}/like", commentId)
                .header("Authorization", token2)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("点赞成功"))
                .andDo(result -> System.out.println("✓ 点赞评论成功"));
    }

    @Test
    @DisplayName("✓ 取消点赞评论成功")
    public void testUnlikeCommentSuccess() throws Exception {
        // 创建测试用户和物品
        User owner = ensureTestUser("unlike-owner@example.edu");
        User commenter = ensureTestUser("unlike-commenter@example.edu");
        User liker = ensureTestUser("unlike-liker@example.edu");
        Item item = createItem(owner, "可取消点赞物品", "这是一个可取消点赞的测试物品", Item.Category.TEXTBOOK);
        String token1 = generateToken(commenter);
        String token2 = generateToken(liker);

        // 先发表一条评论
        String commentBody = "{" +
                "\"content\": \"这是一条可取消点赞的评论\"" +
                "}";

        String commentResponse = mockMvc.perform(post("/api/v1/items/{itemId}/comments", item.getId())
                .header("Authorization", token1)
                .contentType(MediaType.APPLICATION_JSON)
                .content(commentBody))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // 解析响应获取commentId
        Long commentId = objectMapper.readTree(commentResponse).get("data").get("id").asLong();

        // 先点赞
        mockMvc.perform(post("/api/v1/comments/{commentId}/like", commentId)
                .header("Authorization", token2)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());

        // 取消点赞
        mockMvc.perform(delete("/api/v1/comments/{commentId}/like", commentId)
                .header("Authorization", token2)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("取消点赞成功"))
                .andDo(result -> System.out.println("✓ 取消点赞评论成功"));
    }

    @Test
    @DisplayName("✓ 删除评论成功")
    public void testDeleteCommentSuccess() throws Exception {
        // 创建测试用户和物品
        User owner = ensureTestUser("delete-owner@example.edu");
        User commenter = ensureTestUser("delete-commenter@example.edu");
        Item item = createItem(owner, "可删除评论物品", "这是一个可删除评论的测试物品", Item.Category.ELECTRONICS);
        String token = generateToken(commenter);

        // 先发表一条评论
        String commentBody = "{" +
                "\"content\": \"这是一条可删除的评论\"" +
                "}";

        String commentResponse = mockMvc.perform(post("/api/v1/items/{itemId}/comments", item.getId())
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(commentBody))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        // 解析响应获取commentId
        Long commentId = objectMapper.readTree(commentResponse).get("data").get("id").asLong();

        // 删除评论
        mockMvc.perform(delete("/api/v1/comments/{commentId}", commentId)
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("评论删除成功"))
                .andDo(result -> System.out.println("✓ 删除评论成功"));
    }

    @Test
    @DisplayName("✓ 查看物品评论成功")
    public void testGetItemCommentsSuccess() throws Exception {
        // 创建测试用户和物品
        User owner = ensureTestUser("view-owner@example.edu");
        User commenter = ensureTestUser("view-commenter@example.edu");
        Item item = createItem(owner, "查看评论物品", "这是一个查看评论的测试物品", Item.Category.STATIONERY);
        String token = generateToken(commenter);

        // 发表一条评论
        String commentBody = "{" +
                "\"content\": \"这是一条测试评论\"" +
                "}";

        mockMvc.perform(post("/api/v1/items/{itemId}/comments", item.getId())
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(commentBody))
                .andExpect(status().isOk());

        // 查看物品评论
        mockMvc.perform(get("/api/v1/items/{itemId}/comments", item.getId())
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("获取评论列表成功"))
                .andExpect(jsonPath("$.data").isArray())
                .andDo(result -> System.out.println("✓ 查看物品评论成功"));
    }

    // ==================== 测试辅助方法 ====================

    private User ensureTestUser(String email) {
        return userRepository.findByEmail(email).orElseGet(() -> {
            User user = new User();
            user.setUsername(email.split("@")[0]);
            user.setEmail(email);
            user.setStudentId(email.split("@")[0] + "123");
            user.setPassword(passwordEncoder.encode("Password123"));
            user.setIsVerified(true);
            user.setIsNewUser(false);
            user.setUserLevel(com.masu.campusdonation.entity.User.UserLevel.normal);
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
