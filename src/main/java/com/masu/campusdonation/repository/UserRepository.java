package com.masu.campusdonation.repository;

import com.masu.campusdonation.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    Optional<User> findByEmail(String email);

    Optional<User> findByStudentId(String studentId);

    Optional<User> findByPhone(String phone);

    boolean existsByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByStudentId(String studentId);

    boolean existsByPhone(String phone);

    Page<User> findByRole(User.Role role, Pageable pageable);

    Page<User> findByRoleAndUsernameContainingIgnoreCaseOrRoleAndEmailContainingIgnoreCase(User.Role role1, String usernameLike, User.Role role2, String emailLike, Pageable pageable);

    Page<User> findByUsernameContainingIgnoreCaseOrEmailContainingIgnoreCase(String usernameLike, String emailLike, Pageable pageable);

    /**
     * 统计在线用户数（最近指定时间内登录）
     */
    long countByLastLoginAtAfter(LocalDateTime time);

    long countByCreatedAtAfter(LocalDateTime time);

    Page<User> findByRegistrationStatus(User.RegistrationStatus status, Pageable pageable);

    Page<User> findByRegistrationStatusAndUsernameContainingIgnoreCase(User.RegistrationStatus status, String like, Pageable pageable);
}
