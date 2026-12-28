# Snap Chronik 1.4.2 Patch Notes

Stand: 06.12.2026 · Android versionCode 11 / versionName 1.4.2 · Windows 1.4.2 (Portable, Setup, MSIX 1.4.3.0)
Grundlage: Zentrale Regeln vom 06.12.2026 (AUFTRAG §8 Screenshot, Aufnahme, Teilen, Screenshots Ordner; §9 Kopfleiste) und Preisregel Microsoft Store.

Hinweis MSIX: Die Store Version 1.4.2.0 ist bereits mit dem Inhalt von 1.4.1 eingereicht. Der Store verlangt eine höhere Paketnummer, deshalb hat das Paket für 1.4.2 die Nummer 1.4.3.0.

## Beide Plattformen
- **Kopfleiste nach §9:** Reihenfolge Suche, Screenshot, Aufnahme (nur Windows), Teilen, Screenshots Ordner. Was nicht passt, steht im Menü ⋯.
  - Windows ab 900 px alle Knöpfe, 600 bis 899 px Screenshot, Teilen und ⋯ (44 px groß), unter 600 px nur Suche und ⋯.
  - Android Tablet: Screenshot, Teilen, Screenshots Ordner mit Zähler. Handy: nur Suche und ⋯ mit Screenshot, Teilen, Meine Screenshots.
- **Screenshot:** speichert das App Fenster als PNG in Bilder/Flondy/Snap Chronik. Nichts wird hochgeladen. Danach ein Hinweis mit Teilen und Öffnen.
- **Screenshots Ordner:** Zähler für neue Bilder seit dem letzten Öffnen.
- **Große Teilen Ansicht** (App teilen im Menü und Knopf oben):
  - App Karte mit Icon, Kurztext und drei Merkmalen.
  - Bilder wählen: die letzten 3 eigenen Screenshots sind vorgewählt, sonst 3 Store Bilder.
  - Teilen Karte Feed 4:5 (1080 × 1350) oder Story 9:16 (1080 × 1920) mit Handy oder Monitor Rahmen und QR Code, oder ohne Karte.
  - Drei Nachrichtenvorlagen (Kurz, Begeistert, Sachlich), Link zu Google Play, Microsoft Store oder Flondy Store, jeweils mit utm_source=app_share und utm_medium je Ziel.
  - Ziele als Kacheln, Dankeschön Animation nach dem Teilen.
- 57 neue Texte in allen 8 Sprachen (604 Texte je Sprache).

## Android
- Screenshot über PixelCopy (ohne Systemleisten), gespeichert über MediaStore ohne Speicherberechtigung; Android 8/9: App Ordner.
- „Meine Screenshots & Aufnahmen“: ansehen, teilen, löschen, in Galerie öffnen.
- Teilen an WhatsApp, Telegram, Instagram Story, TikTok, Mail, Link kopieren, QR Code, Mehr … (Android Teilen Menü). Nur installierte Apps erscheinen als eigene Kachel.
- **Bildschirmaufnahme bewusst nicht enthalten:** Sie braucht einen Vordergrund Dienst (MediaProjection). Google verlangt dafür eine Erklärung mit Demo Video in der Play Console, sonst wird das Update nicht freigegeben. Entscheidung Marcel 06.12.2026: Android erst ohne Aufnahme.

## Windows
- **Aufnahme:** App Fenster oder ganzer Bildschirm als MP4 (H.264, sonst WebM), Countdown 3, 2, 1, roter Punkt mit Laufzeit, Stoppen mit demselben Knopf. Ablage Bilder\Flondy\Snap Chronik\Aufnahmen.
- **Werbeformat:** Fenster auf 9:16, 4:5 oder normale Größe stellen (Menü ⋯).
- Screenshot zusätzlich in der Zwischenablage, Tastenkürzel Strg+F12.
- Teilen an WhatsApp, Telegram, Mail, Link kopieren, QR Code, Bild kopieren, Ordner. Die Teilen Karte liegt im Ordner Teilen und in der Zwischenablage.
- Handy Ansicht im Browser (Aufs Handy): ohne die neuen Knöpfe (dort nicht nutzbar).

## Microsoft Store
- Preis Lifetime (mc_lifetime) 34,99 € statt 14,99 € (Preisregel 06.12.2026, Google Play bleibt 24,99 €), zur Zertifizierung eingereicht. Abos und Pakete unverändert.
- Beschreibung in 8 Sprachen ergänzt: „Käufe gelten für Windows.“ (store_listing/msstore/).

## Tests (gelaufen)
- Android: 60 Tests ohne Fehler, darunter ShareTest (QR Links und Vorlagen in DE und PL, Teilen Karte Feed und Story, Handy Kopfleiste mit Menü, Teilen Ansicht mit Danke, eigener Screenshot wird vorgewählt, Tablet Kopfleiste). Layout Check vor bundleRelease.
- QR Codes: alle 6 eingebauten Android QR Codes und die QR Codes in den fertigen Karten mit zwei Decodern (zxing, OpenCV) gelesen, Links mit utm stimmen.
- Windows: selftest 47/47, e2e_142 (Kopfleiste, Screenshot Datei, Zähler, MP4 Aufnahme, Teilen Ansicht, Kartengrößen, Links, Vorlagen, Zwischenablage, schmales Fenster) sowie e2e, e2e_120/121/122/130/130_video/140/141 ohne Fehler. e2e_140 an die neue Teilen Ansicht angepasst.
- Nicht geprüft: echte Weitergabe an WhatsApp, Telegram, Instagram oder TikTok auf einem Gerät; Aufnahme auf einem echten Windows PC (im Container mit virtuellem Bildschirm getestet).
