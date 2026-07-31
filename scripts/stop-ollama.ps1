# Stop Ollama (port 11434 + ollama processes).

$ErrorActionPreference = "Continue"
$here = $PSScriptRoot
. (Join-Path $here "_jarvis-common.ps1")

Write-Host "Stopping Ollama..." -ForegroundColor Cyan

if (Test-PortListening -Port 11434) {
    Stop-PortProcess -Port 11434 -Label "Ollama"
}

# Tray app / helper processes may not own the listen socket after kill.
$names = @("ollama app", "ollama")
foreach ($name in $names) {
    Get-Process -Name $name -ErrorAction SilentlyContinue | ForEach-Object {
        Write-Host ("Stopping {0} (PID {1})..." -f $_.ProcessName, $_.Id)
        Stop-Process -Id $_.Id -Force -ErrorAction SilentlyContinue
    }
}

Start-Sleep -Seconds 1

if (Test-PortListening -Port 11434) {
    Write-Host "WARNING: Port 11434 still in use. Close Ollama from the tray and retry." -ForegroundColor Yellow
    exit 1
}

Write-Host "Ollama stopped." -ForegroundColor Green
