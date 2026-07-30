# Start JARVIS backend only (Spring Boot on :8080)

$here = $PSScriptRoot
. (Join-Path $here "_jarvis-common.ps1")
$root = Get-JarvisRoot -ScriptDir $here

Initialize-JarvisEnv -Root $root
Write-Host "JARVIS root: $root"
Write-JarvisHealth
Start-JarvisBackendWindow -Root $root
Write-Host "Backend window launched. Wait until you see Started JarvisApplication." -ForegroundColor Green