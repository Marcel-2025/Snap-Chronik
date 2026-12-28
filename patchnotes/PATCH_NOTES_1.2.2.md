# Snap Chronik – Patch Notes Android 1.2.2 (vc 5) / Windows 1.2.1

Stand 20.11.2026 · Flondy Dev.

**Anlass (Marcel, 20.11.2026 20:45):** „Bei Fotos sind es immer noch nur Ausschnitte da wollte ich immer die ganzen Bilder sehen und eine eigene Abteilung für markierte Favouriten wäre gut“

## Ursache
- Kacheln waren quadratisch. Mit „ganzes Bild“ entstanden kleine Bilder mit Rändern, mit „füllen“ Ausschnitte.
- Ein Teil der Vorschaubilder kam vom System (Windows-Explorer-Vorschau bzw. Android-Ordner-Vorschau) und konnte selbst schon ein Ausschnitt sein – dann half auch „ganzes Bild“ nicht.
- Android: Fotos aus Ordnern wurden ohne EXIF-Drehung verkleinert (Hochformat-Fotos lagen quer).

## Neu
- **Ganze Bilder (Windows + Android):** Feed, Kalender-Tag und Favoriten zeigen jedes Foto in seinem echten Seitenverhältnis, Zeilen füllen die Breite (wie Google Fotos). Nichts wird abgeschnitten.
  - Das Seitenverhältnis wird gespeichert (`ratios.json` / `ratios.txt`), beim nächsten Öffnen steht alles sofort richtig.
  - „Kacheln füllen“ in den Einstellungen bleibt als Wahl für das alte quadratische Raster.
- **Favoriten (Windows + Android):** eigene Abteilung in der Navigation (Handy: unten an 2. Stelle, Chronik wandert unter „Mehr“). Nach Monaten, Zähler Fotos/Videos, Diashow nur mit Favoriten, Bilderrahmen mit Favoriten (Premium), leerer Zustand mit Hinweis. Herz in der Großansicht entfernt ein Bild sofort aus der Liste.
- **Vorschaubilder ganz:** Systemvorschauen werden nur übernommen, wenn ihr Seitenverhältnis zum Original passt (Windows: Größe aus dem Dateikopf inkl. EXIF-Drehung, `src/imgsize.js`). Sonst erzeugt die App sie selbst. Alle Vorschaubilder werden einmal neu erzeugt (Windows-Ordner `thumbs2`, Android `_w.jpg`); alte Android-Vorschauen werden gelöscht.
- Android: EXIF-Drehung beim Verkleinern.
- Demo zeigt jetzt echte Formate (hoch, quer, Panorama, quadratisch).

## Tests
- Windows: 39/39 Selbsttests (neu: Bildgröße aus dem Dateikopf, EXIF-Drehung). Klick-Durchlauf `tests/e2e_121.js` mit 7 echten JPEGs in verschiedenen Formaten (u. a. Panorama 3:1, per EXIF gedreht): Kachelformat = Bildformat bei allen 7, gedrehtes Foto steht hochkant, 7 Seitenverhältnisse gespeichert; Favoriten-Diashow 14 Bilder, Entfernen per F wird übernommen; ohne Fehler.
- Android: 11/11 Kern-Tests (neu: Zeilen füllen die Breite genau), Screenshots Handy/Tablet, Layout-Check siehe Chronik.

**Nicht geprüft:** echte Galerie mit tausenden Fotos auf dem Handy (Tempo beim ersten Neuerzeugen), echte Windows-Explorer-Vorschauen.
