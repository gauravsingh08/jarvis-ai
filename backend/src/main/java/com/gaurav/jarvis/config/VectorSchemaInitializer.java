package com.gaurav.jarvis.config;

import com.gaurav.jarvis.exception.VectorStoreException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Bootstraps the vector schema on startup:
 * 1. Verify / create pgvector extension
 * 2. Create document_embedding table
 * 3. Create HNSW (or IVFFlat) index for cosine ANN search
 */
@Component
@Order(1)
@ConditionalOnProperty(prefix = "jarvis.vector", name = "enabled", havingValue = "true", matchIfMissing = true)
public class VectorSchemaInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(VectorSchemaInitializer.class);

    private final JdbcTemplate jdbc;
    private final VectorProperties properties;

    public VectorSchemaInitializer(
            @Qualifier("vectorJdbcTemplate") JdbcTemplate jdbc,
            VectorProperties properties
    ) {
        this.jdbc = jdbc;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        int dimensions = properties.getDimensions();
        try {
            ensurePgvectorExtension();
            ensureTable(dimensions);
            ensureIndex();
            Boolean installed = jdbc.queryForObject(
                    "SELECT EXISTS (SELECT 1 FROM pg_extension WHERE extname = 'vector')",
                    Boolean.class
            );
            if (!Boolean.TRUE.equals(installed)) {
                throw new VectorStoreException(
                        "pgvector extension is not installed. See docs: install CREATE EXTENSION vector."
                );
            }
            log.info("Vector store ready: pgvector verified, dimensions={}, indexType={}",
                    dimensions, properties.getIndexType());
        } catch (VectorStoreException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new VectorStoreException(
                    "PostgreSQL vector database unavailable or pgvector missing. "
                            + "Ensure Postgres is running, database 'jarvis_vector' exists, "
                            + "and CREATE EXTENSION vector succeeds. Cause: " + ex.getMessage(),
                    ex
            );
        }
    }

    private void ensurePgvectorExtension() {
        jdbc.execute("CREATE EXTENSION IF NOT EXISTS vector");
        log.info("pgvector extension ensured (CREATE EXTENSION IF NOT EXISTS vector)");
    }

    private void ensureTable(int dimensions) {
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS document_embedding (
                    id UUID PRIMARY KEY,
                    document_id VARCHAR(128) NOT NULL,
                    chunk_id VARCHAR(128) NOT NULL,
                    content TEXT NOT NULL,
                    embedding vector(%d) NOT NULL,
                    metadata JSONB NOT NULL DEFAULT '{}'::jsonb,
                    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
                    embedding_model VARCHAR(128) NOT NULL,
                    embedding_dimensions INT NOT NULL,
                    content_type VARCHAR(32) NOT NULL DEFAULT 'TEXT',
                    UNIQUE (document_id, chunk_id)
                )
                """.formatted(dimensions));

        jdbc.execute("""
                CREATE INDEX IF NOT EXISTS idx_document_embedding_document_id
                ON document_embedding (document_id)
                """);
        jdbc.execute("""
                CREATE INDEX IF NOT EXISTS idx_document_embedding_model
                ON document_embedding (embedding_model)
                """);
    }

    private void ensureIndex() {
        String type = properties.getIndexType() == null
                ? "hnsw"
                : properties.getIndexType().trim().toLowerCase();

        if ("ivfflat".equals(type)) {
            // IVFFlat: good for bulk-loaded corpora; needs ANALYZE + lists tuned for scale.
            jdbc.execute("""
                    CREATE INDEX IF NOT EXISTS idx_document_embedding_ivfflat
                    ON document_embedding
                    USING ivfflat (embedding vector_cosine_ops)
                    WITH (lists = 100)
                    """);
            log.info("IVFFlat cosine index ensured (lists=100)");
        } else {
            // HNSW: best default for interactive low-latency ANN; no training step required.
            jdbc.execute("""
                    CREATE INDEX IF NOT EXISTS idx_document_embedding_hnsw
                    ON document_embedding
                    USING hnsw (embedding vector_cosine_ops)
                    WITH (m = 16, ef_construction = 64)
                    """);
            log.info("HNSW cosine index ensured (m=16, ef_construction=64)");
        }
    }
}
