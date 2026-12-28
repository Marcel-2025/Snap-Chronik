# Snap Chronik – Patch Notes 1.2.0 (Windows) / 1.2.1 (Android)

Stand 20.11.2026 · Flondy Dev. · Neuer Name und neues Paket: **Snap Chronik**, Android `dev.flondy.snap` (die alte Test-App `dev.flondy.memochronik` bleibt unverändert).

## Windows 1.2.0
**Neu**
- **Instagram & Facebook:** Exporte (HTML oder JSON) werden als Bibliothek erkannt – Fotos und Videos mit Aufnahmedatum (deutsche und englische Monatsnamen) und Ort (Breiten-/Längengrad).
- **Social-Daten (Premium):** neue Ansicht „Social“ mit Überblick, Personen, Chats und „Alle Daten“.
  - Instagram: Follower, Gefolgt, wer dir nicht zurückfolgt.
  - Vergleich der Exporte: wer ist neu, wer hat entfolgt (Schnappschüsse nur auf dem Gerät).
  - Facebook: Freunde, entfernte Freunde, alle Chats, jede Datenseite mit Suche.
  - CSV-Export jeder Liste.
  - Snapchat-Export: Freunde und Chats ebenfalls auslesbar.
- **3 neue Designs:** Instagram, Facebook, Facebook Hell (Premium) → 28 Designs.
- **Handy-Freigabe:** Zugriff per Schlüssel im Header (für „Vom PC laden“ in der Android-App).

**Technik**
- 38/38 Selbsttests grün (neu: Meta-Datum und HTML-Einträge, Social-Export auslesen).
- Portable 1.2.0 und MSIX 1.2.0.0 gebaut. Das Setup (NSIS) muss unter Windows gebaut werden (`BUILD_SETUP.bat`), weil Wine im Build-Container abstürzt.

## Android 1.2.0 (vc 3) und 1.2.1 (vc 4)
**Neu**
- Instagram, Facebook und Social-Daten wie bei Windows (Premium), CSV speichern.
- **Fotos immer ganz:** Umschalter „Kacheln füllen“ / ganzes Bild; Videos mit Vorschaubild.
- **Leiste mit Jahren und Monaten** am Rand zum Antippen und Ziehen.
- **Vorschaubilder bleiben gespeichert** (Cache mit Fortschrittsanzeige).
- **Karte:** Pins und Gruppen mit Anzahl und Datum, Übersicht pro Ort, Knopf „Mein Standort“ (ungefährer Standort, sonst Heimatort).
- **Video und Diashow:** Ton an/aus und Lautstärke.
- **Vom PC laden:** Fotos aus Snap Chronik für Windows im eigenen WLAN ansehen, ohne Kopieren.

**1.2.1 – Nichts mehr verdeckt**
- Ursache: Die App zeichnet randlos (Edge-to-Edge, targetSdk 35), einzelne Bildschirme hielten keinen Abstand zur Navigationsleiste – vor allem Handy quer (Leiste rechts) in Großansicht, Infos, Jahresrückblick, Kalender-Tag.
- Fix: Abstände zentral über `appInsets()` und `Modifier.barsPadding()` (`ui/Insets.kt`); Navigationsschiene, untere Leiste, Kopfzeilen, Großansicht, Blätter und Toasts nutzen sie.
- Automatischer Layout-Check (Robolectric, 7 Handy-/Tablet-Profile, 21 Bildschirme), läuft vor jedem `bundleRelease`/`assembleRelease`.
- Ergebnis: vorher 16 Treffer (davon 3 Fehlalarme durch deaktivierte Blatt-Hintergründe), Handy quer 13 → **0 Fundstellen auf allen 7 Profilen**. Tablet quer war schon vorher frei.
- Behoben: Absturz in der Großansicht, wenn sich die Liste ändert.

**Nicht geprüft:** echtes Gerät (Standort, WLAN zum PC, Käufe, Video-Ton), echtes Tablet.
