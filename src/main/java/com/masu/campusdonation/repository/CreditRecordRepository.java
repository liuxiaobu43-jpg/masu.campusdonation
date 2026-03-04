package com.masu.campusdonation.repository;

import com.masu.campusdonation.entity.CreditRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CreditRecordRepository extends JpaRepository<CreditRecord, Long> {

    List<CreditRecord> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<CreditRecord> findByUserIdAndChangeTypeOrderByCreatedAtDesc(Long userId, CreditRecord.ChangeType changeType);
}
