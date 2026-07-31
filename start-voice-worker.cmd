@echo off
title JARVIS - Voice Worker (STT/TTS)
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-voice-worker.ps1"
echo.
pause
