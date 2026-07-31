# Stop JARVIS backend (:8080) and frontend (:5173)

$here = $PSScriptRoot
. (Join-Path $here "_jarvis-common.ps1")

Write-Host "Stopping JARVIS..." -ForegroundColor Cyan
Stop-PortProcess -Port 8080 -Label "backend"
Stop-PortProcess -Port 5173 -Label "frontend"
Start-Sleep -Seconds 1
Write-JarvisHealth
Write-Host "Done. (Ollama / MySQL / Postgres left running. Use stop-ollama.cmd to stop Ollama.)" -ForegroundColor Green