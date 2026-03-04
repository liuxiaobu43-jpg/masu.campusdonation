package com.masu.campusdonation.repository;

import com.masu.campusdonation.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface ConversationRepository extends JpaRepository<Conversation, Long> {
    List<Conversation> findByUser1IdAndUser2Id(Long user1Id, Long user2Id);
    
    List<Conversation> findByUser1IdAndUser2IdAndItemId(Long user1Id, Long user2Id, Long itemId);
    
    List<Conversation> findByUser1IdOrUser2IdOrderByLastMessageAtDesc(Long user1Id, Long user2Id);
}
