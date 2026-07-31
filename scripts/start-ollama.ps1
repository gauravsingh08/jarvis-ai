# Start Ollama for JARVIS (port 11434).
# Models stay on D:; default context is capped for 16GB RAM PCs.
# Usage: .\start-ollama.ps1 [-Force]

param(
    [switch]$Force
)

$ErrorActionPreference = "Continue"
$here = $PSScriptRoot
. (Join-Path $here "_jarvis-common.ps1")

$ollamaRoot = "D:\ProgramsOrToolsMemory\Ollama"
$ollamaExe = Join-Path $ollamaRoot "ollama.exe"
$ollamaApp = Join-Path $ollamaRoot "ollama app.exe"
$modelsDir = "D:\AI models"
# llama3.2 default num_ctx is 131072 (~15GB KV cache). Cap hard for this machine.
$defaultCtx = "4096"

if (-not (Test-Path $ollamaExe)) {
    Write-Host "ERROR: Ollama not found at $ollamaExe" -ForegroundColor Red
    exit 1
}

if (-not (Test-Path $modelsDir)) {
    New-Item -ItemType Directory -Force -Path $modelsDir | Out-Null
}

$env:Path = "$ollamaRoot;" + $env:Path
$env:OLLAMA_MODELS = $modelsDir
$env:OLLAMA_CONTEXT_LENGTH = $defaultCtx

Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  JARVIS - starting Ollama" -ForegroundColor Cyan
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "  Binary:  $ollamaRoot"
Write-Host "  Models:  $modelsDir"
Write-Host "  Context: $defaultCtx (OLLAMA_CONTEXT_LENGTH)"
Write-Host ""

if ((Test-PortListening -Port 11434) -and -not $Force) {
    Write-Host "Ollama already listening on http://127.0.0.1:11434" -ForegroundColor Green
    Write-Host "NOTE: Env changes (context length) only apply after a full restart." -ForegroundColor Yellow
    Write-Host "      Use: stop-ollama.cmd  then  start-ollama.cmd" -ForegroundColor Yellow
    Write-Host "      Or:  powershell -File scripts\start-ollama.ps1 -Force" -ForegroundColor Yellow
    try {
        $ver = Invoke-RestMethod "http://127.0.0.1:11434/api/version" -TimeoutSec 3
        Write-Host ("  Version: {0}" -f $ver.version) -ForegroundColor DarkGray
    } catch {}
    exit 0
}

if ($Force -and (Test-PortListening -Port 11434)) {
    Write-Host "Force restart: stopping existing Ollama..." -ForegroundColor Yellow
    & (Join-Path $here "stop-ollama.ps1")
    Start-Sleep -Seconds 2
}

# Prefer the tray app when present; otherwise run `ollama serve` in this window.
# Child process inherits OLLAMA_MODELS + OLLAMA_CONTEXT_LENGTH from this shell.
if (Test-Path $ollamaApp) {
    Write-Host "Starting Ollama app (new process)..." -ForegroundColor Cyan
    $psi = New-Object System.Diagnostics.ProcessStartInfo
    $psi.FileName = $ollamaApp
    $psi.WorkingDirectory = $ollamaRoot
    $psi.UseShellExecute = $false
    # Explicit env so tray app gets the cap even if UseShellExecute quirks apply later.
    $psi.EnvironmentVariables["OLLAMA_MODELS"] = $modelsDir
    $psi.EnvironmentVariables["OLLAMA_CONTEXT_LENGTH"] = $defaultCtx
    $psi.EnvironmentVariables["Path"] = "$ollamaRoot;" + [Environment]::GetEnvironmentVariable("Path", "Machine") + ";" + [Environment]::GetEnvironmentVariable("Path", "User")
    [System.Diagnostics.Process]::Start($psi) | Out-Null
} else {
    Write-Host "Starting ollama serve in this window..." -ForegroundColor Cyan
    Write-Host "Leave this window open. Ctrl+C to stop." -ForegroundColor DarkGray
    & $ollamaExe serve
    exit $LASTEXITCODE
}

$deadline = (Get-Date).AddSeconds(45)
while ((Get-Date) -lt $deadline) {
    if (Test-PortListening -Port 11434) {
        Write-Host "Ollama ready -> http://127.0.0.1:11434" -ForegroundColor Green
        Write-Host "Chat model: ollama pull llama3.2   (if not already installed)" -ForegroundColor DarkGray
        exit 0
    }
    Start-Sleep -Milliseconds 500
}

Write-Host "WARNING: Port 11434 not up yet. Check the Ollama tray icon / logs." -ForegroundColor Yellow
Write-Host "  Logs: $env:LOCALAPPDATA\Ollama\server.log" -ForegroundColor DarkGray
exit 1
