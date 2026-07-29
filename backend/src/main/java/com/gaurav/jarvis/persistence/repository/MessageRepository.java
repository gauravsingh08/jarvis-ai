package com.gaurav.jarvis.persistence.repository;

import com.gaurav.jarvis.domain.MessageRole;
import com.gaurav.jarvis.persistence.entity.MessageEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MessageRepository extends JpaRepository<MessageEntity, String> {

    List<MessageEntity> findByConversation_IdOrderByMessageOrderAsc(String conversationId);

    @Query("SELECT COALESCE(MAX(m.messageOrder), 0) FROM MessageEntity m WHERE m.conversation.id = :conversationId")
    int findMaxOrder(@Param("conversationId") String conversationId);

    Optional<MessageEntity> findFirstByConversation_IdAndRoleOrderByMessageOrderDesc(
            String conversationId,
            MessageRole role
    );

    void deleteByConversation_Id(String conversationId);
}
