@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion
title Snap Chronik 1.4.0 - signiertes AAB bauen
cd /d "%~dp0"
rem Snap Chronik Android 1.4.0 (versionCode 9). Baut bundleRelease + assembleRelease.
rem Vorher laeuft automatisch der Layout-Check (7 Geraete, 8 Sprachen) - er wird nie uebersprungen.
rem Signatur nur ueber eine vorhandene keystore.properties (Projektordner oder ..\Signing). Inhalt wird nicht angezeigt.
set "KP="
if exist "keystore.properties" set "KP=%CD%\keystore.properties"
if not defined KP if exist "..\Signing\keystore.properties" set "KP=%~dp0..\Signing\keystore.properties"
if not defined KP (
  echo FEHLER: keystore.properties fehlt> build_release.status
  echo keystore.properties nicht gefunden - das AAB waere unsigniert. Abbruch.
  timeout /t 10
  goto :eof
)
rem JDK 21 aus der Zentralen Chronik zuerst, sonst Suche nach JDK 21/17
set "JH="
set "JDK21=C:\Users\singl\Desktop\Google Play Console\Zentrale Chronik Entwickler Verlauf\_Werkzeuge\JDK\jdk-21.0.5+11"
if exist "%JDK21%\bin\javac.exe" set "JH=%JDK21%"
if defined JH goto :jdk_ok
> jdk_suche.txt echo JDK-Suche %DATE% %TIME%
for /d %%D in ("%USERPROFILE%\.jdks\*" "%ProgramFiles%\Eclipse Adoptium\*" "%ProgramFiles%\Java\*" "%ProgramFiles%\Microsoft\jdk-*" "%ProgramFiles%\Zulu\*" "%ProgramFiles%\Amazon Corretto\*" "%LOCALAPPDATA%\Programs\Eclipse Adoptium\*" "%ProgramFiles%\Android\Android Studio\jbr") do (
  if exist "%%~D\bin\javac.exe" (
    for /f "tokens=3" %%V in ('"%%~D\bin\java.exe" -version 2^>^&1 ^| findstr /i "version"') do (
      >> jdk_suche.txt echo %%~D = %%V
      set "VV=%%~V"
      if "!VV:~0,3!"=="21." if not defined JH set "JH=%%~D"
      if "!VV:~0,3!"=="17." if not defined JH set "JH=%%~D"
    )
  )
)
if not defined JH (
  echo KEIN_JDK> build_release.status
  echo Kein JDK 17/21 gefunden - siehe jdk_suche.txt
  timeout /t 10
  goto :eof
)
:jdk_ok
set "JAVA_HOME=%JH%"
if not defined ANDROID_HOME set "ANDROID_HOME=%LOCALAPPDATA%\Android\Sdk"
if not exist "local.properties" > local.properties echo sdk.dir=%ANDROID_HOME:\=/%
echo Baue signiertes AAB + APK mit %JH% ... (Log: build_release.log)
call gradlew.bat :app:bundleRelease :app:assembleRelease --no-daemon "-Dorg.gradle.jvmargs=-Xmx3g" "-PkeystoreProps=%KP%" > build_release.log 2>&1
if errorlevel 1 (
  echo FEHLER: Build oder Layout-Check> build_release.status
  echo FEHLGESCHLAGEN - siehe build_release.log und app\build\layoutcheck\bericht.md
  goto :ende
)
set "ZIEL=..\Release Builds\V1.4.0"
if not exist "%ZIEL%" mkdir "%ZIEL%"
copy /y "app\build\outputs\bundle\release\app-release.aab" "%ZIEL%\SnapChronik-1.4.0-code9-release.aab" >nul
if errorlevel 1 (
  echo FEHLER: AAB nicht gefunden> build_release.status
  goto :ende
)
copy /y "app\build\outputs\apk\release\app-release.apk" "%ZIEL%\SnapChronik-1.4.0-code9-release.apk" >nul
echo OK - mit Layout-Check> build_release.status
echo Fertig: %ZIEL%\SnapChronik-1.4.0-code9-release.aab
:ende
timeout /t 8
