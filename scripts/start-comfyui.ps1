# Start ComfyUI for JARVIS Image Studio (port 8188)
$comfyRoot = "D:\ProgramsOrToolsMemory\ComfyUI"
if (-not (Test-Path $comfyRoot)) {
  Write-Error "ComfyUI not found at $comfyRoot. Clone it first (see docs/phase9-multimodal.md)."
  exit 1
}
$py = Join-Path $comfyRoot ".venv\Scripts\python.exe"
if (-not (Test-Path $py)) {
  Write-Error "ComfyUI venv missing. Create with Python 3.12: python -m venv .venv && .\.venv\Scripts\pip install -r requirements.txt"
  exit 1
}
$ckpt = Join-Path $comfyRoot "models\checkpoints\flux1-schnell-fp8.safetensors"
if (-not (Test-Path $ckpt)) {
  Write-Warning "FLUX checkpoint not found at $ckpt — generations will fail until it is downloaded."
}

# Detect CUDA; fall back to --cpu so ComfyUI can boot without a GPU torch build
$argsList = @("main.py", "--listen", "127.0.0.1", "--port", "8188")
$cudaCheck = & $py -c "import torch; print(torch.cuda.is_available())" 2>$null
if ($cudaCheck -ne "True") {
  Write-Host "CUDA not available in this torch install — starting ComfyUI with --cpu"
  $argsList += "--cpu"
}

Write-Host "Starting ComfyUI at http://127.0.0.1:8188 ..."
Set-Location $comfyRoot
& $py @argsList
