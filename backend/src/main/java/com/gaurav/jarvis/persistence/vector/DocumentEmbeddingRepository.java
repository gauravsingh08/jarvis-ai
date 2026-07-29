package com.gaurav.jarvis.persistence.vector;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gaurav.jarvis.domain.EmbeddingContentType;
import com.gaurav.jarvis.exception.VectorNotFoundException;
import com.gaurav.jarvis.exception.VectorStoreException;
import com.pgvector.PGvector;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * JDBC repository against PostgreSQL + pgvector.
 * Uses cosine distance operator {@code <=>} and returns similarity as {@code 1 - distance}.
 */
@Repository
@ConditionalOnProperty(prefix = "jarvis.vector", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DocumentEmbeddingRepository {

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    private final RowMapper<DocumentEmbedding> rowMapper = this::mapRow;

    public DocumentEmbeddingRepository(
            @Qualifier("vectorJdbcTemplate") JdbcTemplate jdbc,
            ObjectMapper objectMapper
    ) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    public DocumentEmbedding insert(DocumentEmbedding entity) {
        UUID id = entity.getId() != null ? entity.getId() : UUID.randomUUID();
        Instant now = Instant.now();
        entity.setId(id);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);

        try {
            jdbc.update(connection -> {
                PreparedStatement ps = connection.prepareStatement("""
                        INSERT INTO document_embedding (
                            id, document_id, chunk_id, content, embedding, metadata,
                            created_at, updated_at, embedding_model, embedding_dimensions, content_type
                        ) VALUES (?, ?, ?, ?, ?, CAST(? AS jsonb), ?, ?, ?, ?, ?)
                        """);
                ps.setObject(1, id);
                ps.setString(2, entity.getDocumentId());
                ps.setString(3, entity.getChunkId());
                ps.setString(4, entity.getContent());
                ps.setObject(5, new PGvector(entity.getEmbedding()));
                ps.setString(6, toJson(entity.getMetadata()));
                ps.setTimestamp(7, Timestamp.from(now));
                ps.setTimestamp(8, Timestamp.from(now));
                ps.setString(9, entity.getEmbeddingModel());
                ps.setInt(10, entity.getEmbeddingDimensions());
                ps.setString(11, entity.getContentType() != null
                        ? entity.getContentType().name()
                        : EmbeddingContentType.TEXT.name());
                return ps;
            });
            return entity;
        } catch (Exception ex) {
            throw new VectorStoreException("Failed to store embedding", ex);
        }
    }

    public Optional<DocumentEmbedding> findById(UUID id) {
        try {
            DocumentEmbedding row = jdbc.queryForObject(
                    """
                    SELECT id, document_id, chunk_id, content, embedding, metadata,
                           created_at, updated_at, embedding_model, embedding_dimensions, content_type
                    FROM document_embedding WHERE id = ?
                    """,
                    rowMapper,
                    id
            );
            return Optional.ofNullable(row);
        } catch (EmptyResultDataAccessException ex) {
            return Optional.empty();
        } catch (Exception ex) {
            throw new VectorStoreException("Failed to retrieve embedding: " + id, ex);
        }
    }

    public DocumentEmbedding update(DocumentEmbedding entity) {
        Instant now = Instant.now();
        entity.setUpdatedAt(now);
        try {
            int updated = jdbc.update(connection -> {
                PreparedStatement ps = connection.prepareStatement("""
                        UPDATE document_embedding SET
                            document_id = ?,
                            chunk_id = ?,
                            content = ?,
                            embedding = ?,
                            metadata = CAST(? AS jsonb),
                            updated_at = ?,
                            embedding_model = ?,
                            embedding_dimensions = ?,
                            content_type = ?
                        WHERE id = ?
                        """);
                ps.setString(1, entity.getDocumentId());
                ps.setString(2, entity.getChunkId());
                ps.setString(3, entity.getContent());
                ps.setObject(4, new PGvector(entity.getEmbedding()));
                ps.setString(5, toJson(entity.getMetadata()));
                ps.setTimestamp(6, Timestamp.from(now));
                ps.setString(7, entity.getEmbeddingModel());
                ps.setInt(8, entity.getEmbeddingDimensions());
                ps.setString(9, entity.getContentType() != null
                        ? entity.getContentType().name()
                        : EmbeddingContentType.TEXT.name());
                ps.setObject(10, entity.getId());
                return ps;
            });
            if (updated == 0) {
                throw new VectorNotFoundException(String.valueOf(entity.getId()));
            }
            return entity;
        } catch (VectorNotFoundException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new VectorStoreException("Failed to update embedding: " + entity.getId(), ex);
        }
    }

    public void deleteById(UUID id) {
        try {
            int deleted = jdbc.update("DELETE FROM document_embedding WHERE id = ?", id);
            if (deleted == 0) {
                throw new VectorNotFoundException(String.valueOf(id));
            }
        } catch (VectorNotFoundException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new VectorStoreException("Failed to delete embedding: " + id, ex);
        }
    }

    public long count() {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM document_embedding", Long.class);
        return count != null ? count : 0L;
    }

    public int deleteByDocumentId(String documentId) {
        try {
            return jdbc.update("DELETE FROM document_embedding WHERE document_id = ?", documentId);
        } catch (Exception ex) {
            throw new VectorStoreException("Failed to delete embeddings for document: " + documentId, ex);
        }
    }

    public long countByDocumentId(String documentId) {
        try {
            Long count = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM document_embedding WHERE document_id = ?",
                    Long.class,
                    documentId
            );
            return count != null ? count : 0L;
        } catch (Exception ex) {
            throw new VectorStoreException("Failed to count embeddings for document: " + documentId, ex);
        }
    }

    /**
     * Cosine similarity search using pgvector {@code <=>} (cosine distance).
     * Similarity = 1 - distance. Optional minSimilarity filters in SQL.
     */
    public List<SimilarityHit> searchSimilar(
            float[] queryEmbedding,
            int topK,
            double minSimilarity,
            String embeddingModel
    ) {
        return searchSimilarInternal(queryEmbedding, topK, minSimilarity, embeddingModel, false);
    }

    /**
     * Same as {@link #searchSimilar} but restricted to knowledge-base chunks
     * ({@code metadata->>'knowledgeDocumentId' IS NOT NULL}).
     */
    public List<SimilarityHit> searchSimilarKnowledge(
            float[] queryEmbedding,
            int topK,
            double minSimilarity,
            String embeddingModel
    ) {
        return searchSimilarInternal(queryEmbedding, topK, minSimilarity, embeddingModel, true);
    }

    private List<SimilarityHit> searchSimilarInternal(
            float[] queryEmbedding,
            int topK,
            double minSimilarity,
            String embeddingModel,
            boolean knowledgeOnly
    ) {
        double maxDistance = 1.0 - minSimilarity;
        String knowledgeFilter = knowledgeOnly
                ? " AND metadata->>'knowledgeDocumentId' IS NOT NULL"
                : "";
        String sql = """
                SELECT id, document_id, chunk_id, content, embedding, metadata,
                       created_at, updated_at, embedding_model, embedding_dimensions, content_type,
                       (1 - (embedding <=> ?::vector)) AS similarity
                FROM document_embedding
                WHERE embedding_model = ?
                  AND (embedding <=> ?::vector) <= ?
                """ + knowledgeFilter + """
                ORDER BY embedding <=> ?::vector
                LIMIT ?
                """;
        try {
            PGvector query = new PGvector(queryEmbedding);
            return jdbc.query(connection -> {
                PreparedStatement ps = connection.prepareStatement(sql);
                ps.setObject(1, query);
                ps.setString(2, embeddingModel);
                ps.setObject(3, query);
                ps.setDouble(4, maxDistance);
                ps.setObject(5, query);
                ps.setInt(6, topK);
                return ps;
            }, (rs, rowNum) -> {
                DocumentEmbedding embedding = mapRow(rs, rowNum);
                double similarity = rs.getDouble("similarity");
                return new SimilarityHit(embedding, similarity);
            });
        } catch (Exception ex) {
            throw new VectorStoreException(
                    knowledgeOnly ? "Knowledge similarity search failed" : "Similarity search failed",
                    ex
            );
        }
    }

    private DocumentEmbedding mapRow(ResultSet rs, int rowNum) throws SQLException {
        DocumentEmbedding entity = new DocumentEmbedding();
        entity.setId((UUID) rs.getObject("id"));
        entity.setDocumentId(rs.getString("document_id"));
        entity.setChunkId(rs.getString("chunk_id"));
        entity.setContent(rs.getString("content"));

        PGvector pgvector = (PGvector) rs.getObject("embedding");
        if (pgvector != null) {
            entity.setEmbedding(pgvector.toArray());
        }

        entity.setMetadata(fromJson(rs.getString("metadata")));
        Timestamp created = rs.getTimestamp("created_at");
        Timestamp updated = rs.getTimestamp("updated_at");
        entity.setCreatedAt(created != null ? created.toInstant() : null);
        entity.setUpdatedAt(updated != null ? updated.toInstant() : null);
        entity.setEmbeddingModel(rs.getString("embedding_model"));
        entity.setEmbeddingDimensions(rs.getInt("embedding_dimensions"));
        String contentType = rs.getString("content_type");
        entity.setContentType(contentType != null
                ? EmbeddingContentType.valueOf(contentType)
                : EmbeddingContentType.TEXT);
        return entity;
    }

    private String toJson(Map<String, Object> metadata) {
        try {
            Map<String, Object> safe = metadata != null ? metadata : Map.of();
            return objectMapper.writeValueAsString(safe);
        } catch (JsonProcessingException ex) {
            throw new VectorStoreException("Failed to serialize metadata", ex);
        }
    }

    private Map<String, Object> fromJson(String json) {
        if (json == null || json.isBlank()) {
            return new HashMap<>();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (JsonProcessingException ex) {
            return new HashMap<>();
        }
    }

    public record SimilarityHit(DocumentEmbedding embedding, double similarity) {}
}
