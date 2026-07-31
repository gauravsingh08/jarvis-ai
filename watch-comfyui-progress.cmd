@echo off
title JARVIS - ComfyUI image progress
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\watch-comfyui-progress.ps1"
echo.
pause
