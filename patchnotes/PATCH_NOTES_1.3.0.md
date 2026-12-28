# Snap Chronik – Patch Notes 1.3.0 (Android vc 8 / Windows 1.3.0)

Stand 27.11.2026 · Flondy Dev.

**Anlass (Marcel, 27.11.2026 13:28):** Mehrfachauswahl, Filter, Sortierung, Alle auswählen, neue Alben erstellen und ausgewählte Bilder/Videos hinzufügen, gedrückt halten öffnet das Auswahlmenü; Geräteordner fortlaufend abgleichen wie eine normale Galerie (ohne Neu einlesen), sichtbar anzeigen.
**Nachträge (14:04–14:07):** Touch-Steuerung für Videos wie in Cine Wave; „das Wischen bleibt“ (waagerecht = nächstes Bild); TikTok-artiger Feed passt besser zu Snap Chronik als zu Cine Wave.

## Android 1.3.0 (versionCode 8)
- **Mehrfachauswahl:** Bild/Video gedrückt halten → Auswahl (mit Vibration), weitere antippen, „Alle“, Zurück-Taste beendet. Leiste: Favorit, Zum Album, Aus Album entfernen, Teilen, Öffnen.
- **Eigene Alben:** „Meine Alben“ mit „+ Neues Album“, Auswahl in neues oder bestehendes Album, umbenennen, löschen (mit Rückfrage). Die Bilder bleiben im Ordner.
- **Sortierung:** Neueste/Älteste zuerst (nach Tagen), Name (A–Z), Größte zuerst. **Filter** nach Snapchat/Instagram/Facebook, „Filter zurücksetzen“.
- **Ordner laufend aktuell:** Handy-Galerie über einen MediaStore-Beobachter (sofort), Ordner alle 20 s, PC-Verbindung alle 30 s, dazu beim Zurückkehren in die App. Nur geänderte Dateien werden neu gelesen. Neue Elemente tragen „NEU“, Hinweis „⟳ +N neu · −M entfernt“. In den Einstellungen abschaltbar.
- **Snap-Feed (neu):** Vollbild, hoch/runter wischen wie bei TikTok. Videos starten von selbst und laufen in Schleife. Rechts: Favorit, Ton, Nur Videos, Mischen, Teilen, Großansicht. Waagerecht wischen spult im Video.
- **Video-Bedienung wie Cine Wave:**
  - Tippen: Leiste ein/aus.
  - Doppeltipp links/rechts: −10/+10 s. Doppeltipp Mitte: Bildformat (Einpassen → Füllen → Strecken).
  - Gedrückt halten: 2×, solange der Finger liegt.
  - Senkrecht wischen rechts: Lautstärke, links: Helligkeit (nur in der Großansicht).
  - Leiste: Tempo 0,5–2×, Bildformat, Screenshot (→ Bilder/Snap Chronik, ab Android 10), Zeitleiste mit Zeitanzeige.
  - Waagerecht wischen blättert in der Großansicht weiter wie bisher.
- Layout: Datum in der Großansicht kürzt sauber, Lautstärkeregler mit Innenabstand.

## Windows 1.3.0
- **Mehrfachauswahl:** gedrückt halten oder Rechtsklick, Strg+Klick, Umschalt+Klick (Bereich), Strg+A, Esc. Leiste unten: Alle/Keine, Favorit, Zum Album, Aus Album entfernen, Diashow, Im Ordner zeigen.
- **Eigene Alben, Sortierung, Quellen-Filter** wie Android.
- **Ordner laufend aktuell:** Windows meldet jede Änderung im Bibliotheksordner (auch in Unterordnern), danach ein Abgleich nach 1,5 s. Nur neue/geänderte Dateien werden gelesen. Sicherheitsnetz alle 2 min und beim Zurückkehren ins Fenster. „NEU“-Markierung und Hinweis. Abschaltbar.
- **Snap-Feed:** Vollbild, Mausrad, ↑/↓, Bild↑/Bild↓ oder Wischen. Videos starten von selbst, ←/→ spult 5 s, F Favorit, M Ton, Esc schließt. Auch aus den Favoriten startbar.
- **Video-Bedienung:**
  - Eigene Leiste (Zeitleiste, Tempo, Bildformat, Screenshot → Bilder\Snap Chronik, Vollbild).
  - Rechtsklick-Menü.
  - Tasten: Leertaste/K Play, J/L ±10 s, Umschalt+←/→ ±5 s, ↑/↓ Lautstärke, < > Tempo, A Bildformat, P Screenshot, Enter Vollbild.
  - Doppelklick links/rechts ±10 s, Mitte Vollbild.
  - Touch: Doppeltipp, halten = 2×, senkrecht wischen = Lautstärke/Helligkeit.
  - ←/→ blättern weiter.

## Tests
- **Android** (Robolectric):
  - CoreTest 12/12 (inkl. Abgleich/Sortierung)
  - SelectionTest (gedrückt halten, 3 wählen, Album, Alle + Favorit, aus Album entfernen, Sortierung)
  - VideoGesturesTest (Zonen, Sprünge, Spulen, Tempo, Format, Pegel)
  - ReelsTest (Chip öffnet Feed, hoch/runter wischen, Favorit, Nur Videos, schließen)
  - SwipeTest, ViewerLayout 4 Profile
  - Layout-Check vor dem Release-Build
- **Windows:**
  - 40 Selbsttests, davon neu: Abgleich liest nur die neue Datei, Gelöschtes fällt weg, alte Indizes ohne Änderungsdatum
  - `e2e_130.js` DE+EN: Auswahl, Album, Strg+A, Sortierung, schmal; echter Ordner: 2 Dateien hineinkopiert → erscheinen mit NEU, gelöscht → verschwindet, Index auf der Platte, abgeschaltet → kein Abgleich
  - `e2e_130_video.js`: Tasten, Doppelklick, Tempo, Format, Rechtsklick-Menü, Screenshot-Datei, Feed mit Autoplay, Pausieren, Mausrad, Nur Videos
  - alte Durchläufe e2e, e2e_121, e2e_122 ohne Fehler

**Nicht geprüft:**
- echtes Handy: Gefühl der Gesten, Helligkeit, MediaStore-Beobachter mit echter Kamera, Screenshot auf dem Gerät
- echtes Windows: Dateimeldungen auf Netzlaufwerken und USB-Sticks; dort greift das 2-min-Sicherheitsnetz
