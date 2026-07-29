package com.gaurav.jarvis.persistence.repository;

import com.gaurav.jarvis.domain.KnowledgeDocumentStatus;
import com.gaurav.jarvis.persistence.entity.KnowledgeDocumentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface KnowledgeDocumentRepository extends JpaRepository<KnowledgeDocumentEntity, String> {

    List<KnowledgeDocumentEntity> findAllByOrderByCreatedAtDesc();

    List<KnowledgeDocumentEntity> findByOriginalFilenameContainingIgnoreCaseOrderByCreatedAtDesc(String q);

    long countByStatus(KnowledgeDocumentStatus status);

    @Query("select sum(d.chunkCount) from KnowledgeDocumentEntity d where d.status = :status")
    Long sumChunkCountByStatus(@Param("status") KnowledgeDocumentStatus status);

    @Query("select max(d.indexedAt) from KnowledgeDocumentEntity d where d.status = :status")
    Instant findLatestIndexedAt(@Param("status") KnowledgeDocumentStatus status);
}
