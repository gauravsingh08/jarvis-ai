@echo off
REM Double-click to stop ComfyUI (kills port 8188)
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\stop-comfyui.ps1"
pause