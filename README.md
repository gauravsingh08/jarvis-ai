# JARVIS AI — Version 1

A local ChatGPT-like app: **React** → **Spring Boot** → **Ollama** → **Llama 3**.

## Prerequisites

- Java 21
- Node.js 18+
- Ollama with `llama3.2` model

## Setup

### 1. Pull the Ollama model (required before first chat)

```powershell
ollama pull llama3.2
```

Ollama runs as a Windows service after install. Verify:

```powershell
curl http://localhost:11434/api/tags
```

> **Note:** The backend does not auto-pull models on startup (to avoid long boot delays). Pull the model manually first.

### 2. Start the backend

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

API runs at `http://localhost:8080`.

### 3. Start the frontend

```powershell
cd frontend
npm install
npm run dev
```

UI runs at `http://localhost:5173`.

## API

**POST** `/api/chat`

Request:
```json
{ "message": "Explain Spring Boot" }
```

Response:
```json
{ "answer": "..." }
```

## Project Structure

```
jarvis/
├── backend/     Spring Boot 3 + Spring AI (Ollama)
└── frontend/    React + Vite + Tailwind CSS
```

## Roadmap

| Version | Feature |
|---------|---------|
| V1 | Simple chat (current) |
| V2 | Streaming responses |
| V3 | Conversation history |
| V4 | MySQL persistence |
| V5+ | PDF, RAG, voice, images |
