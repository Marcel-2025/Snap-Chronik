@echo off
REM TEST-Version mit Pro-Schalter (nicht fuer den Store). Release: BUILD_SETUP.bat / BUILD_MSIX.bat
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0BUILD_TEST.ps1"
set "build_result=%errorlevel%"
if /I not "%~1"=="--no-pause" pause
exit /b %build_result%
