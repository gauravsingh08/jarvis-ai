# Stop ComfyUI by killing whatever is listening on port 8188

$here = $PSScriptRoot
. (Join-Path $here "_jarvis-common.ps1")

Write-Host "Stopping ComfyUI (port 8188)..." -ForegroundColor Cyan

if (-not (Test-PortListening -Port 8188)) {
  Write-Host "Nothing is listening on port 8188 - ComfyUI is already stopped." -ForegroundColor Green
  exit 0
}

Stop-PortProcess -Port 8188 -Label "ComfyUI"
Start-Sleep -Seconds 1

if (Test-PortListening -Port 8188) {
  Write-Host "WARNING: Port 8188 is still in use. Try closing the ComfyUI window manually." -ForegroundColor Yellow
  exit 1
}

Write-Host "ComfyUI stopped." -ForegroundColor Green