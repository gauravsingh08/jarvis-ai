@echo off
title JARVIS - ComfyUI (Image Studio)
REM Start ComfyUI for Image Studio (port 8188). Models stay on D:.
REM This window shows ComfyUI logs + sampling progress. Keep it open.
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-comfyui.ps1"
echo.
pause
