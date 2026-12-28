$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
Push-Location $PSScriptRoot
try {
    & .\gradlew.bat layoutCheck assembleDebug
    if ($LASTEXITCODE -ne 0) { throw 'Pruefung oder Build fehlgeschlagen. Es wird keine APK kopiert.' }
    $config = Get-Content -LiteralPath (Join-Path $PSScriptRoot 'app\build.gradle.kts') -Raw
    $version = [regex]::Match($config, 'versionName\s*=\s*"([^"]+)"').Groups[1].Value
    $code = [regex]::Match($config, 'versionCode\s*=\s*(\d+)').Groups[1].Value
    if (-not $version -or -not $code) { throw 'Version konnte nicht gelesen werden.' }
    $apk = Join-Path $PSScriptRoot 'app\build\outputs\apk\debug\app-debug.apk'
    if (-not (Test-Path -LiteralPath $apk -PathType Leaf) -or (Get-Item -LiteralPath $apk).Length -eq 0) { throw 'Debug-APK fehlt.' }
    $destination = Join-Path (Split-Path $PSScriptRoot -Parent) "Release Builds\V$version"
    New-Item -ItemType Directory -Path $destination -Force | Out-Null
    $name = "SnapChronik-$version-vc$code-debug.apk"
    Copy-Item -LiteralPath $apk -Destination (Join-Path $destination $name) -Force
    $layout = Join-Path $PSScriptRoot 'app\build\layoutcheck'
    $regression = Join-Path $PSScriptRoot 'app\build\viewer-regression'
    foreach ($folder in @($layout, $regression)) {
        if (Test-Path -LiteralPath $folder -PathType Container) { Copy-Item -LiteralPath $folder -Destination $destination -Recurse -Force }
    }
    Write-Host "Fertig: $name und Pruefergebnisse liegen in Release Builds\V$version."
} catch {
    Write-Error $_ -ErrorAction Continue
    exit 1
} finally { Pop-Location }
