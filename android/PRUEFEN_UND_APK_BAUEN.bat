@echo off
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0BUILD_ANDROID.ps1"
set "build_result=%errorlevel%"
if /I not "%~1"=="--no-pause" pause
exit /b %build_result%
