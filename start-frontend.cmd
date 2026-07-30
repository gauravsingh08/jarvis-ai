@echo off
REM Double-click to start frontend only (:5173)
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-frontend.ps1"
pause
