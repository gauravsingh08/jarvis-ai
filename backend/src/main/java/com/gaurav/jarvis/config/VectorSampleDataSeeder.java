package com.gaurav.jarvis.config;

import com.gaurav.jarvis.dto.StoreVectorRequest;
import com.gaurav.jarvis.service.vector.VectorStoreService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Seeds a small TEXT corpus so /semantic-search works without PDF upload (Phase 8).
 * Runs only when the table is empty and jarvis.vector.seed-sample-data=true.
 */
@Component
@Order(2)
@ConditionalOnProperty(prefix = "jarvis.vector", name = "enabled", havingValue = "true", matchIfMissing = true)
public class VectorSampleDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(VectorSampleDataSeeder.class);

    private final VectorStoreService vectorStoreService;
    private final VectorProperties properties;

    public VectorSampleDataSeeder(VectorStoreService vectorStoreService, VectorProperties properties) {
        this.vectorStoreService = vectorStoreService;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!properties.isSeedSampleData()) {
            return;
        }
        if (vectorStoreService.count() > 0) {
            log.info("Vector sample seed skipped ({} existing rows)", vectorStoreService.count());
            return;
        }

        List<Sample> samples = List.of(
                sample("spring-boot", "chunk-1",
                        "Spring Boot is a Java framework that simplifies building production-ready applications with auto-configuration and embedded servers.",
                        Map.of("topic", "spring", "source", "sample")),
                sample("spring-boot", "chunk-2",
                        "Spring AI integrates large language models and embedding models into Spring applications for chat and semantic retrieval.",
                        Map.of("topic", "spring-ai", "source", "sample")),
                sample("kafka", "chunk-1",
                        "Apache Kafka is a distributed event streaming platform used for high-throughput publish-subscribe messaging.",
                        Map.of("topic", "kafka", "source", "sample")),
                sample("kafka", "chunk-2",
                        "Kafka topics store ordered logs of messages; consumers read partitions independently for scalable processing.",
                        Map.of("topic", "kafka", "source", "sample")),
                sample("ollama", "chunk-1",
                        "Ollama runs local large language models and embedding models such as llama3.2 and nomic-embed-text on your machine.",
                        Map.of("topic", "ollama", "source", "sample")),
                sample("pgvector", "chunk-1",
                        "pgvector is a PostgreSQL extension that stores dense embedding vectors and supports cosine similarity search with HNSW indexes.",
                        Map.of("topic", "vector-db", "source", "sample")),
                sample("rag", "chunk-1",
                        "Retrieval Augmented Generation uses semantic search over document chunks to ground LLM answers in private knowledge.",
                        Map.of("topic", "rag", "source", "sample")),
                sample("mysql", "chunk-1",
                        "MySQL is a relational database commonly used for transactional data such as chat conversations and user profiles.",
                        Map.of("topic", "mysql", "source", "sample")),
                sample("embeddings", "chunk-1",
                        "Text embeddings map sentences into high-dimensional vectors so that semantically similar phrases have high cosine similarity.",
                        Map.of("topic", "embeddings", "source", "sample")),
                sample("hnsw", "chunk-1",
                        "HNSW is a hierarchical navigable small world graph index used by pgvector for fast approximate nearest neighbor search.",
                        Map.of("topic", "indexes", "source", "sample"))
        );

        int stored = 0;
        for (Sample sample : samples) {
            StoreVectorRequest request = new StoreVectorRequest();
            request.setDocumentId(sample.documentId());
            request.setChunkId(sample.chunkId());
            request.setContent(sample.content());
            request.setMetadata(sample.metadata());
            request.setContentType("TEXT");
            vectorStoreService.store(request);
            stored++;
        }
        log.info("Seeded {} sample document embeddings for semantic search playground", stored);
    }

    private static Sample sample(String documentId, String chunkId, String content, Map<String, Object> metadata) {
        return new Sample(documentId, chunkId, content, metadata);
    }

    private record Sample(String documentId, String chunkId, String content, Map<String, Object> metadata) {}
}
