# Snap Chronik 1.4.3 Patch Notes

Stand: 11.12.2026 · Android versionCode 12 / versionName 1.4.3 · Windows 1.4.3 (Portable, Setup; MSIX 1.4.4.0 vorgesehen)
Grundlage: Marcels Wunsch vom 11.12.2026, 21:19 (privater Bereich, Spulen per Touch bei Videos).

## Beide Plattformen
- **Privater Bereich** (Seitenleiste bzw. Werkzeuge, Menü ⋯):
  - Bilder und Videos auswählen und „Privat“ tippen, oder in der Großansicht das Schloss oben.
  - Vorher kommt eine Nachfrage. Danach sind die Dateien nur noch im privaten Bereich zu sehen: nicht im Feed, Favoriten, Kalender, Karte, Rückblick, Snap Feed oder in Alben.
  - In der Großansicht des privaten Bereichs: „Zurück in die Galerie“ bzw. „Zurück auf den PC“ und „Endgültig löschen“ (mit Nachfrage). Kein Favorit, kein Teilen.
  - Vorschaubilder der verschobenen Dateien werden mit entfernt.
  - Mehrfachauswahl auch im privaten Bereich: lange drücken (Windows: Rechtsklick, Strg+Klick oder gedrückt halten), dann mehrere auf einmal zurückholen oder endgültig löschen, mit „Alle“.
- **Videos: Touch Menü zum Spulen** in der Großansicht:
  - Beim Öffnen sichtbar: 10 s zurück, Abspielen/Pause, 10 s vor (große runde Knöpfe), dazu die Zeitleiste.
  - Waagerecht wischen auf dem Video spult (volle Breite etwa 10 Minuten, bei kurzen Videos die ganze Länge).
  - Weiter zum nächsten oder vorigen Eintrag über „Nächstes“ und „Voriges“ (Android) bzw. die Pfeile (Windows).
  - Bei Bildern und im Snap Feed bleibt das Wischen wie bisher.
  - Das Menü blendet sich nach 4 Sekunden ohne Berührung aus, Tippen holt es zurück.
- 51 neue Texte in allen 8 Sprachen (655 Texte je Sprache).

## Android
- **Zurück Taste:** geht jetzt den Weg zurück (Album → Alben, Ordner → Fotos ohne Ordnerfilter, Favoriten → Fotos usw.), statt die App zu beenden. Vorher landete ein geöffnetes Album in „Fotos“ und die nächste Zurück Geste schloss die App.
- Ablage im internen App Speicher (andere Apps und die Galerie sehen ihn nicht), nicht in der Cloud Sicherung von Android. Beim Umzug auf ein neues Handy (Gerät zu Gerät) wird er mitgenommen.
- Das Original wird nach dem Kopieren gelöscht: Dateien aus Ordnern direkt, Dateien der Handy Galerie mit der Android Abfrage „Löschen erlauben“ (ab Android 11). Wird die Abfrage abgelehnt, wird die Kopie wieder entfernt und nichts doppelt gespeichert.
- Öffnen nur nach Entsperren mit der Displaysperre (abschaltbar im privaten Bereich).
- Solange der private Bereich zu sehen ist: keine Bildschirmfotos und kein Vorschaubild in „Zuletzt verwendet“. Beim Verlassen der App schließt er sich.
- „Zurück in die Galerie“ legt die Datei nach Bilder/Snap Chronik bzw. Filme/Snap Chronik, mit dem ursprünglichen Aufnahmedatum.

## Windows
- Ablage verschlüsselt (AES 256) im Datenordner der App; der Schlüssel ist mit Windows (DPAPI) an das Benutzerkonto gebunden. Explorer, Fotos App und Windows Suche sehen nur unlesbare .scv Dateien, auch der Index mit Namen und Datum ist verschlüsselt.
- Das Original wird erst gelöscht, wenn die verschlüsselte Kopie vollständig ist und eine Stichprobe stimmt. Es kommt nicht in den Papierkorb.
- Optional eine PIN (mindestens 4 Ziffern, nur als Prüfwert gespeichert). Beim Schließen des Bereichs oder Minimieren wird wieder gesperrt.
- Videos bleiben spulbar (Entschlüsseln ab jeder Stelle).
- „Zurück auf den PC“ legt die Datei nach Bilder\Snap Chronik, mit dem Aufnahmedatum als Dateidatum.
- Rechtsklick Menü funktioniert auch auf den neuen Knöpfen in der Videomitte.

## Tests (gelaufen)
- Android: PrivateTest (Mehrfachauswahl im privaten Bereich, Zurück aus dem Album führt zu den Alben und beendet die App nicht, Ablage, Liste, Datum, Löschen, Nachfrage, private Großansicht ohne Favorit und Teilen, sofort aus allen Ansichten, Touch Menü mit 10 s Knöpfen und Zeitleiste, Wischen blättert bei Videos nicht, „Nächstes“ geht weiter).
- Windows: selftest 49/49 (neu: Verschlüsselung, Original gelöscht, Spulen ab beliebiger Stelle, Wiederherstellen, PIN), e2e_143 (Touch Menü, 10 s vor/zurück, Wischen spult statt zu blättern, Verschieben mit Nachfrage, Originale weg, nur .scv im Ablageordner, auch nach Abgleich nicht im Index, Anzeige entschlüsselt, Wiederherstellen, PIN falsch/richtig, Mehrfachauswahl mit Rechtsklick und Strg+Klick, zwei auf einmal zurück, endgültig löschen) sowie alle bisherigen Klicktests ohne Fehler.
- Nicht geprüft: Löschabfrage von Android auf einem echten Handy, Displaysperre auf einem echten Handy, Windows DPAPI auf einem echten PC (im Container ohne DPAPI getestet).
