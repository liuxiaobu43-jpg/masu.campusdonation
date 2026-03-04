package com.masu.campusdonation.repository;

import com.masu.campusdonation.entity.DailyCreditStats;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface DailyCreditStatsRepository extends JpaRepository<DailyCreditStats, Long> {

    Optional<DailyCreditStats> findByUserIdAndStatDate(Long userId, LocalDate statDate);
}
