package com.masu.campusdonation.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.masu.campusdonation.dto.MessageDtos;
import com.masu.campusdonation.entity.User;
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
 * 私信模块API测试
 * 测试范围：
 * - 发送私信
 * - 获取会话列表
 * - 获取对话记录
 * - 标记消息已读
 * - 获取未读消息数
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@AutoConfigureMockMvc
@Transactional
public class MessageApiTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    // ==================== 私信模块测试 ====================

    @Test
    @DisplayName("✓ 发送私信成功")
    public void testSendMessageSuccess() throws Exception {
        // 创建两个测试用户
        User sender = ensureTestUser("sender@example.edu");
        User receiver = ensureTestUser("receiver@example.edu");
        String token = generateToken(sender);

        // 构建请求体
        MessageDtos.SendRequest request = new MessageDtos.SendRequest();
        request.setReceiverId(receiver.getId());
        request.setContent("这是一条测试私信");

        mockMvc.perform(post("/api/v1/messages")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("发送成功"))
                .andExpect(jsonPath("$.data.senderId").value(sender.getId()))
                .andExpect(jsonPath("$.data.receiverId").value(receiver.getId()))
                .andExpect(jsonPath("$.data.content").value("这是一条测试私信"))
                .andDo(result -> System.out.println("✓ 发送私信成功"));
    }

    @Test
    @DisplayName("✓ 获取会话列表")
    public void testConversations() throws Exception {
        // 创建测试用户和会话
        User user1 = ensureTestUser("user1@example.edu");
        User user2 = ensureTestUser("user2@example.edu");
        String token = generateToken(user1);

        // 发送一条消息，创建会话
        sendMessage(user1, user2, "测试会话消息");

        mockMvc.perform(get("/api/v1/messages")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("获取会话列表成功"))
                .andExpect(jsonPath("$.data").isArray())
                .andDo(result -> System.out.println("✓ 获取会话列表成功"));
    }

    @Test
    @DisplayName("✓ 获取对话记录")
    public void testConversation() throws Exception {
        // 创建测试用户和多条消息
        User user1 = ensureTestUser("user1-conv@example.edu");
        User user2 = ensureTestUser("user2-conv@example.edu");
        String token = generateToken(user1);

        // 发送多条消息
        sendMessage(user1, user2, "消息1");
        sendMessage(user2, user1, "消息2");
        sendMessage(user1, user2, "消息3");

        mockMvc.perform(get("/api/v1/messages/conversation/{peerId}", user2.getId())
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("获取会话成功"))
                .andExpect(jsonPath("$.data").isArray())
                .andExpect(jsonPath("$.data.length()").value(3))
                .andDo(result -> System.out.println("✓ 获取对话记录成功"));
    }

    @Test
    @DisplayName("✓ 获取未读消息数")
    public void testUnreadCount() throws Exception {
        // 创建测试用户
        User user1 = ensureTestUser("user1-unread@example.edu");
        User user2 = ensureTestUser("user2-unread@example.edu");
        String token = generateToken(user1);

        // 发送一条未读消息
        sendMessage(user2, user1, "未读消息");

        mockMvc.perform(get("/api/v1/messages/unread-count")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("获取未读数成功"))
                .andExpect(jsonPath("$.data.totalUnread").value(1))
                .andDo(result -> System.out.println("✓ 获取未读消息数成功"));
    }

    @Test
    @DisplayName("✓ 标记会话为已读")
    public void testMarkRead() throws Exception {
        // 创建测试用户和未读消息
        User user1 = ensureTestUser("user1-mark@example.edu");
        User user2 = ensureTestUser("user2-mark@example.edu");
        String token = generateToken(user1);

        // 发送一条未读消息
        sendMessage(user2, user1, "需要标记为已读的消息");

        // 标记为已读
        mockMvc.perform(post("/api/v1/messages/conversation/{peerId}/read", user2.getId())
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.message").value("已标记为已读"))
                .andDo(result -> System.out.println("✓ 标记会话为已读成功"));

        // 验证未读计数为0
        mockMvc.perform(get("/api/v1/messages/unread-count")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.data.totalUnread").value(0));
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

    private void sendMessage(User sender, User receiver, String content) throws Exception {
        // 直接调用API发送消息
        String token = generateToken(sender);
        MessageDtos.SendRequest request = new MessageDtos.SendRequest();
        request.setReceiverId(receiver.getId());
        request.setContent(content);

        mockMvc.perform(post("/api/v1/messages")
                .header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk());
    }
}
