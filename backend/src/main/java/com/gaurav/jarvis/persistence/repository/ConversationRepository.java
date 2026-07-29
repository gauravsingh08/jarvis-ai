package com.gaurav.jarvis.persistence.repository;

import com.gaurav.jarvis.domain.ConversationStatus;
import com.gaurav.jarvis.persistence.entity.ConversationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ConversationRepository extends JpaRepository<ConversationEntity, String> {

    List<ConversationEntity> findByStatusOrderByUpdatedAtDesc(ConversationStatus status);

    @Query("""
            SELECT c FROM ConversationEntity c
            WHERE c.status = :status
              AND LOWER(c.title) LIKE LOWER(CONCAT('%', :query, '%'))
            ORDER BY c.updatedAt DESC
            """)
    List<ConversationEntity> searchActive(@Param("status") ConversationStatus status, @Param("query") String query);

    @Query("""
            SELECT DISTINCT c FROM ConversationEntity c
            LEFT JOIN FETCH c.messages
            WHERE c.id = :id AND c.status <> :deleted
            """)
    Optional<ConversationEntity> findByIdWithMessages(
            @Param("id") String id,
            @Param("deleted") ConversationStatus deleted
    );
}
