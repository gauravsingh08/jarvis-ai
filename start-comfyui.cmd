@echo off
REM Start ComfyUI for Image Studio (port 8188). Models stay on D:.
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-comfyui.ps1"
pause
