@echo off
REM Snap Chronik - Microsoft-Store-Paket (MSIX) unter Windows bauen.
REM Identitaet aus Partner Center: FlondyDev.MemoChronik / CN=AA8187E4-77C4-4C48-A130-3B0717F7179E / Store-ID 9P41QXND4DGM
REM Braucht store\MCStore.exe (Store-Helfer fuer Kaeufe, wird als resources\store\MCStore.exe mitgenommen).
cd /d "%~dp0"
set "build_result=0"
if not exist node_modules call npm ci
if errorlevel 1 goto failed
call npm run build:msix
if errorlevel 1 goto failed
echo.
echo MSIX-Paket wurde lokal erstellt und der Manifest-Payload-Pfad stimmt.
goto finished

:failed
set "build_result=%errorlevel%"
if "%build_result%"=="0" set "build_result=1"
echo.
echo MSIX-Build oder Layout-Validierung fehlgeschlagen.

:finished
if /I not "%~1"=="--no-pause" pause
exit /b %build_result%
