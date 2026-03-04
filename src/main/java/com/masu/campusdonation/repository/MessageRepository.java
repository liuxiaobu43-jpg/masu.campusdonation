package com.masu.campusdonation.repository;

import com.masu.campusdonation.entity.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface MessageRepository extends JpaRepository<Message, Long> {

    List<Message> findBySenderIdAndReceiverId(Long senderId, Long receiverId);

    List<Message> findByReceiverIdAndIsReadFalse(Long receiverId);

    long countByReceiverIdAndIsReadFalse(Long receiverId);

    List<Message> findTop20BySenderIdAndReceiverIdOrderByCreatedAtDesc(Long senderId, Long receiverId);
}
