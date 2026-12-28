# MSIX für Snap Chronik

Zwei Wege:

1. **Unter Windows:** `BUILD_MSIX.bat` (electron-builder appx, nutzt `electron-builder.msix.json`).
2. **Ohne Windows (so wurde 1.1.0.0 gebaut):** `npx electron-builder --win dir --config electron-builder.msix.json`, dann
   `release-msix/win-unpacked` als `app/` neben `AppxManifest.xml` und `assets/` legen und mit Microsofts
   `makemsix pack -d <ordner> -p SnapChronik-<version>-x64.msix` packen (msix-packaging, `./makelinux.sh --pack`).
   Version in `AppxManifest.xml` (Identity/@Version) vorher erhöhen.

Das Paket ist unsigniert; der Microsoft Store signiert beim Einreichen.
