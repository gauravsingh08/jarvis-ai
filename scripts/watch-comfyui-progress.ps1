# Live ComfyUI sampling progress in this console (does not start ComfyUI itself).
$ErrorActionPreference = "Stop"
$comfyRoot = "D:\ProgramsOrToolsMemory\ComfyUI"
$py = Join-Path $comfyRoot ".venv\Scripts\python.exe"
$script = Join-Path $PSScriptRoot "watch_comfyui_progress.py"
$base = if ($env:COMFYUI_BASE_URL) { $env:COMFYUI_BASE_URL } else { "http://127.0.0.1:8188" }

if (-not (Test-Path $py)) {
  Write-Host "ERROR: ComfyUI venv not found at $py" -ForegroundColor Red
  exit 1
}
if (-not (Test-Path $script)) {
  Write-Host "ERROR: Missing $script" -ForegroundColor Red
  exit 1
}

try {
  $listening = Get-NetTCPConnection -LocalPort 8188 -State Listen -ErrorAction SilentlyContinue | Select-Object -First 1
} catch {
  $listening = $null
}
if (-not $listening) {
  Write-Host "ComfyUI is not running on port 8188." -ForegroundColor Yellow
  Write-Host "Start it first:  start-comfyui.cmd" -ForegroundColor Yellow
  exit 1
}

Write-Host "ComfyUI is up. Opening progress monitor..." -ForegroundColor Green
& $py $script --base $base
exit $LASTEXITCODE
