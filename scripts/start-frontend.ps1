# Start JARVIS frontend only (Vite on :5173)

$here = $PSScriptRoot
. (Join-Path $here "_jarvis-common.ps1")
$root = Get-JarvisRoot -ScriptDir $here

Initialize-JarvisEnv -Root $root
Write-Host "JARVIS root: $root"
Write-JarvisHealth
Start-JarvisFrontendWindow -Root $root
Write-Host "Frontend window launched. Open http://localhost:5173 when ready." -ForegroundColor Green