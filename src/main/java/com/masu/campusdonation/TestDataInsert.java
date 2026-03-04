package com.masu.campusdonation;
import com.masu.campusdonation.entity.Comment;
import com.masu.campusdonation.entity.Item;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.CommentRepository;
import com.masu.campusdonation.repository.ItemRepository;
import com.masu.campusdonation.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 测试数据插入类
 * 仅在开发环境使用
 */
@Configuration
@Profile("dev")
public class TestDataInsert implements CommandLineRunner {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private CommentRepository commentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;
    
    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public void run(String... args) throws Exception {
        // 检查是否已存在测试用户
        long userCount = userRepository.count();
        System.out.println("\n=== TestDataInsert 开始执行 ===");
        System.out.println("当前用户表中用户数量: " + userCount);
        
        // 固定的测试用户信息
        String testUsername = "testuser";
        String testEmail = "test@university.edu";
        
        // 额外的测试用户信息（物品所有者）
        String ownerUsername = "liudc";
        String ownerEmail = "123@qq.com";
        
        // 查找是否已存在该用户
        User existingUser = userRepository.findByUsername(testUsername).orElse(null);
        if (existingUser == null) {
            existingUser = userRepository.findByEmail(testEmail).orElse(null);
        }
        
        if (existingUser != null) {
            // 用户已存在，更新密码和状态
            System.out.println("用户已存在，更新密码和状态: " + testUsername + " (" + testEmail + ")");
            existingUser.setPassword(passwordEncoder.encode("Password123"));
            existingUser.setIsNewUser(false); // 将新用户状态设置为false，允许发布物品
            existingUser.setCreditScore(100);
            userRepository.save(existingUser);

            System.out.println("\n=== 测试用户已更新 ===");
            System.out.println("用户ID: " + existingUser.getId());
            System.out.println("用户名: " + existingUser.getUsername());
            System.out.println("邮箱: " + existingUser.getEmail());
            System.out.println("密码: Password123");
            System.out.println("====================\n");
        } else {
            // 用户不存在，创建新用户
            System.out.println("创建固定测试用户: " + testUsername + " (" + testEmail + ")");
            
            User testUser = new User();
            testUser.setUsername(testUsername);
            testUser.setPassword(passwordEncoder.encode("Password123"));
            testUser.setEmail(testEmail);
            testUser.setStudentId("2025123456");
            testUser.setCreditScore(100);
            testUser.setUserLevel(User.UserLevel.normal);
            testUser.setIsNewUser(false);
            testUser.setIsVerified(true);
            testUser.setNewUserUntil(java.time.LocalDateTime.now().plusDays(30));
            
            User savedUser = userRepository.save(testUser);
            
            System.out.println("\n=== 测试用户已创建 ===");
            System.out.println("用户ID: " + savedUser.getId());
            System.out.println("用户名: " + savedUser.getUsername());
            System.out.println("邮箱: " + savedUser.getEmail());
            System.out.println("密码: Password123");
            System.out.println("====================\n");
        }
        
        // 更新物品所有者用户的密码
        System.out.println("\n=== 更新物品所有者用户密码 ===");
        Optional<User> ownerUserOptional = userRepository.findByEmail(ownerEmail);
        if (ownerUserOptional.isPresent()) {
            User ownerUser = ownerUserOptional.get();
            ownerUser.setPassword(passwordEncoder.encode("Password123"));
            ownerUser.setIsNewUser(false);
            ownerUser.setCreditScore(100);
            userRepository.save(ownerUser);
            System.out.println("物品所有者用户密码已更新: " + ownerEmail + " -> 密码: Password123");
            System.out.println("====================\n");
        } else {
            System.out.println("物品所有者用户不存在: " + ownerEmail);
            System.out.println("====================\n");
        }
        
        // 禁止自动创建测试物品
        System.out.println("已禁用自动创建测试物品");

        // 显示所有用户信息
        System.out.println("当前所有用户信息：");
        List<User> allUsers = userRepository.findAll();
        allUsers.forEach(user -> {
            System.out.println("- 用户ID: " + user.getId() + ", 用户名: " + user.getUsername() + ", 邮箱: " + user.getEmail());
        });
        
        // 创建测试评论
        long commentCount = commentRepository.count();
        if (commentCount < 5) {
            System.out.println("\n创建测试评论...");
            
            // 获取现有物品
            List<Item> items = itemRepository.findAll();
            if (!items.isEmpty() && allUsers.size() >= 2) {
                Item testItem = items.get(0); // 使用第一个物品
                User user1 = allUsers.get(0); // 第一个用户
                User user2 = allUsers.get(1); // 第二个用户
                
                // 创建顶级评论1
                Comment comment1 = new Comment();
                comment1.setItem(testItem);
                comment1.setUser(user1);
                comment1.setParent(null);
                comment1.setContent("这是第一个测试评论，用于测试评论功能！");
                comment1.setLikeCount(0);
                comment1.setIsDeleted(false);
                comment1.setCreatedAt(LocalDateTime.now());
                comment1.setUpdatedAt(LocalDateTime.now());
                commentRepository.save(comment1);
                System.out.println("✓ 创建测试评论1: ID=" + comment1.getId() + " (用户1对物品1的顶级评论)");
                
                // 创建顶级评论2
                Comment comment2 = new Comment();
                comment2.setItem(testItem);
                comment2.setUser(user2);
                comment2.setParent(null);
                comment2.setContent("这是第二个测试评论，用于测试评论功能！");
                comment2.setLikeCount(0);
                comment2.setIsDeleted(false);
                comment2.setCreatedAt(LocalDateTime.now());
                comment2.setUpdatedAt(LocalDateTime.now());
                commentRepository.save(comment2);
                System.out.println("✓ 创建测试评论2: ID=" + comment2.getId() + " (用户2对物品1的顶级评论)");
                
                // 创建回复评论1-1（回复评论1）
                Comment reply1 = new Comment();
                reply1.setItem(testItem);
                reply1.setUser(user2);
                reply1.setParent(comment1);
                reply1.setContent("这是对第一个评论的回复，用于测试回复功能！");
                reply1.setLikeCount(0);
                reply1.setIsDeleted(false);
                reply1.setCreatedAt(LocalDateTime.now());
                reply1.setUpdatedAt(LocalDateTime.now());
                commentRepository.save(reply1);
                System.out.println("✓ 创建回复评论1-1: ID=" + reply1.getId() + " (用户2对评论1的回复)");
                
                // 创建回复评论1-2（回复评论1-1）
                Comment reply2 = new Comment();
                reply2.setItem(testItem);
                reply2.setUser(user1);
                reply2.setParent(reply1);
                reply2.setContent("这是对回复的回复，用于测试嵌套回复功能！");
                reply2.setLikeCount(0);
                reply2.setIsDeleted(false);
                reply2.setCreatedAt(LocalDateTime.now());
                reply2.setUpdatedAt(LocalDateTime.now());
                commentRepository.save(reply2);
                System.out.println("✓ 创建回复评论1-2: ID=" + reply2.getId() + " (用户1对回复1的回复)");
                
                // 创建回复评论2-1（回复评论2）
                Comment reply3 = new Comment();
                reply3.setItem(testItem);
                reply3.setUser(user1);
                reply3.setParent(comment2);
                reply3.setContent("这是对第二个评论的回复，用于测试回复功能！");
                reply3.setLikeCount(0);
                reply3.setIsDeleted(false);
                reply3.setCreatedAt(LocalDateTime.now());
                reply3.setUpdatedAt(LocalDateTime.now());
                commentRepository.save(reply3);
                System.out.println("✓ 创建回复评论2-1: ID=" + reply3.getId() + " (用户1对评论2的回复)");
                
                System.out.println("\n=== 测试评论创建完成 ===");
                System.out.println("- 物品ID: " + testItem.getId());
                System.out.println("- 评论数量: " + commentRepository.count());
                System.out.println("========================\n");
            }
        } else {
            System.out.println("\n当前评论数量: " + commentCount + "，无需创建新评论");
        }
        
        System.out.println("\n当前物品数量: " + itemRepository.count());
        System.out.println("=== TestDataInsert 执行完毕 ===\n");
    }
}
