@echo off
REM Double-click to stop Ollama (kills port 11434 + ollama processes)
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\stop-ollama.ps1"
pause
