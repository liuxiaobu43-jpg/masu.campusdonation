package com.masu.campusdonation.service.impl;

import com.masu.campusdonation.dto.*;
import com.masu.campusdonation.entity.CreditHistory;
import com.masu.campusdonation.entity.User;
import com.masu.campusdonation.repository.ClaimRepository;
import com.masu.campusdonation.repository.CreditHistoryRepository;
import com.masu.campusdonation.repository.ItemFavoriteRepository;
import com.masu.campusdonation.repository.ItemRepository;
import com.masu.campusdonation.repository.UserRepository;
import com.masu.campusdonation.service.ItemService;
import com.masu.campusdonation.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Lazy;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private CreditHistoryRepository creditHistoryRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private ClaimRepository claimRepository;

    @Autowired
    private ItemFavoriteRepository itemFavoriteRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    @Lazy
    private ItemService itemService;

    @Override
    public User registerUser(User user) {
        return userRepository.save(user);
    }

    @Override
    public Optional<User> findById(Long id) {
        return userRepository.findById(id);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    @Override
    public Optional<User> findByStudentId(String studentId) {
        return userRepository.findByStudentId(studentId);
    }

    @Override
    public User updateUser(User user) {
        return userRepository.save(user);
    }

    @Override
    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    @Override
    public boolean existsByUsername(String username) {
        return userRepository.existsByUsername(username);
    }

    @Override
    public boolean existsByEmail(String email) {
        return userRepository.existsByEmail(email);
    }

    @Override
    public boolean existsByStudentId(String studentId) {
        return userRepository.existsByStudentId(studentId);
    }

    @Override
    @Transactional
    public User updateCreditScore(Long userId, Integer changeAmount, String description) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        int newScore = user.getCreditScore() + changeAmount;
        user.setCreditScore(newScore);

        // 更新用户等级
        if (newScore < 30) {
            user.setUserLevel(User.UserLevel.frozen);
        } else if (newScore < 50) {
            user.setUserLevel(User.UserLevel.observer);
        } else if (newScore < 70) {
            user.setUserLevel(User.UserLevel.normal);
        } else if (newScore < 100) {
            user.setUserLevel(User.UserLevel.good);
        } else {
            user.setUserLevel(User.UserLevel.excellent);
        }

        User savedUser = userRepository.save(user);

        // 记录信用分变动历史
        CreditHistory history = new CreditHistory();
        history.setUser(savedUser);
        history.setChangeAmount(changeAmount);
        history.setBalanceAfter(newScore);
        history.setDescription(description);
        history.setChangeType(CreditHistory.ChangeType.SYSTEM);
        creditHistoryRepository.save(history);

        return savedUser;
    }

    @Override
    public UserProfileResponse getUserProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));

        UserProfileResponse response = new UserProfileResponse();
        response.setId(user.getId());
        response.setUsername(user.getUsername());
        response.setEmail(user.getEmail());
        response.setStudentId(user.getStudentId());
        response.setRealName(user.getRealName());
        response.setAvatarUrl(user.getAvatarUrl());
        response.setPhone(user.getPhone());
        response.setBio(user.getBio());
        response.setCreditScore(user.getCreditScore());
        response.setUserLevel(user.getUserLevel().name());
        response.setIsVerified(user.getIsVerified());
        response.setIsNewUser(user.getIsNewUser());
        response.setNewUserUntil(user.getNewUserUntil());
        response.setCreatedAt(user.getCreatedAt());
        response.setLastLoginAt(user.getLastLoginAt());

        // 统计信息
        response.setDonationCount(itemRepository.countByUserId(userId));
        response.setClaimCount(claimRepository.countByApplicantId(userId));
        response.setCommentCount(0L);
        response.setFavoriteCount(itemFavoriteRepository.countByUserId(userId));

        return response;
    }

    @Override
    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));

        // 检查用户名是否已被使用
        if (request.getUsername() != null && !request.getUsername().equals(user.getUsername())) {
            if (userRepository.existsByUsername(request.getUsername())) {
                throw new IllegalArgumentException("用户名已被使用");
            }
            user.setUsername(request.getUsername());
        }

        if (request.getRealName() != null) {
            user.setRealName(request.getRealName());
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone());
        }
        if (request.getBio() != null) {
            user.setBio(request.getBio());
        }
        if (request.getAvatarUrl() != null) {
            user.setAvatarUrl(request.getAvatarUrl());
        }

        userRepository.save(user);
        return getUserProfile(userId);
    }

    @Override
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("用户不存在"));

        // 验证原密码
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) {
            throw new IllegalArgumentException("原密码错误");
        }

        // 验证新密码和确认密码
        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("两次输入的密码不一致");
        }

        // 更新密码
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
    }

    @Override
    public List<CreditHistoryResponse> getCreditHistory(Long userId) {
        List<CreditHistory> histories = creditHistoryRepository.findTop20ByUserIdOrderByCreatedAtDesc(userId);

        return histories.stream().map(history -> {
            CreditHistoryResponse response = new CreditHistoryResponse();
            response.setId(history.getId());
            response.setChangeAmount(history.getChangeAmount());
            response.setBalanceAfter(history.getBalanceAfter());
            response.setDescription(history.getDescription());
            response.setChangeType(history.getChangeType().name());
            response.setCreatedAt(history.getCreatedAt());
            return response;
        }).collect(Collectors.toList());
    }

    @Override
    public List<ItemResponse> getUserDonations(Long userId) {
        return itemService.getUserItems(userId);
    }
}

