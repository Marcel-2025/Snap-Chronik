@echo off
REM Tests, Installer und Portable; bei Fehlern keine alten Builds kopieren.
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0BUILD_SETUP.ps1"
set "build_result=%errorlevel%"
if /I not "%~1"=="--no-pause" pause
exit /b %build_result%
