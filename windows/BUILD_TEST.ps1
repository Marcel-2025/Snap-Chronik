# Snap Chronik – TEST-Version (Setup + Portable) mit Schalter „Pro zum Testen freischalten“ in den Einstellungen.
# Nur zum Testen vor dem Store-Upload. Eigene App-ID (dev.flondy.snap.test), eigener Name „Snap Chronik TEST“,
# eigene Daten – überschreibt die normale Installation nicht. NIE in den Microsoft Store hochladen.
# Release/Store: BUILD_SETUP.bat bzw. BUILD_MSIX.bat (ohne Test-Schalter, per Selbsttest geprüft).
$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest
Push-Location $PSScriptRoot
try {
    $builder = Join-Path $PSScriptRoot 'node_modules\electron-builder\cli.js'
    if (-not (Test-Path -LiteralPath $builder -PathType Leaf)) {
        & npm.cmd ci
        if ($LASTEXITCODE -ne 0) { throw 'Abhaengigkeiten konnten nicht installiert werden.' }
    }
    & npm.cmd test
    if ($LASTEXITCODE -ne 0) { throw 'Tests fehlgeschlagen. Es wurde kein Test-Build erstellt.' }
    $buildArgs = @($builder, '--win', 'nsis', 'portable', '--publish', 'never', '--config', 'electron-builder.test.json')
    $electronDist = Join-Path $PSScriptRoot 'node_modules\electron\dist'
    if (Test-Path -LiteralPath (Join-Path $electronDist 'electron.exe')) { $buildArgs += "--config.electronDist=$electronDist" }
    & node.exe @buildArgs
    if ($LASTEXITCODE -ne 0) { throw 'Test-Build fehlgeschlagen.' }
    $version = (Get-Content -LiteralPath (Join-Path $PSScriptRoot 'package.json') -Raw | ConvertFrom-Json).version
    $artifacts = @("SnapChronik-TEST-Setup-$version.exe", "SnapChronik-TEST-Portable-$version.exe")
    foreach ($name in $artifacts) {
        $file = Join-Path $PSScriptRoot "release-test\$name"
        if (-not (Test-Path -LiteralPath $file -PathType Leaf) -or (Get-Item -LiteralPath $file).Length -eq 0) { throw "Build-Datei fehlt: $name" }
    }
    $destination = Join-Path (Split-Path $PSScriptRoot -Parent) 'Desktop App\TEST (nicht hochladen)'
    New-Item -ItemType Directory -Path $destination -Force | Out-Null
    foreach ($name in $artifacts) { Copy-Item -LiteralPath (Join-Path $PSScriptRoot "release-test\$name") -Destination (Join-Path $destination $name) -Force }
    Write-Host "Fertig: TEST-Setup und TEST-Portable $version liegen in 'Desktop App\TEST (nicht hochladen)'."
} catch {
    Write-Error $_ -ErrorAction Continue
    exit 1
} finally { Pop-Location }
