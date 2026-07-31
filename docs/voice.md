# Voice (STT / TTS / Voice↔Voice)

Local speech tab for JARVIS. **Does not use** the Advanced Editor / SDXL path.

## Models

| Mode | Model / engine | Notes |
|------|----------------|-------|
| Speech → Text | **faster-whisper `tiny`** (CPU int8) | Low RAM; caches on D: |
| Text → Speech | **pyttsx3** (Windows SAPI voices) | No large download |
| Voice ↔ Voice | STT → **Chat (Ollama)** → TTS | Needs Ollama (`start-ollama.cmd`) + voice worker |

## Start

```powershell
# First run installs deps + downloads Whisper tiny onto D:
powershell -ExecutionPolicy Bypass -File D:\ProgramsOrToolsMemory\jarvis-voice-worker\install-deps.ps1

# Worker on :8191
D:\Projects\gaurav\ai\jarvis\start-voice-worker.cmd
```

Also keep backend (`:8080`) and frontend running. Restart backend after pulling this feature so `/api/voice/**` is registered.

Voice↔Voice also needs **Ollama** with a capped context (16GB PCs):

```text
start-ollama.cmd
stop-ollama.cmd
```

If chat returns 500 / “AI unavailable”, Ollama may be trying the default **131k** context (~15GB). Restart via `start-ollama.cmd` (sets `OLLAMA_CONTEXT_LENGTH=4096`).

Health: `http://127.0.0.1:8191/health`

## API

| Method | Path | Purpose |
|--------|------|---------|
| GET | `/api/voice/status` | Worker readiness |
| GET | `/api/voice/voices` | TTS voice list |
| POST | `/api/voice/stt` | multipart `audio` → transcript |
| POST | `/api/voice/tts` | JSON `{ text, rate?, voice? }` → WAV |
| POST | `/api/voice/talk` | multipart audio → transcript + chat answer + base64 WAV |

## Layout (D:)

```text
D:\ProgramsOrToolsMemory\jarvis-voice-worker\
  .venv\
  cache\whisper\
  cache\hf\
  work\
```

Storage for uploads/TTS clips: `D:/Projects/gaurav/ai/jarvis/data/voice`

## UI

Nav **Voice** → `/voice` with three modes: Speech→Text, Text→Speech, Voice↔Voice.
