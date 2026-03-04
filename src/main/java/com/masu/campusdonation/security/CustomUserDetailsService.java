package com.masu.campusdonation.security;

import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String usernameOrEmail) throws UsernameNotFoundException {
        // 尝试通过用户名查找
        User user = userRepository.findByUsername(usernameOrEmail)
                .orElseGet(() -> 
                    // 如果用户名不存在，尝试通过邮箱查找
                    userRepository.findByEmail(usernameOrEmail)
                            .orElseThrow(() -> new UsernameNotFoundException("User not found with username or email: " + usernameOrEmail)));

        return new CustomUserDetails(user);
    }
}