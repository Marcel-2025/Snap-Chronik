# Snap Chronik 1.0.0 – Patch Notes

Datum: 17.11.2026 · Entwickler: Flondy Dev. · erstellt mit Claude Code

Die erste Version. Snap Chronik ist aus der Offline-Seite „Memories.html“ entstanden und jetzt eine eigene App für Windows und Android. Alle Grundfunktionen sind gratis. Premium und die Skin-Pakete gibt es nur über die Store-Käufe (Google Play, Microsoft Store), ohne Zufallsinhalte.

## Android 1.0.0 (versionCode 1, dev.flondy.snapchronik)

### Neu
- Bibliotheken: Handy-Galerie (MediaStore), Ordner über die Ordnerfreigabe (z. B. ein entpackter Snapchat- oder Google-Fotos-Export) und eine Demo. Eine Bibliothek ist gratis, mit Premium gibt es beliebig viele.
- Snapchat-Export: memories_history.json mit Uhrzeit und Ort, Sticker- und Text-Overlays über Bild und Video.
- Datum aus EXIF, Video-Metadaten, Dateiname, Ordnername (z. B. „2019-05 bis 2019-08“) oder Dateidatum, in dieser Reihenfolge.
- Ansichten: Fotos-Feed mit Jahresleiste, Rückblick (An diesem Tag, aktivste Tage), Chronik, Karte offline mit Ortsnamen (GeoNames, 65.950 Orte), Alben, Prüfen, Statistik, Snapchat-Daten, Shop, Einstellungen.
- Großansicht: Wischen, Zoom, Videowiedergabe (Media3), Infos mit Mini-Karte, Favoriten, Teilen, Diashow mit Ken-Burns.
- Datum-Prüfer: Fotos ohne Datum, Fotos, deren Datum nicht zum Ordner passt, und markierte Ordner.
- Premium: Jahresrückblick „Wrapped“, Datum reparieren (EXIF), sortiert kopieren nach Jahr/Monat, Duplikate finden, Statistik-Diagramme, eigene Akzentfarbe, Diashow-Tempo.
- 18 Skins, jeder 30 Sekunden ohne Kauf testbar. Pakete Retro Film (Polaroid-Rahmen, Kodak Gold, Super 8 mit Körnung) und Neon Nacht (in Premium enthalten).
- Shop mit Google Play Billing 9.1.0: premium_unlock, premium_abo (monatlich/jaehrlich), pack_retro, pack_neon. Käufe wiederherstellen, Abo verwalten.
- Animationen: weiches Einblenden, Seitenwechsel, Einlese-Ring, Konfetti, wachsende Chronik-Balken, Glanz im Shop. Bewegung lässt sich reduzieren.
- Handy-Layout mit unterer Leiste, Tablet ab 600 dp mit Seitenleiste. Deutsch und Englisch.

### Technik
Kotlin 2.2.10, Jetpack Compose (BOM 2025.10.00), Material 3, AGP 9.4.1, compileSdk/targetSdk 36, minSdk 26.

### Getestet
6 Kern-Tests (gleiche Fälle wie unter Windows) und ein Robolectric-Klick-Durchlauf mit 34 Screenshots im Handy- (411 dp) und Tablet-Format (1280 dp). Debug-APK und Release-AAB gebaut.

### Noch nicht auf einem echten Gerät geprüft
Installation, Galerie- und Ordnerzugriff, EXIF-Schreiben über die Ordnerfreigabe, Videowiedergabe, Käufe (die Produkte sind in der Play Console noch nicht angelegt).

## Windows 1.0.0 (Setup + Portable)

### Neu
- Alles aus der Android-Liste, dazu:
- Beliebig viele Ordner, auch Netzlaufwerke und D:\Dropbox. Ordner, die nicht zu den Fotos gehören (Thumbs, .dropbox.cache), werden übersprungen.
- „Datum reparieren“ legt vor jeder Änderung eine Sicherungskopie an. Das Dateidatum bleibt erhalten.
- „Aufs Handy“ (Premium): Freigabe im WLAN mit QR-Code und Schlüssel, die Handy-Ansicht läuft im Browser.
- Online-Karte mit OpenStreetMap-Kacheln (optional, standardmäßig aus).
- Im Ordner zeigen, mit Standard-App öffnen, Tastenkürzel, F1-Hilfe.
- Portable speichert alles im Ordner „SnapChronik_Daten“ neben der EXE.
- Microsoft-Store-Käufe über den Helfer MCStore.exe: mc_lifetime, mc_premium_monat, mc_premium_jahr, mc_pack_retro, mc_pack_neon. Setup und Portable enthalten alle Gratis-Funktionen.

### Technik
Electron 33.4.11, electron-builder 25.1.8, exifr 7.1.3, piexifjs 1.0.6.

### Getestet
32 Selbsttests und ein Playwright-Klick-Durchlauf durch alle Ansichten (unter Linux/Xvfb) plus die Handy-Ansicht im Pixel-7-Format, ohne Fehler. Kauf mit dem Test-Store geprüft.

### Noch nicht geprüft
Start auf einem echten Windows-PC, Windows-Firewall-Abfrage bei „Aufs Handy“, MSIX-Paket und echte Store-Käufe (MCStore.exe ist noch nicht eingebunden). Die EXEs sind nicht signiert, SmartScreen kann deshalb warnen.

---

## Google Play – Versionshinweise

<de-DE>
Snap Chronik 1.0.0 – erste Version
• Snapchat-Memories, Galerie und Ordner als Zeitleiste
• Feed, Chronik, Rückblick, Karte offline, Alben, Suche
• Großansicht mit Zoom, Video, Diashow, Infos und Mini-Karte
• Datum-Prüfer findet falsch einsortierte Fotos
• 18 Skins mit 30-Sekunden-Vorschau
• Premium: Jahresrückblick, Datum reparieren, sortiert kopieren, Duplikate, Statistik
• Pakete Retro Film und Neon Nacht
• Deutsch und Englisch, Handy und Tablet
</de-DE>
<en-US>
Snap Chronik 1.0.0 – first release
• Snapchat Memories, gallery and folders as a timeline
• Feed, timeline, flashbacks, offline map, albums, search
• Viewer with zoom, video, slideshow, details and mini map
• Date checker finds misfiled photos
• 18 skins with a 30-second preview
• Premium: year in review, fix dates, sorted copy, duplicates, statistics
• Packs Retro Film and Neon Night
• German and English, phone and tablet
</en-US>

Gezählt: de-DE 452 Zeichen, en-US 426 Zeichen (Grenze 500).

## Microsoft Store – Neuigkeiten in dieser Version

Snap Chronik 1.0.0 – die erste Version.
Deine Snapchat-Memories, Google-Fotos-Exporte und Foto-Ordner als lokale Chronik, komplett offline: Feed, Chronik, Rückblick, Karte, Alben und Suche. Der Datum-Prüfer findet falsch einsortierte Fotos. Mit Premium reparierst du das Aufnahmedatum (mit Sicherung), kopierst sortiert nach Jahr und Monat, findest Duplikate und schaust deine Fotos per QR-Code im WLAN auf dem Handy an. 18 Skins, Pakete Retro Film und Neon Nacht.

Gezählt: 464 Zeichen.

## Hinweis zum Namen
„Snap“ ist eine Marke von Snap Inc. Vor der Store-Einreichung prüfen, ob der Name „Snap Chronik“ so bleiben kann (z. B. „Chronik für Snapchat-Memories“ als Beschreibung, ohne Snapchat-Logo, was bereits so umgesetzt ist).
