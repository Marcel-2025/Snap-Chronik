param(
    [string]$PackagePath
)

$ErrorActionPreference = 'Stop'
Set-StrictMode -Version Latest

$projectRoot = Split-Path $PSScriptRoot -Parent
if ([string]::IsNullOrWhiteSpace($PackagePath)) {
    $version = (Get-Content -LiteralPath (Join-Path $projectRoot 'package.json') -Raw | ConvertFrom-Json).version
    $PackagePath = Join-Path $projectRoot "release-msix\SnapChronik-$version-MicrosoftStore.appx"
} elseif (-not [IO.Path]::IsPathRooted($PackagePath)) {
    $PackagePath = Join-Path $projectRoot $PackagePath
}

if (-not (Test-Path -LiteralPath $PackagePath -PathType Leaf)) {
    throw "MSIX-Paket nicht gefunden: $PackagePath"
}

Add-Type -AssemblyName System.IO.Compression.FileSystem
$package = [IO.Compression.ZipFile]::OpenRead((Resolve-Path -LiteralPath $PackagePath).Path)
try {
    $manifestEntry = $package.GetEntry('AppxManifest.xml')
    if ($null -eq $manifestEntry) {
        throw 'AppxManifest.xml fehlt im Paket.'
    }

    $reader = [IO.StreamReader]::new($manifestEntry.Open())
    try {
        [xml]$manifest = $reader.ReadToEnd()
    } finally {
        $reader.Dispose()
    }

    $namespaces = [Xml.XmlNamespaceManager]::new($manifest.NameTable)
    $namespaces.AddNamespace('appx', 'http://schemas.microsoft.com/appx/manifest/foundation/windows10')
    $application = $manifest.SelectSingleNode('/appx:Package/appx:Applications/appx:Application', $namespaces)
    if ($null -eq $application) {
        throw 'Die Anwendung wurde in AppxManifest.xml nicht gefunden.'
    }

    $executable = $application.GetAttribute('Executable')
    if ([string]::IsNullOrWhiteSpace($executable)) {
        throw 'Der Manifest-Einstiegspunkt enthält keinen Executable-Pfad.'
    }

    $expectedEntry = $executable.Replace('\', '/')
    $payload = $package.Entries | Where-Object { [string]::Equals($_.FullName, $expectedEntry, [StringComparison]::OrdinalIgnoreCase) } | Select-Object -First 1
    if ($null -eq $payload) {
        throw "Manifest-Payload fehlt: '$executable' (erwarteter Paketpfad '$expectedEntry')."
    }
    if ($payload.Length -eq 0) {
        throw "Manifest-Payload ist leer: '$executable'."
    }

    Write-Host "MSIX-Layout OK: '$executable' ist mit $($payload.Length) Bytes im Paket enthalten."
} finally {
    $package.Dispose()
}
