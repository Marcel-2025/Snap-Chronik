# Snap Chronik 1.4.1 – Patch Notes

Stand: 04.12.2026 · Android versionCode 10 / versionName 1.4.1 · Windows 1.4.1 (Portable + MSIX 1.4.1.0)
Grundlage: Marcels Liste vom 04.12.2026 (Punkte 36–59) + Copilot-Änderungen vom 01.12.2026 (geprüft und übernommen).

## Beide Plattformen
- **Ordner-Baum (wie Picasa):** Ordner aufklappen und anklicken – Fotos zeigt dann nur die Bilder dieses Ordners (mit Unterordnern). „Alle Ordner“ zeigt wieder alles.
  - Windows: eigene Leiste links neben dem Feed (Filter „📁 Ordner“).
  - Android: Fenster „Ordner durchsuchen“ (Filter „Ordner“).
- **Ordner ausblenden:** z. B. Bildschirmfotos. Der Ordner und seine Unterordner verschwinden überall in der App (Fotos, Favoriten, Kalender, Rückblick, Chronik, Karte, Alben, Bilderrahmen).
  - Die Dateien bleiben unberührt. Gespeichert je Bibliothek, bleibt nach Neustart.
  - Ein ausgeblendeter Ordner lässt sich im Baum trotzdem gezielt anklicken und ansehen.
  - „Ausgeblendete Ordner wieder einblenden“ macht alles rückgängig.
- **In der Info-Ansicht:** „Diesen Ordner in Fotos ausblenden“ – direkt dort, wo der Dateipfad steht.
- **Ganze Tage auswählen:** In der Mehrfachauswahl hat jeder Tag „Tag auswählen“ / „Tag abwählen“. Am PC erscheint der Knopf auch beim Darüberfahren mit der Maus.
- **Alben aus Ordnern:** Antippen öffnet den Feed mit allen Bildern des Albums (vorher konnte am Handy direkt ein Video starten).
- **Pro zum Testen (nur Test-Version):** Schalter „Pro zum Testen freischalten“ in den Einstellungen – schaltet Premium und alle Design-Pakete frei, bleibt nach Neustart.
  - Android: nur in der Test-APK `dev.flondy.snap.debug` (läuft neben der Play-Store-Version). Im AAB/Release ist der Schalter nicht enthalten (`BuildConfig.DEBUG = false`).
  - Windows: nur in „Snap Chronik TEST“ (`BUILD_TEST.bat`, eigene App-ID `dev.flondy.snap.test`, eigene Daten). Portable/Setup/MSIX für den Store haben ihn nicht – ein Selbsttest bricht den Build ab, falls das Test-Merkmal ins Release gerät.
- **Vorschaubilder schneller (Wunsch 05.12.2026):**
  - Sofort-Vorschau: Die kleine Vorschau, die Kameras und Handys in fast jedes JPEG schreiben, erscheint sofort – dafür wird nur der Dateianfang gelesen, nicht das ganze Foto. Das scharfe Vorschaubild kommt darüber, sobald es fertig ist. Drehung (Hochformat) wird beachtet; Vorschauen mit schwarzen Rändern werden nicht genommen.
  - Sichtbare Kacheln haben Vorrang: Das Vorab-Erzeugen im Hintergrund pausiert, solange Kacheln auf dem Bildschirm laden.
  - Der gerade gewählte Ordner (Ordner-Baum) bzw. die aktuelle Ansicht kommt zuerst dran.
  - Mehr gleichzeitig: Windows 4 System-Vorschauen parallel (vorher nacheinander), 6 statt 4 Kacheln gleichzeitig; Android 3 im Hintergrund (vorher 1), 6 statt 4 Kacheln.
  - Messung im Container (Linux, 240 Fotos 4000 × 3000 mit EXIF-Vorschau, ohne Vorschau-Cache): bis alle sichtbaren Kacheln ein Bild zeigen vorher 1,3–1,5 s, nachher 0,03–0,3 s. Die scharfen Vorschaubilder brauchen je Foto so lange wie vorher. Auf deinem PC mit deiner Sammlung nicht gemessen.
- 24 neue Texte in allen 8 Sprachen (547 Texte je Sprache).

## Android
- Sichtbare Scrollspur am rechten Rand des Fotos-Feeds (Copilot).
- Pro-Test zusätzlich per adb möglich: `adb shell am start -n dev.flondy.snap.debug/dev.flondy.snapchronik.MainActivity --ez devPremium true`.

## Windows
- **Ordner wechseln / entfernen:** im Bibliotheks-Menü oben („📁 Ordner wechseln“, „✕ Aus Snap Chronik entfernen“) und in den Einstellungen. Die Fotos im Ordner bleiben unberührt (Copilot, geprüft).
- **Größere Scrollleiste** (Wunsch 05.12.2026): 16 px überall, 20 px im Fotos-Feed (vorher 10 px mit 6 px breitem Griff), Griff mindestens 72 px hoch, färbt sich beim Darüberfahren in der Akzentfarbe.
- Filterleiste scrollt mit dem Mausrad seitlich; die Abzeichen rechts (PREMIUM/TEST) werden nicht mehr abgeschnitten.
- MSIX: Programmdatei heißt jetzt `SnapChronik.exe` (Copilot, Manifest angepasst).

## Tests (gelaufen)
- Android: Unit- und Oberflächentests inkl. SelectionTest (9, u. a. Ordner ausblenden/durchsuchen, Info → Ordner ausblenden, Pro-Test-Schalter + Neustart, Tagesauswahl, Album → Feed), CoreTest (Ordnerbaum); Layout-Check vor `bundleRelease`.
- Windows: selftest 47/47 (neu: Ordner-Funktionen, Pro-Test nur im Test-Build, Sofort-Vorschau mit Drehung/Rändern), e2e_141 (Sofort-Vorschau, Scrollleiste 20 px, Ordner-Baum, Ausblenden + Neustart, Info, Tagesauswahl, Album → Feed, Bibliothek entfernen, Test-Build-Schalter) sowie e2e, e2e_120/121/122/130/130_video/140 ohne Fehler.

## Nicht erledigt / Hinweise
- Android-Sofort-Vorschau: gebaut und kompiliert, aber nicht auf einem echten Handy gemessen.
- Pro-Test in den anderen Desktop-Apps (Cine Wave, Sound Wave …) ist noch nicht eingebaut – das Muster steht in der FIX_SAMMLUNG.
