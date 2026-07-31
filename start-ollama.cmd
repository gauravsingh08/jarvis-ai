@echo off
REM Double-click to start Ollama (:11434) with D: models + capped context
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-ollama.ps1"
pause
