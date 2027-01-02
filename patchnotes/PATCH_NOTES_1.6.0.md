# Snap Chronik 1.6.0 (Android versionCode 17, Windows 1.6.0, MSIX 1.6.0.0)

Datum: 01.01.2027

## Anlass
Marcel (01.01.2027 02:02): „Bau mal bitte Mülleimer und Löschfunktionen ein und Mülleimer leeren“

## Android
- Löschen in der Auswahlleiste (lange drücken, auswählen, 🗑 Löschen) und in der Großansicht (🗑 oben), auch aus dem privaten Bereich.
- Neuer Papierkorb (Seitenleiste unter Werkzeuge, mit Zähler): Vorschaubilder mit Angabe, seit wann sie dort liegen, Anzahl und Größe.
- Wiederherstellen einzeln, per Auswahl oder alle. Gelöschte Dateien verschwinden sofort aus Fotos, Favoriten, Kalender, Karte, Alben und Rückblick.
- Endgültig löschen (Auswahl) und Papierkorb leeren, jeweils mit Sicherheitsabfrage.
  - Freigegebene Ordner: Dateien werden direkt gelöscht.
  - Handy Galerie: Android fragt vor dem Löschen einmal selbst nach (ab Android 11).
  - PC Bibliotheken und Demo: nur aus Snap Chronik entfernt, die Dateien bleiben erhalten.
- Papierkorb auch unter Speicherplatz und als Eintrag in „Was kann Snap Chronik?“ (jetzt 16 Funktionen).
- Papierkorb bleibt je Bibliothek gespeichert, auch nach Neustart und neuem Einlesen.

## Windows
- Dieselben Funktionen: Löschen in der Auswahlleiste und der Großansicht, zusätzlich mit der Entf Taste.
- Papierkorb in der Seitenleiste mit Zähler, Wiederherstellen einzeln, per Auswahl oder alle.
- Papierkorb leeren legt die Dateien in den Windows Papierkorb, dort sind sie noch wiederherstellbar.
- Demo: nur aus Snap Chronik entfernt.

## Sprachen
- 866 Texte in 8 Sprachen (DE, EN, ES, FR, IT, NL, PL, PT), keine fehlenden.

## Geprüft
- Android: TrashTest (Papierkorb speichern, löschen, wiederherstellen, leeren, Auswahl und Großansicht), GuideTest, dazu alle Unit Tests.
- Windows: selftest, e2e_150 und e2e_160 (Löschen, Entf Taste, Wiederherstellen, Leeren in den Papierkorb, nach Neustart gemerkt).
- Nicht auf echtem Gerät geprüft: Android Bestätigung beim Löschen aus der Galerie, Windows Papierkorb auf echtem Windows.
