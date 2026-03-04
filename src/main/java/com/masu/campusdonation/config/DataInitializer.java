package com.masu.campusdonation.config;

import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * 数据库初始化器 - 创建测试账号
 */
@Component
public class DataInitializer implements CommandLineRunner {

    @Autowired
    private UserRepository userRepository;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @Override
    public void run(String... args) throws Exception {
        initTestAccounts();
    }

    /**
     * 初始化测试账号
     */
    private void initTestAccounts() {
        System.out.println("========================================");
        System.out.println("开始初始化测试账号...");
        System.out.println("========================================");

        // 1. 普通用户 - test@university.edu
        if (!userRepository.findByEmail("test@university.edu").isPresent()) {
            User testUser = new User();
            testUser.setUsername("测试用户");
            testUser.setPassword(passwordEncoder.encode("Password123"));
            testUser.setEmail("test@university.edu");
            testUser.setStudentId("20210001");
            testUser.setRealName("张三");
            testUser.setCreditScore(100);
            testUser.setUserLevel(User.UserLevel.normal);
            testUser.setIsVerified(false);
            testUser.setIsNewUser(true);
            testUser.setNewUserUntil(LocalDateTime.now().plusDays(7));
            testUser.setRole(User.Role.USER);
            testUser.setCreatedAt(LocalDateTime.now());
            testUser.setUpdatedAt(LocalDateTime.now());
            testUser.setTotalRatings(0);
            testUser.setAverageRating(0.0);
            testUser.setGoodRatingCount(0);
            testUser.setBadRatingCount(0);
            testUser.setFastResponseCount(0);

            userRepository.save(testUser);
            System.out.println("✓ 普通用户账号创建成功: test@university.edu / Password123");
        } else {
            System.out.println("○ 普通用户账号已存在: test@university.edu");
        }

        // 2. 物品发布者 - 123@qq.com
        if (!userRepository.findByEmail("123@qq.com").isPresent()) {
            User publisher = new User();
            publisher.setUsername("物品发布者");
            publisher.setPassword(passwordEncoder.encode("Password123"));
            publisher.setEmail("123@qq.com");
            publisher.setStudentId("20210002");
            publisher.setRealName("李四");
            publisher.setCreditScore(100);
            publisher.setUserLevel(User.UserLevel.normal);
            publisher.setIsVerified(false);
            publisher.setIsNewUser(true);
            publisher.setNewUserUntil(LocalDateTime.now().plusDays(7));
            publisher.setRole(User.Role.USER);
            publisher.setCreatedAt(LocalDateTime.now());
            publisher.setUpdatedAt(LocalDateTime.now());
            publisher.setTotalRatings(0);
            publisher.setAverageRating(0.0);
            publisher.setGoodRatingCount(0);
            publisher.setBadRatingCount(0);
            publisher.setFastResponseCount(0);

            userRepository.save(publisher);
            System.out.println("✓ 发布者账号创建成功: 123@qq.com / Password123");
        } else {
            System.out.println("○ 发布者账号已存在: 123@qq.com");
        }

        // 3. 管理员 - admin@university.edu
        if (!userRepository.findByEmail("admin@university.edu").isPresent()) {
            User admin = new User();
            admin.setUsername("系统管理员");
            admin.setPassword(passwordEncoder.encode("Admin123"));
            admin.setEmail("admin@university.edu");
            admin.setStudentId("00000000");
            admin.setRealName("管理员");
            admin.setCreditScore(500);
            admin.setUserLevel(User.UserLevel.excellent);
            admin.setIsVerified(true);
            admin.setIsNewUser(false);
            admin.setNewUserUntil(null);
            admin.setRole(User.Role.ADMIN);
            admin.setCreatedAt(LocalDateTime.now());
            admin.setUpdatedAt(LocalDateTime.now());
            admin.setTotalRatings(0);
            admin.setAverageRating(0.0);
            admin.setGoodRatingCount(0);
            admin.setBadRatingCount(0);
            admin.setFastResponseCount(0);

            userRepository.save(admin);
            System.out.println("✓ 管理员账号创建成功: admin@university.edu / Admin123");
        } else {
            System.out.println("○ 管理员账号已存在: admin@university.edu");
        }

        System.out.println("========================================");
        System.out.println("测试账号初始化完成！");
        System.out.println("========================================");
        System.out.println("可用的测试账号：");
        System.out.println("1. 普通用户: test@university.edu / Password123");
        System.out.println("2. 发布者: 123@qq.com / Password123");
        System.out.println("3. 管理员: admin@university.edu / Admin123");
        System.out.println("========================================");
    }
}

