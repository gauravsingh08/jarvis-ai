# Start JARVIS app (backend + frontend)
# Usage: double-click start-jarvis.cmd

$here = $PSScriptRoot
. (Join-Path $here "_jarvis-common.ps1")
$root = Get-JarvisRoot -ScriptDir $here

Initialize-JarvisEnv -Root $root
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  JARVIS - starting backend + frontend" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "Root: $root"
Write-JarvisHealth

if (-not (Test-PortListening -Port 11434)) {
    Write-Host "WARNING: Ollama is not listening on 11434. Run start-ollama.cmd first (Chat/Voice need it)." -ForegroundColor Yellow
}
if (-not (Test-PortListening -Port 3306)) {
    Write-Host "WARNING: MySQL is not on 3306. Chat history may fail." -ForegroundColor Yellow
}
if (-not (Test-PortListening -Port 5432)) {
    Write-Host "WARNING: PostgreSQL is not on 5432. Knowledge / RAG may fail." -ForegroundColor Yellow
}

Start-JarvisBackendWindow -Root $root
Start-Sleep -Seconds 2
Start-JarvisFrontendWindow -Root $root

Write-Host ""
Write-Host "Opened separate windows for backend and frontend." -ForegroundColor Green
Write-Host "  UI:  http://localhost:5173" -ForegroundColor Green
Write-Host "  API: http://localhost:8080" -ForegroundColor Green
Write-Host ""
Write-Host "Wait for backend log: Started JarvisApplication" -ForegroundColor DarkGray
Write-Host "To stop later: double-click stop-jarvis.cmd" -ForegroundColor DarkGray