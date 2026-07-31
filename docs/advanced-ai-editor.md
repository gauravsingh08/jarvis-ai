# Advanced AI Editor

Independent multi-stage image editing module. **Does not use or modify** the SD 1.5 Quick Generator (`/api/images`, ComfyUI client, `ImageStudioPage`).

## Honest expectations (not marketing)

| Request | Primary models | Confidence |
|---------|----------------|------------|
| Remove watch / object / hat | MediaPipe/heuristic mask → **LaMa** | High when the mask covers the accessory |
| Replace background / beach | **BiRefNet** (fallback rembg) → compose | High for cutout; synthetic plate is a stand-in until img2img plates |
| Remove sunglasses | Face-mesh glasses mask → **SDXL Inpaint** → **CodeFormer/GFPGAN** | Medium–high: real generative fill, photo-dependent; not Adobe Firefly every time |
| Upscale / sharpen | **Real-ESRGAN** (Lanczos fallback) | High |

This stack is **not** OpenCV blur as the primary path, and **not** SD 1.5 as the generative inpaint path.

## Architecture

```text
UI (AdvancedAiEditorPage)
  → POST /api/advanced-editor/jobs
  → EditJobService (async)
  → IntentClassifier → PipelinePlanner
  → PipelineEngine (sequential stages)
  → StageExecutor → ModelAdapterRegistry → ModelAdapter
       ├─ WorkerModelAdapter → Python worker :8190
       └─ StubModelAdapter (fallback when worker offline)
```

Storage: `data/advanced-editor/jobs/{jobId}/` (`input.*`, `stages/`, `output.png`).

## D: layout (required)

All weights and caches live under `D:\ProgramsOrToolsMemory\advanced-editor-worker\` (never default `C:\Users\...\.cache`):

```text
D:\ProgramsOrToolsMemory\advanced-editor-worker\
  models\lama\
  models\sdxl-inpaint\
  models\birefnet\
  models\codeformer\
  models\realesrgan\
  cache\hf\  cache\torch\  cache\u2net\
  .venv\
  work\
```

First-run downloads are large (especially **SDXL Inpaint** ~6GB+). They go to `cache\hf` / `models\` on **D:** only when started via the scripts below.

## Config (`jarvis.advanced-editor`)

```yaml
jarvis:
  advanced-editor:
    storage-path: D:/Projects/gaurav/ai/jarvis/data/advanced-editor
    save-intermediates: true
    max-concurrent-jobs: 1
    stub-delay-ms: 400
    worker:
      enabled: true
      base-url: http://127.0.0.1:8190
      timeout-seconds: 86400   # SDXL on CPU can take many hours
```

## Start the Python worker

```powershell
# One-time / when deps missing:
powershell -ExecutionPolicy Bypass -File D:\ProgramsOrToolsMemory\advanced-editor-worker\install-deps.ps1

# Run worker:
powershell -ExecutionPolicy Bypass -File D:\Projects\gaurav\ai\jarvis\scripts\start-advanced-editor-worker.ps1
```

Health: `http://127.0.0.1:8190/health`

When the worker is down, adapters fall back to **stubs** (image copy) so the UI pipeline still runs end-to-end.

### Worker modelIds

| modelId | Use |
|---------|-----|
| `lama-inpaint` | Objects, watch, hat, people fills |
| `sdxl-inpaint` | Sunglasses / eyes / clothes / hair semantic fills |
| `birefnet-segment` | Subject cutout (fallback rembg) |
| `rembg` / `rembg-compose` | Classic cutout + background compose |
| `prompt-detect` | MediaPipe face mesh + accessory heuristics |
| `mask-refine` | Feather / expand mask |
| `codeformer` | Face restore (GFPGAN weights; unsharp fallback) |
| `realesrgan-x2` | Upscale (Lanczos fallback) |
| `sky-inpaint` | Sky / sunset composite |
| `simple-inpaint` | Emergency OpenCV fallback only |
| `color-grade` / `lighting-match` | Tone / lighting helpers |

## Intent → pipeline (routing)

| Prompt | Intent | Models |
|--------|--------|--------|
| Remove the sunglasses | REMOVE_SUNGLASSES | detect → mask_refine → **sdxl-inpaint** → **codeformer** |
| Remove the watch / hat / object | REMOVE_OBJECT / REMOVE_HAT | detect → mask_refine → **lama-inpaint** (+ codeformer for hat) |
| Replace background with a beach | REPLACE_BACKGROUND | **birefnet-segment** → compose → lighting |
| Turn this into sunset | CHANGE_SKY | birefnet → sky-inpaint → color-grade |
| Upscale this image | UPSCALE | **realesrgan-x2** |
| Enhance the face | FACE_ENHANCE | **codeformer** |

## Smoke checks

With worker running:

```powershell
# Health lists professional models
Invoke-RestMethod http://127.0.0.1:8190/health

# Optional: run D:\ProgramsOrToolsMemory\advanced-editor-worker\smoke_test.py
# (sunglasses mask detect, lama path dry-run if weights present, birefnet cutout)
```

Then in the UI (`/advanced-editor`): sunglasses photo, watch-like object, beach background.

## UI

Nav: **AI Image Studio** → Quick Generator (SD 1.5, unchanged) · **Advanced AI Editor** (`/advanced-editor`).

## Explicit non-goals

- Claiming 100% Photoshop Generative Fill parity
- FLUX Fill on this laptop in v1
- Touching Quick Generator / ComfyUI SD 1.5 product path
