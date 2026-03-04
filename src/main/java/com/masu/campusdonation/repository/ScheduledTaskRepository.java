package com.masu.campusdonation.repository;

import com.masu.campusdonation.entity.ScheduledTask;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface ScheduledTaskRepository extends JpaRepository<ScheduledTask, Long> {

    List<ScheduledTask> findByStatusAndExecuteAtBefore(ScheduledTask.Status status, LocalDateTime executeAt);

    List<ScheduledTask> findByTaskTypeAndTargetId(String taskType, Long targetId);
}
