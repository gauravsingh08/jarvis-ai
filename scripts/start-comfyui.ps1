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
  Write-Host "Create with Python 3.12:"
  Write-Host "  cd $comfyRoot"
  Write-Host "  py -3.12 -m venv .venv"
  Write-Host "  .\.venv\Scripts\pip install -r requirements.txt"
  exit 1
}

$sd15 = Join-Path $comfyRoot "models\checkpoints\v1-5-pruned-emaonly.safetensors"
$flux = Join-Path $comfyRoot "models\checkpoints\flux1-schnell-fp8.safetensors"
if (Test-Path $sd15) {
  Write-Host "Checkpoint OK: v1-5-pruned-emaonly.safetensors (CPU default)" -ForegroundColor Green
} elseif (Test-Path $flux) {
  Write-Host "Found FLUX checkpoint (needs GPU for reliable runs)." -ForegroundColor Yellow
} else {
  Write-Host "WARNING: No diffusion checkpoint found under models\checkpoints\" -ForegroundColor Yellow
}

# If something is already listening on 8188, do not start a second copy
try {
  $existing = Get-NetTCPConnection -LocalPort 8188 -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
  if ($existing) {
    Write-Host "ComfyUI already running on http://127.0.0.1:8188 (PID $($existing.OwningProcess))" -ForegroundColor Green
    exit 0
  }
} catch {}

# Detect CUDA; fall back to --cpu for this machine's CPU torch build
$argsList = @("main.py", "--listen", "127.0.0.1", "--port", "8188")
$cudaCheck = & $py -c 'import torch; print(torch.cuda.is_available())' 2>$null
if ("$cudaCheck".Trim() -ne "True") {
  Write-Host "CUDA not available - starting ComfyUI with --cpu" -ForegroundColor Yellow
  $argsList += "--cpu"
} else {
  Write-Host "CUDA available - starting ComfyUI with GPU" -ForegroundColor Green
}

Write-Host "Starting ComfyUI at http://127.0.0.1:8188 ..." -ForegroundColor Cyan
Write-Host "Keep this window open while using Image Studio." -ForegroundColor DarkGray
Set-Location $comfyRoot
& $py @argsList
$exitCode = $LASTEXITCODE
Write-Host ""
Write-Host "ComfyUI exited with code $exitCode" -ForegroundColor Yellow
exit $exitCode