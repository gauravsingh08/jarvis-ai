# Phase 8 — RAG Concepts

## 1. What is RAG?
Retrieval-Augmented Generation retrieves relevant document chunks first, then asks the LLM to answer using that context. Jarvis never “memorizes” your PDFs inside the model weights.

## 2. Why RAG beats fine-tuning for enterprise docs
Fine-tuning is slow, expensive, and stale the moment a handbook changes. RAG updates by re-indexing files; answers stay grounded and citable.

## 3. Why chunking
Embedding models have context limits, and semantic search works best on focused passages. Chunks are the unit of retrieval.

## 4. Why overlap
Questions often refer to ideas that sit on a chunk boundary. Overlap keeps that boundary text in both neighbors so recall does not drop.

## 5. Why embed once
Indexing embeds each chunk and stores the vector. Queries only embed the question — millions of documents are not re-embedded per chat.

## 6. Why vector databases
SQL equality/LIKE cannot rank meaning. pgvector stores dense vectors and runs approximate nearest-neighbor search (HNSW).

## 7. How retrieval works
Embed question → cosine ANN in Postgres → Top-K knowledge chunks (metadata-tagged) → trim to context budget.

## 8. How PromptBuilder works
Assembles: system (answer only from context) + conversation memory + retrieved chunks + user question. Independent of ChatService.

## 9. Why PromptBuilder is separate
ChatService streams tokens. Prompt composition is a different responsibility reused later by agents/vision/voice.

## 10. How ChatGPT Enterprise likely handles PDFs
Upload → extract → chunk → embed → vector index per workspace → retrieve on ask → grounded generation + citations. Same pattern as Jarvis, at larger scale.

## 11. Upload → Final Answer
Upload file → save original → extract text → chunk (+overlap) → embed → store in pgvector + MySQL catalog → (ask) embed query → retrieve → PromptBuilder → stream LLM → SSE meta (sources + developer panel).
