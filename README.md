# JARVIS AI — Version 1

A local ChatGPT-like app: **React** → **Spring Boot** → **Ollama** → **Llama 3**.

## Prerequisites

- Java 21
- Node.js 18+
- Ollama with `llama3.2` model

## Quick start (after reboot)

From the project root `D:\Projects\gaurav\ai\jarvis`, **double-click**:

| File | What it does |
|------|----------------|
| `start-jarvis.cmd` | Starts **backend + frontend** (two windows) |
| `start-backend.cmd` | Backend only (`http://localhost:8080`) |
| `start-frontend.cmd` | Frontend only (`http://localhost:5173`) |
| `start-ollama.cmd` | Ollama chat/vision (`http://127.0.0.1:11434`) — D: models, ctx 4096 |
| `stop-ollama.cmd` | Stops Ollama (kills port `11434`) |
| `start-comfyui.cmd` | ComfyUI for Image Studio (`http://127.0.0.1:8188`) |
| `stop-comfyui.cmd` | Stops ComfyUI (kills port `8188`) |
| `stop-jarvis.cmd` | Stops backend + frontend |

Also keep running:

- **Ollama** — `start-ollama.cmd` (port `11434`; needed for Chat / Voice↔Voice)
- **MySQL** (chat history) — port `3306`
- **PostgreSQL** (knowledge / RAG) — port `5432`

Image Studio also needs ComfyUI: `scripts\start-comfyui.ps1`.

### Manual setup (first time)

```powershell
ollama pull llama3.2
ollama pull nomic-embed-text
```

> The backend does not auto-pull models on startup.

### Open on your phone (same Wi‑Fi)

1. Start backend + frontend (`start-jarvis.cmd`).
2. On the PC, note your LAN IP (frontend window prints `Phone: http://192.168.x.x:5173`).
3. On the phone browser, open that URL — **not** `localhost`.
4. If it fails to load, allow Windows Firewall inbound TCP **5173** and **8080** (Private network).

The UI talks to the API on the same host at port `8080` automatically.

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
