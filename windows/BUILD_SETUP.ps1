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
    if ($LASTEXITCODE -ne 0) { throw 'Tests fehlgeschlagen. Es wurden keine neuen Builds erstellt oder kopiert.' }
    $buildArgs = @($builder, '--win', 'nsis', 'portable', '--publish', 'never')
    $electronDist = Join-Path $PSScriptRoot 'node_modules\electron\dist'
    if (Test-Path -LiteralPath (Join-Path $electronDist 'electron.exe')) { $buildArgs += "--config.electronDist=$electronDist" }
    & node.exe @buildArgs
    if ($LASTEXITCODE -ne 0) { throw 'Build fehlgeschlagen. Vorhandene aeltere Exe-Dateien werden nicht als neuer Build kopiert.' }
    $version = (Get-Content -LiteralPath (Join-Path $PSScriptRoot 'package.json') -Raw | ConvertFrom-Json).version
    $artifacts = @("SnapChronik-Setup-$version.exe", "SnapChronik-Portable-$version.exe")
    foreach ($name in $artifacts) {
        $file = Join-Path $PSScriptRoot "release\$name"
        if (-not (Test-Path -LiteralPath $file -PathType Leaf) -or (Get-Item -LiteralPath $file).Length -eq 0) { throw "Build-Datei fehlt: $name" }
    }
    $destination = Join-Path (Split-Path $PSScriptRoot -Parent) 'Desktop App'
    New-Item -ItemType Directory -Path $destination -Force | Out-Null
    foreach ($name in $artifacts) { Copy-Item -LiteralPath (Join-Path $PSScriptRoot "release\$name") -Destination (Join-Path $destination $name) -Force }
    Write-Host "Fertig: Installer und Portable $version liegen in Desktop App."
} catch {
    Write-Error $_ -ErrorAction Continue
    exit 1
} finally { Pop-Location }
