# Phase 9 — Multimodal (Vision + Image Studio)

JARVIS remains fully local. Phase 9 adds vision Q&A, OCR, text-to-image, and prompt-based edits without changing Chat / Knowledge / RAG APIs.

## Why separate models?

| Capability | Model family | Why it is separate |
|---|---|---|
| **Chat** | Text LLMs (e.g. `llama3.2`) | Optimized for next-token language; most are **text-only** and cannot attend to pixels. |
| **Embeddings** | Embedding models (e.g. `nomic-embed-text`) | Map text into a dense vector space for similarity / RAG. They do **not** generate fluent answers or pixels. |
| **Vision** | VLMs (e.g. `qwen2.5-vl`, `llava`) | Encode image patches (or grid tokens) jointly with text. They answer questions about pictures. |
| **Image generation** | Diffusion / rectified-flow generators (e.g. **FLUX.1 Schnell**) | Start from noise and iteratively denoise toward an image conditioned on a text embedding. Different objective from chat. |

### Vision models vs text-only LLMs

Text-only LLMs consume token IDs. Vision-language models add an **image encoder** (often a ViT) that produces visual tokens; a projector maps those into the LLM’s embedding space so the same decoder can reason over “what’s in the picture” and text together. That’s why you must `ollama pull qwen2.5-vl` (or `llava`) — installing only `llama3.2` is not enough for Vision.

### How image generation works (diffusion, high level)

1. Noise is sampled in latent space.  
2. A network predicts noise (or velocity) conditioned on a text embedding (CLIP/T5).  
3. Over **steps**, noise is removed → structure appears.  
4. A VAE decodes latents to RGB pixels.  

**CFG scale** steers how strongly the prompt is followed. **Seed** makes runs reproducible. **FLUX.1 Schnell** is a fast few-step variant (hence low default steps).

## Setup checklist (Windows)

### 1) Vision / OCR (required)

```powershell
ollama pull qwen2.5vl
# smaller / faster:
# ollama pull qwen2.5vl:3b
# alternative:
# ollama pull llava
```

> Note: the Ollama library name is **`qwen2.5vl`** (no hyphen between 2.5 and vl). `qwen2.5-vl` will 404.

Then open **Vision** and click **Refresh status**. `GET /api/vision/status` must show `"ready": true` and only **installed** models (no fake defaults).

Config:

- `jarvis.vision.default-model` (env `JARVIS_VISION_MODEL`) — preference only; UI lists installed VLMs
- OCR uses the same vision model with an extraction prompt (no Tesseract required)

### 2) Image Studio — ComfyUI + SD 1.5 (required locally)

Placeholder painting is **disabled** when `jarvis.image.require-provider: true` (default). Studio will refuse generate/edit until ComfyUI is up.

**This machine (GeForce 940MX, ~2 GB VRAM, Maxwell):** stay on **SD 1.5** with `--lowvram`. Do **not** switch to FLUX — it will not fit reliably in 2 GB.

- Checkpoint: `v1-5-pruned-emaonly.safetensors`
- Config: `jarvis.image.comfyui.checkpoint: v1-5-pruned-emaonly.safetensors`
- Start flags: `.\scripts\start-comfyui.ps1` uses `--lowvram --disable-cuda-malloc` when CUDA is available (Maxwell needs the malloc flag); use `--novram` if you still OOM. Falls back to `--cpu` when CUDA is unavailable.

CUDA torch note (940MX / driver ~472): use **Python 3.10** + a **cu118** wheel that still runs on Maxwell (verified: `torch==2.4.1+cu118`). After `pip install -r requirements.txt`, re-pin CUDA torch if pip replaced it with a CPU build. CPU backup venv (if present): `D:\ProgramsOrToolsMemory\ComfyUI\.venv-cpu`.

```powershell
# Clone (example path)
git clone https://github.com/comfyanonymous/ComfyUI.git D:\ProgramsOrToolsMemory\ComfyUI
cd D:\ProgramsOrToolsMemory\ComfyUI
# GPU/Maxwell: Python 3.10. CPU-only hosts can use 3.12.
py -3.10 -m venv .venv
.\.venv\Scripts\Activate.ps1
pip install torch==2.4.1+cu118 torchvision==0.19.1+cu118 torchaudio==2.4.1+cu118 --index-url https://download.pytorch.org/whl/cu118
pip install -r requirements.txt
# If torch became a CPU wheel, reinstall the cu118 lines above.

# SD 1.5 checkpoint into models\checkpoints\
# (FLUX is optional on larger GPUs only)

# From the JARVIS repo:
#   .\scripts\start-comfyui.ps1
```

> Tip: `.\scripts\start-comfyui.ps1` auto-adds `--lowvram --disable-cuda-malloc` when `torch.cuda.is_available()`, else `--cpu`.

JARVIS config (`application.yml`):

```yaml
jarvis.image.provider: comfyui
jarvis.image.require-provider: true
jarvis.image.comfyui.base-url: http://127.0.0.1:8188
jarvis.image.comfyui.workflow: checkpoint
# ~2 GB / CPU: v1-5-pruned-emaonly.safetensors (not FLUX on this GPU)
jarvis.image.comfyui.checkpoint: v1-5-pruned-emaonly.safetensors
```

Smoke check:

```powershell
.\scripts\check-phase9-runtimes.ps1
```

`GET /api/images/status` should show `"comfyuiAvailable": true` and `"activeProvider": "comfyui"`.

## Architecture

| Layer | Types |
|---|---|
| Controllers | `VisionController`, `ImageGenerationController` |
| Services | `VisionService`, `OcrService`, `ImageGenerationService`, `PromptTemplateService` |
| SPI | `ImageModelClient` → `ComfyUiImageModelClient`, `PlaceholderImageModelClient` |

### APIs

- `GET /api/vision/models` — installed vision models only
- `GET /api/vision/status` — `{ models, recommended, ready, setupHint }`
- `POST /api/vision/ocr` (multipart)
- `POST /api/vision/chat/stream` (multipart SSE: `token`, `meta`)
- `GET /api/images/status|templates|history`
- `POST /api/images/generate`
- `POST /api/images/edit` (multipart)
- `GET|DELETE /api/images/{id}`

## UI

- `/vision` — drag-drop images, OCR panel, streaming answers, setup banner when no VLM
- `/image-studio` — templates, generate/edit, gallery, developer panel, ComfyUI offline banner

Existing Chat / Knowledge pages are unchanged.
