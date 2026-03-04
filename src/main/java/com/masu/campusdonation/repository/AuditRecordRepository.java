package com.masu.campusdonation.repository;

import com.masu.campusdonation.entity.AuditRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditRecordRepository extends JpaRepository<AuditRecord, Long> {

    /**
     * 根据物品ID查询审核记录
     */
    List<AuditRecord> findByItemIdOrderByCreatedAtDesc(Long itemId);

    /**
     * 查询最新的审核记录（限制数量）
     */
    List<AuditRecord> findTop100ByOrderByCreatedAtDesc();
}

