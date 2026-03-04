package com.masu.campusdonation.service;
import com.masu.campusdonation.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
public interface AdminUserService {
    Page<User> searchUsers(String keyword, User.Role role, Pageable pageable);
    void freezeUser(Long userId);
    void unfreezeUser(Long userId);
    void verifyUser(Long userId);
    void adjustCredit(Long userId, Integer delta, String reason);
    Page<User> findPendingUsers(String keyword, Pageable pageable);
    void approveRegistration(Long userId, Long adminId);
    void rejectRegistration(Long userId, Long adminId, String reason);
    void approveRegistrationWithSms(Long userId, Long adminId);
}
