package com.masu.campusdonation.repository;

import com.masu.campusdonation.entity.CreditHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CreditHistoryRepository extends JpaRepository<CreditHistory, Long> {

    /**
     * 查找用户的信用分变动记录（按时间倒序）
     */
    List<CreditHistory> findByUserIdOrderByCreatedAtDesc(Long userId);

    /**
     * 查找用户最近N条信用分变动记录
     */
    List<CreditHistory> findTop20ByUserIdOrderByCreatedAtDesc(Long userId);
}

