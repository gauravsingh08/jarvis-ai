# Start ComfyUI for JARVIS Image Studio (port 8188)
# Models and ComfyUI live on D: only.

$ErrorActionPreference = "Continue"
$comfyRoot = "D:\ProgramsOrToolsMemory\ComfyUI"

if (-not (Test-Path (Join-Path $comfyRoot "main.py"))) {
  Write-Host "ERROR: ComfyUI not found at $comfyRoot" -ForegroundColor Red
  Write-Host "Clone it first (see docs/phase9-multimodal.md)."
  exit 1
}

$py = Join-Path $comfyRoot ".venv\Scripts\python.exe"
if (-not (Test-Path $py)) {
  Write-Host "ERROR: ComfyUI venv missing at $py" -ForegroundColor Red
  Write-Host "Create with Python 3.10 (GPU/Maxwell) or 3.12 (CPU):"
  Write-Host "  cd $comfyRoot"
  Write-Host "  py -3.10 -m venv .venv"
  Write-Host "  .\.venv\Scripts\pip install torch torchvision torchaudio --index-url https://download.pytorch.org/whl/cu118"
  Write-Host "  .\.venv\Scripts\pip install -r requirements.txt"
  Write-Host "  (re-pin CUDA torch afterward if pip upgraded to a CPU wheel)"
  exit 1
}

$sd15 = Join-Path $comfyRoot "models\checkpoints\v1-5-pruned-emaonly.safetensors"
$flux = Join-Path $comfyRoot "models\checkpoints\flux1-schnell-fp8.safetensors"
if (Test-Path $sd15) {
  Write-Host "Checkpoint OK: v1-5-pruned-emaonly.safetensors (SD 1.5; use for ~2 GB VRAM)" -ForegroundColor Green
} elseif (Test-Path $flux) {
  Write-Host "Found FLUX checkpoint (needs more VRAM than a 2 GB card; prefer SD 1.5 here)." -ForegroundColor Yellow
} else {
  Write-Host "WARNING: No diffusion checkpoint found under models\checkpoints\" -ForegroundColor Yellow
}

# If something is already listening on 8188, do not start a second copy —
# attach a live progress monitor in this window instead.
try {
  $existing = Get-NetTCPConnection -LocalPort 8188 -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
  if ($existing) {
    Write-Host "ComfyUI already running on http://127.0.0.1:8188 (PID $($existing.OwningProcess))" -ForegroundColor Green
    Write-Host "Opening live image progress in this window (Ctrl+C to stop monitor only)..." -ForegroundColor Cyan
    & (Join-Path $PSScriptRoot "watch-comfyui-progress.ps1")
    exit $LASTEXITCODE
  }
} catch {}

# Detect CUDA; --lowvram for small GPUs, --cpu when no CUDA. If GPU OOM, restart with --novram.
$argsList = @("main.py", "--listen", "127.0.0.1", "--port", "8188")
$cudaCheck = & $py -c 'import torch; print("True" if torch.cuda.is_available() else "False")' 2>$null | Select-Object -Last 1
if ("$cudaCheck".Trim() -eq "True") {
  $gpuName = & $py -c 'import torch; print(torch.cuda.get_device_name(0) if torch.cuda.is_available() else "GPU")' 2>$null | Select-Object -Last 1
  Write-Host "CUDA available ($($gpuName.Trim())) - starting ComfyUI with --lowvram --disable-cuda-malloc" -ForegroundColor Green
  Write-Host "If you hit CUDA OOM, stop and restart with --novram instead of --lowvram." -ForegroundColor DarkGray
  $argsList += @("--lowvram", "--disable-cuda-malloc")
} else {
  Write-Host "CUDA not available - starting ComfyUI with --cpu" -ForegroundColor Yellow
  $argsList += "--cpu"
}

Write-Host "Starting ComfyUI at http://127.0.0.1:8188 ..." -ForegroundColor Cyan
Write-Host "Keep this window open while using Image Studio." -ForegroundColor DarkGray
Set-Location $comfyRoot
& $py @argsList
$exitCode = $LASTEXITCODE
Write-Host ""
Write-Host "ComfyUI exited with code $exitCode" -ForegroundColor Yellow
exit $exitCode
