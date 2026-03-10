package com.masu.campusdonation;
import com.masu.campusdonation.entity.Comment;
import com.masu.campusdonation.entity.Item;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.entity.Claim;
import com.masu.campusdonation.repository.CommentRepository;
import com.masu.campusdonation.repository.ItemRepository;
import com.masu.campusdonation.repository.UserRepository;
import com.masu.campusdonation.repository.ClaimRepository;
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
    private ClaimRepository claimRepository;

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
        
        // 创建测试物品
        long itemCount = itemRepository.count();
        if (itemCount < 10) {
            System.out.println("\n创建测试物品...");
            
            // 获取所有用户
            List<User> allUsers = userRepository.findAll();
            if (!allUsers.isEmpty()) {
                User ownerUser = allUsers.get(0); // 使用第一个用户作为物品所有者
                
                // 测试物品数据
                String[][] itemData = {
                    {"全新大学英语教材", "TEXTBOOK", "NEW", "全新未使用的大学英语教材，包含听力光盘", "SELF_PICKUP", "图书馆前"},
                    {"九成新笔记本电脑", "ELECTRONICS", "LIKE_NEW", "配置良好的笔记本电脑，适合学生使用", "SELF_PICKUP", "教学楼B区"},
                    {"运动背包", "DAILY", "GOOD", "结实耐用的运动背包，适合日常使用", "SELF_PICKUP", "操场入口"},
                    {"文具套装", "STATIONERY", "NEW", "包含钢笔、笔记本等学习用品", "SELF_PICKUP", "教室301"},
                    {"冬季外套", "CLOTHING", "GOOD", "保暖的冬季外套，适合校园穿着", "SELF_PICKUP", "宿舍楼A栋"},
                    {"计算器", "ELECTRONICS", "LIKE_NEW", "科学计算器，适合数学课程", "SELF_PICKUP", "图书馆"},
                    {"雨伞", "DAILY", "NEW", "全新的折叠雨伞，方便携带", "SELF_PICKUP", "教学楼A区"},
                    {"篮球", "DAILY", "GOOD", "标准篮球，适合校园运动", "SELF_PICKUP", "体育馆"},
                    {"耳机", "ELECTRONICS", "LIKE_NEW", "有线耳机，音质良好", "SELF_PICKUP", "宿舍区"},
                    {"书包", "DAILY", "NEW", "时尚耐用的书包，适合学生使用", "SELF_PICKUP", "校门口"}
                };
                
                for (String[] data : itemData) {
                    Item item = new Item();
                    item.setUser(ownerUser);
                    item.setTitle(data[0]);
                    item.setCategory(Item.Category.valueOf(data[1]));
                    item.setConditionLevel(Item.ConditionLevel.valueOf(data[2]));
                    item.setDescription(data[3]);
                    item.setImages(java.util.Arrays.asList("https://neeko-copilot.bytedance.net/api/text2image?prompt=campus%20donation%20item&size=512x512"));
                    item.setPickupMethod(Item.PickupMethod.valueOf(data[4]));
                    item.setPickupLocation(data[5]);
                    item.setStatus(Item.Status.AVAILABLE);
                    item.setViewCount(0);
                    item.setLikeCount(0);
                    item.setShareCount(0);
                    
                    Item savedItem = itemRepository.save(item);
                    System.out.println("✓ 创建测试物品: ID=" + savedItem.getId() + " - " + savedItem.getTitle());
                }
                
                System.out.println("\n=== 测试物品创建完成 ===");
                System.out.println("- 创建物品数量: " + (10 - (int)itemCount));
                System.out.println("- 总物品数量: " + itemRepository.count());
                System.out.println("========================\n");
            }
        } else {
            System.out.println("\n当前物品数量: " + itemCount + "，无需创建新物品");
        }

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
        
        // 创建测试领取记录
        long claimCount = claimRepository.count();
        if (claimCount < 5) {
            System.out.println("\n创建测试领取记录...");
            
            // 获取所有物品
            List<Item> allItems = itemRepository.findAll();
            
            if (allUsers.size() >= 2 && !allItems.isEmpty()) {
                User donorUser = allUsers.get(0); // 捐赠者
                User claimUser1 = allUsers.get(1); // 第一个领取者
                User claimUser2 = allUsers.size() > 2 ? allUsers.get(2) : allUsers.get(1); // 第二个领取者
                
                // 为不同物品创建领取记录
                for (int i = 0; i < Math.min(5, allItems.size()); i++) {
                    Item item = allItems.get(i);
                    User applicant = i % 2 == 0 ? claimUser1 : claimUser2; // 交替使用不同的领取者
                    
                    Claim claim = new Claim();
                    claim.setItem(item);
                    claim.setApplicant(applicant);
                    claim.setReason("我需要这个物品，谢谢！");
                    claim.setContactInfo("13800138000");
                    claim.setStatus(Claim.Status.COMPLETED); // 设置为已完成状态
                    claim.setApprovedAt(LocalDateTime.now().minusDays(1));
                    claim.setCompletedAt(LocalDateTime.now());
                    claim.setReceiverConfirmed(true);
                    claim.setReceiverConfirmedAt(LocalDateTime.now());
                    claim.setDonorConfirmed(true);
                    claim.setDonorConfirmedAt(LocalDateTime.now());
                    
                    // 更新物品状态为已捐赠
                    item.setStatus(Item.Status.DONATED);
                    item.setDonatedAt(LocalDateTime.now());
                    itemRepository.save(item);
                    
                    Claim savedClaim = claimRepository.save(claim);
                    System.out.println("✓ 创建测试领取记录: ID=" + savedClaim.getId() + " - 物品: " + item.getTitle() + " (领取者: " + applicant.getUsername() + ")");
                }
                
                System.out.println("\n=== 测试领取记录创建完成 ===");
                System.out.println("- 创建领取记录数量: " + (5 - (int)claimCount));
                System.out.println("- 总领取记录数量: " + claimRepository.count());
                System.out.println("==============================\n");
            }
        } else {
            System.out.println("\n当前领取记录数量: " + claimCount + "，无需创建新领取记录");
        }
        
        System.out.println("\n当前物品数量: " + itemRepository.count());
        System.out.println("当前领取记录数量: " + claimRepository.count());
        System.out.println("=== TestDataInsert 执行完毕 ===\n");
    }
}
