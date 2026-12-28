# Snap Chronik – Ideenliste

Snap Chronik ist deine lokale Foto-Chronik. Sie liest Snapchat-Memories-Exporte, Google-Fotos-Exporte und beliebige Foto-Ordner und zeigt alles chronologisch: Feed nach Tagen, Chronik nach Jahren, Rückblicke, Karte und Datum-Prüfer. Alles läuft offline, ohne Konto und ohne Cloud.
Plattformen: Windows (Electron, Setup + Portable, Microsoft-Store-Fassung) und Android (Kotlin, Jetpack Compose, Google Play).

**Status:** ✅ eingebaut · 🟡 teilweise · ⏳ offen · ❓ braucht Entscheidung

## 1.1.0 – Tablet, Querformat und Ausbau (18.11.2026)

| # | Idee | Status | Windows | Android | Gratis/Premium |
|---|---|---|---|---|---|
| T1 | **Tablet-Layout Querformat**: Seitenleiste, Kalender/Details nebeneinander, Info neben dem Foto, Einstellungen zweispaltig | ✅ | ✅ | ✅ | Gratis |
| T2 | **Hochformat** bleibt voll nutzbar (Tablet hoch: schmale Leiste bzw. untere Leiste, alles untereinander) | ✅ | ✅ | ✅ | Gratis |
| T3 | **Handy quer**: Leiste ohne Beschriftung und scrollbar, Jahresleiste scrollt, Info-Blatt scrollt | ✅ | ✅ | ✅ | Gratis |
| T4 | **Touch-Modus** (automatisch/an/aus) mit größeren Knöpfen für Windows-Tablets | ✅ | ✅ | — (Android ist immer Touch) | Gratis |
| F33 | **Kalender** mit Vorschaubild pro Tag, Wärmefarben, Monatsleiste des Jahres, Jahres-Chips, „Heute“, Monatswechsel animiert | ✅ | ✅ | ✅ | Gratis |
| F34 | **Damals & heute**: dieselbe Woche aus allen Jahren nebeneinander | ✅ | ✅ | ✅ | Premium |
| F35 | **Bilderrahmen-Modus**: Vollbild, Überblenden, Ken-Burns, Uhr, Datum, „Vor X Jahren“, Bildschirm bleibt an, nur Favoriten wählbar | ✅ | ✅ | ✅ | Premium |
| F36 | **Diashow-Übergänge** Schieben, Überblenden, Zoom | ✅ | ✅ | ✅ | Premium (Schieben gratis) |
| F37 | Aus der Großansicht direkt in den Kalender springen | ✅ | ✅ | ✅ | Gratis |
| S22 | **AMOLED Schwarz** (echtes Schwarz für OLED-Tablets) | ✅ | ✅ | ✅ | Gratis |
| S23–S25 | **Pastell, Mono, Kaffee** | ✅ | ✅ | ✅ | Premium |
| S26–S28 | **Paket „Natur“**: Wald, Herbst, Bergsee | ✅ | ✅ | ✅ | Design-Paket |
| P1 | **Spar-Paket „Alle Pakete“** (Retro + Neon + Natur) | ✅ | `mc_pack_alle` | `pack_alle` | Einmalkauf |
| P2 | „NEU“-Abzeichen an neuen Skins und Premium-Funktionen im Shop | ✅ | ✅ | ✅ | – |
| A9 | Kacheln drücken sich beim Antippen leicht ein (Android), Kalendertage heben sich beim Überfahren (Windows) | ✅ | ✅ | ✅ | – |
| A10 | Monatswechsel im Kalender gleitet in Blätterrichtung | ✅ | ✅ | ✅ | – |
| A11 | Bilderrahmen: weiches Überblenden mit unscharfem Hintergrund | ✅ | ✅ | ✅ | – |

**Weitere Ideen für später:** Bilderrahmen mit Wetter oder Kalendertermin (bräuchte Internet bzw. Konto, ❓), Rückblick-Video exportieren (F32), geteilte Ansicht „Zwei Jahre vergleichen“ auf großen Tablets, Widget „An diesem Tag“ für den Android-Startbildschirm, Wallpaper-Wechsel mit Erinnerungen (Android), Bilderrahmen als Bildschirmschoner unter Windows.

## 1. Funktionen

| # | Idee | Status | Windows | Android | Gratis/Premium |
|---|---|---|---|---|---|
| F1 | **Snapchat-Export importieren**: `memories_history.json` lesen, Fotos/Videos per Medien-ID zuordnen, Uhrzeit und Ort aus dem Export | ✅ | ✅ | ✅ | Gratis |
| F2 | **Sticker/Text-Overlays** (`-overlay.png`) wie in Snapchat über Bild und Video legen, ein-/ausblendbar | ✅ | ✅ | ✅ | Gratis |
| F3 | **Beliebige Foto-Ordner** (Google Fotos, Dropbox, Kamera): Datum aus EXIF → Dateiname → Dateidatum | ✅ | ✅ | ✅ | Gratis |
| F4 | **Handy-Galerie** direkt (MediaStore) | ✅ | — | ✅ | Gratis |
| F5 | **Mehrere Bibliotheken + Ordner wechseln** (z. B. „Snapchat“, „Dropbox“, „Google Fotos“) | ✅ | ✅ | ✅ | 1 gratis, beliebig viele Premium |
| F6 | **Feed** nach Tagen, fester Tageskopf, Jahresleiste zum Springen | ✅ | ✅ | ✅ | Gratis |
| F7 | **Chronik**: Jahreskarten mit Monatsbalken, Klick springt in den Feed | ✅ | ✅ | ✅ | Gratis |
| F8 | **Rückblick**: „An diesem Tag“, aktivste Tage, zufällige Monate als Story-Karten | ✅ | ✅ | ✅ | Gratis |
| F9 | **Jahresrückblick „Wrapped“**: animierte Story mit Zahlen, Top-Tag, Top-Monat, Fotos | ✅ | ✅ | ✅ | Premium |
| F10 | **Karte**: offline Punkt-Karte, Zoom, Doppelklick zeigt die Snaps vom Ort | ✅ | ✅ | ✅ | Gratis |
| F11 | **Alben** = Ordner der Quelle, mit Zeitraum | ✅ | ✅ | ✅ | Gratis |
| F12 | **Suche**: „2020“, „Januar 2020“, „31.01.2020“, „Video“, „Sticker“, Ordnername | ✅ | ✅ | ✅ | Gratis |
| F13 | **Filter**: Fotos, Videos, mit Sticker, mit Ort, Favoriten | ✅ | ✅ | ✅ | Gratis |
| F14 | **Favoriten** (Herz), eigene Ansicht | ✅ | ✅ | ✅ | Gratis |
| F15 | **Großansicht**: Wischen/Pfeiltasten, Info-Leiste mit Datum, Ort, Datei, Mini-Karte | ✅ | ✅ | ✅ | Gratis |
| F16 | **Diashow** mit Ken-Burns-Zoom und Fortschrittsbalken | ✅ | ✅ | ✅ | Gratis (Tempo und Übergänge: Premium) |
| F17 | **Datum-Prüfer**: Fotos ohne Datum oder mit einem Datum, das nicht zum Ordnernamen passt (z. B. „(3. Aug. 2017)“), als Prüfliste | ✅ | ✅ | ✅ | Gratis anzeigen, Premium reparieren |
| F18 | **Datum reparieren**: Aufnahmedatum (EXIF) aus Export/Ordnername in JPGs schreiben | ✅ | ✅ | ✅ | Premium |
| F19 | **Sortiert kopieren**: Bibliothek nach `Jahr\Jahr-Monat Monatsname\` kopieren, Dateiname mit Datum und Uhrzeit | ✅ | ✅ | ✅ | Premium |
| F20 | **Duplikate finden** (gleicher Inhalt) | ✅ | ✅ | ✅ | Premium |
| F21 | **Statistik**: pro Jahr, Monat, Wochentag, Tageszeit, Fotos/Videos, Orte | ✅ | ✅ | ✅ | Grundzahlen gratis, Diagramme Premium |
| F22 | **Snapchat-Daten**: Chats als Sprechblasen, Freunde, Konto, Logins, Werbeprofil aus dem Export | ✅ | ✅ | ✅ | Gratis |
| F23 | **Aufs Handy** (WLAN-Freigabe mit QR-Code und Schlüssel, Videos spulbar) | ✅ | ✅ | — | Premium |
| F24 | **Vorschaubilder-Cache** (schnelles Scrollen) | ✅ | ✅ | ✅ (eigener Bildlader) | Gratis |
| F25 | Tastenkürzel (←/→, Leertaste, i, F, Esc, Strg+1…7, F1-Hilfe) | ✅ | ✅ | — | Gratis |
| F26 | Einführung beim ersten Start (3 Schritte) | ✅ | ✅ | ✅ | Gratis |
| F27 | DE/EN | ✅ | ✅ | ✅ | Gratis |
| F28 | Gesichter erkennen / Personen-Alben | ⏳ | | | ❓ braucht Entscheidung: lokales ML-Modell (+ ~10 MB), Datenschutz-Hinweis |
| F29 | Text in Bildern suchen (OCR) | ⏳ | | | ❓ ML Kit (Android) / Tesseract (Windows) |
| F30 | Online-Karte mit OSM-Kacheln | 🟡 | ✅ | ⏳ | Gratis. Auf Android erst mit eigenem Kachel-Dienst, sonst verletzt starke Nutzung die OSM-Regeln |
| F31 | Cloud-Sync zwischen Handy und PC | ⏳ | | | ❓ braucht Server, widerspricht „alles lokal“ |
| F32 | Video-Collage / Rückblick als Video exportieren | ⏳ | | | Premium, später |

## 2. Designs & Skins

| # | Skin | Status | Gratis/Premium |
|---|---|---|---|
| S1 | **Sonnengelb** (dunkel, Standard) | ✅ | Gratis |
| S2 | **Hell** | ✅ | Gratis |
| S3–S12 | Mitternacht, Ozean, Sonnenuntergang, Graphit, Aurora, Neon, Kirschblüte, Sand, Winter, Frühling | ✅ | Premium (30 s Live-Vorschau gratis) |
| S13–S15 | **Paket „Retro Film“**: Polaroid, Kodak Gold, Super 8 (Körnung, Rahmen, warme Farben) | ✅ | Design-Paket (Einzelkauf) |
| S16–S18 | **Paket „Neon Nacht“**: Cyber, Vaporwave, Club | ✅ | Design-Paket (Einzelkauf) |
| S19 | Eigene Akzentfarbe | ✅ | Premium |
| S20 | Kachelgröße (4 Stufen), Ecken rund/eckig, kompakte Tagesköpfe | ✅ | Gratis |
| S21 | Saisonale Skins automatisch (Winter im Dezember …) | ✅ 1.1.0 | Premium |

## 3. Shop & Monetarisierung (nur Store-Käufe, keine Zufallsinhalte)

| Produkt | Android (Play Billing) | Windows (Microsoft Store Add-on) | Inhalt |
|---|---|---|---|
| Premium für immer | `premium_unlock` (Einmalkauf) | `mc_lifetime` | alle Premium-Funktionen + Premium-Skins |
| Premium Abo | `premium_abo` (Basis-Abos `monatlich`, `jaehrlich`) | `mc_premium_monat`, `mc_premium_jahr` | wie oben |
| Paket „Retro Film“ | `pack_retro` | `mc_pack_retro` | 3 Skins |
| Paket „Neon Nacht“ | `pack_neon` | `mc_pack_neon` | 3 Skins (in Premium enthalten) |
| Paket „Natur“ (1.1.0) | `pack_natur` | `mc_pack_natur` | 3 Skins |
| Alle Pakete (1.1.0) | `pack_alle` | `mc_pack_alle` | Retro + Neon + Natur |

- Grundfunktionen (Import, Feed, Chronik, Rückblick, Karte, Großansicht, Datum-Prüfer anzeigen) bleiben **immer kostenlos**.
- Preise kommen nur aus dem Store, in der App stehen keine festen Preise.
- „Käufe wiederherstellen“, Abo verwalten, Kauf ausstehend: wie bei Screenshot Sorting Pro.
- Windows Setup/Portable: Gratisfunktionen; Premium gibt es nur in der Microsoft-Store-Fassung (Shop zeigt dann einen Link zur Store-Seite).
- ❓ Preise in Play Console/Partner Center setzt Marcel (Vorschlag: Abo 1,99 €/Monat, 9,99 €/Jahr, Lifetime 14,99 €, Pakete 1,99 €, Alle Pakete 3,99 €).

## 4. Vorschau & Schaufenster

| # | Idee | Status |
|---|---|---|
| V1 | Premium-Schaufenster: jede Premium-Funktion mit kleiner Animation | ✅ |
| V2 | Skins 30 Sekunden live ausprobieren, Countdown oben | ✅ |
| V3 | Statistik ohne Premium verschwommen mit Hinweis | ✅ |
| V4 | Demo-Bibliothek ohne eigene Fotos (erzeugte Beispielbilder), damit man alles sofort sieht | ✅ |

## 5. Animationen

| # | Animation | Status |
|---|---|---|
| A1 | Kacheln blenden beim Laden weich ein, Hover-Zoom | ✅ |
| A2 | Seitenwechsel gleitend | ✅ |
| A3 | Ken-Burns in Diashow und Story-Karten | ✅ |
| A4 | Wrapped-Story: Zahlen zählen hoch, Karten wischen | ✅ |
| A5 | Import-Ring mit Fortschritt und Laufband der zuletzt gefundenen Bilder | ✅ |
| A6 | Konfetti nach dem ersten Import / nach dem Kauf | ✅ |
| A7 | Chronik-Balken wachsen beim Öffnen | ✅ |
| A8 | Bewegung reduzieren (Systemeinstellung + Schalter) | ✅ |

## 6. Verbesserungen gegenüber der ersten Memories-Seite

| Vorher (Memories.html) | Snap Chronik |
|---|---|
| Daten fest in der Seite eingebaut, nur für einen Export | Import beliebiger Ordner, mehrere Bibliotheken |
| Vorschaubilder per Python-Skript | eingebauter Cache |
| Server als PowerShell-Skript | eingebaute „Aufs Handy“-Freigabe |
| Datumsprüfung per Skript | Datum-Prüfer + Reparieren in der App |
| Sortieren per .bat | „Sortiert kopieren“ in der App |
| kein Android | native Android-App |
