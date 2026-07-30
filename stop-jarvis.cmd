@echo off
REM Double-click to stop backend + frontend
cd /d "%~dp0"
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\stop-jarvis.ps1"
pause
