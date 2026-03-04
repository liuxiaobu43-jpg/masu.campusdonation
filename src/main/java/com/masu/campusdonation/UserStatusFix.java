package com.masu.campusdonation;

import com.masu.campusdonation.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.annotation.Transactional;

/**
 * 修复用户状态
 * 将测试用户的 is_new_user 设置为 false
 */
@Configuration
@Profile("dev")
public class UserStatusFix implements CommandLineRunner {

    @Autowired
    private UserRepository userRepository;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        System.out.println("\n=== UserStatusFix 开始执行 ===");
        
        // 修复测试用户的新用户状态
        String[] testUsernames = {"钓鱼大师", "testuser", "liudc"};
        
        for (String username : testUsernames) {
            userRepository.findByUsername(username).ifPresent(user -> {
                if (user.getIsNewUser() != null && user.getIsNewUser()) {
                    System.out.println("修复用户 " + username + " 的新用户状态");
                    user.setIsNewUser(false);
                    userRepository.save(user);
                } else {
                    System.out.println("用户 " + username + " 的状态正常");
                }
            });
        }
        
        System.out.println("=== UserStatusFix 执行完成 ===\n");
    }
}
