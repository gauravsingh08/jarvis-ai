@echo off
REM Double-click to start JARVIS (backend + frontend)
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-jarvis.ps1"
pause
