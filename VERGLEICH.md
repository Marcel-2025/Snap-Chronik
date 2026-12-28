# Snap Chronik 1.1.0 – Vergleich Windows und Android

Stand 18.11.2026 (1.1.0). Legende:
- ✅ eingebaut und automatisch getestet (Selbsttest, Klick-Durchlauf mit Screenshots)
- 🟢 eingebaut, aber auf einem echten Gerät noch nicht geprüft
- — auf dieser Plattform nicht sinnvoll

**Windows** = Electron 33. Getestet mit 34 Selbsttests und einem Klick-Durchlauf der echten App (Linux/Xvfb) in 1440×900, Tablet quer 1280×800, Tablet hoch 800×1280, Handy quer 891×411 und Handy hoch 412×880, nicht auf Windows selbst.
**Android** = Kotlin + Jetpack Compose. Getestet mit 8 Kern-Tests und einem Robolectric-Klick-Durchlauf (24 Aufnahmen je Format) in Handy hoch (411×891 dp), Handy quer (891×411 dp), Tablet quer (1280×800 dp) und Tablet hoch (800×1280 dp), ohne Emulator und ohne echtes Gerät.

## Funktionen

| Funktion | Windows | Android | Hinweis |
|---|---|---|---|
| Snapchat-Export einlesen (memories_history.json, Uhrzeit, Ort) | ✅ | 🟢 | Android: Logik per Test geprüft, Einlesen über Ordnerfreigabe (SAF) nicht auf einem Gerät |
| Sticker/Text-Overlays über Bild und Video | ✅ | ✅ | |
| Beliebige Ordner: EXIF → Video → Dateiname → Ordnername → Dateidatum | ✅ | 🟢 | |
| Handy-Galerie (MediaStore) | — | 🟢 | |
| Mehrere Bibliotheken, Ordner wechseln | ✅ | ✅ | 1 gratis, beliebig viele mit Premium |
| Feed nach Tagen + Jahresleiste | ✅ | ✅ | |
| Chronik (Jahreskarten, Monatsbalken) | ✅ | ✅ | |
| Rückblick: An diesem Tag, aktivste Tage, zufällige Monate | ✅ | ✅ | |
| Jahresrückblick „Wrapped“ (Premium) | ✅ | ✅ | |
| Karte offline mit Ortsnamen (GeoNames) | ✅ | ✅ | |
| Online-Karte (OpenStreetMap-Kacheln) | ✅ | — | Android ohne eigenen Kachel-Dienst nicht erlaubt (OSM-Nutzungsregeln) |
| Alben aus Ordnernamen | ✅ | ✅ | |
| Suche (Datum, Monat, Typ, Ordner) | ✅ | ✅ | gleiche Logik, gleiche Tests |
| Filter Fotos/Videos/Sticker/Ort/Favoriten | ✅ | ✅ | |
| Favoriten | ✅ | ✅ | |
| Großansicht: Wischen, Zoom, Video, Info, Mini-Karte | ✅ | ✅ | Android-Video (Media3) nicht auf einem Gerät abgespielt |
| Diashow mit Ken-Burns | ✅ | ✅ | |
| Datum-Prüfer (kein Datum / passt nicht zum Ordner / markierte Ordner) | ✅ | ✅ | |
| Datum reparieren (EXIF schreiben, Premium) | ✅ | 🟢 | Windows mit Sicherungskopie. Android nur für Ordner-Bibliotheken (Schreibrecht) |
| Sortiert kopieren nach Jahr/Monat (Premium) | ✅ | 🟢 | |
| Duplikate finden (Premium) | ✅ | 🟢 | |
| Statistik (Grundzahlen gratis, Diagramme Premium) | ✅ | ✅ | |
| Snapchat-Daten (Konto, Freunde, Chats, Werbeprofil) | ✅ | 🟢 | Android nur mit echtem Export prüfbar |
| Aufs Handy (WLAN-Freigabe mit QR-Code, Premium) | ✅ | — | Handy-Ansicht im Browser getestet |
| Teilen | — | 🟢 | |
| Im Ordner zeigen / Öffnen | ✅ | — | |
| Tastenkürzel + F1-Hilfe | ✅ | — | |
| Einführung (3 Schritte) | ✅ | ✅ | |
| Demo-Bibliothek | ✅ | ✅ | |
| Deutsch / Englisch | ✅ | ✅ | |
| Handy-/Tablet-Layout | ✅ | ✅ | Windows-Fenster wird ab 820 px schmal zur Handy-Ansicht |

## Neu in 1.1.0

| Funktion | Windows | Android | Hinweis |
|---|---|---|---|
| Tablet quer: Kalender/Details, Info und Einstellungen nebeneinander | ✅ | ✅ | |
| Tablet hoch | ✅ | ✅ | Windows: schmale Leiste ab 821 px, darunter untere Leiste |
| Handy quer | ✅ | ✅ | Leiste ohne Beschriftung, scrollbar |
| Touch-Modus (größere Knöpfe) | ✅ | — | Android ist immer Touch |
| Kalender mit Vorschaubildern und Wärmefarben | ✅ | ✅ | |
| Damals & heute (Premium) | ✅ | ✅ | |
| Bilderrahmen-Modus (Premium) | ✅ | ✅ | Bildschirm bleibt an: Android `keepScreenOn`, Windows Wake Lock, nicht auf Gerät geprüft |
| Diashow-Übergänge Schieben/Überblenden/Zoom (Premium) | ✅ | ✅ | |
| Saison-Design (Premium) | ✅ | ✅ | gleiche Regel, gleiche Tests |
| Aus der Großansicht in den Kalender | ✅ | ✅ | |

## Skins (25, gemeinsame Datei `skins.json`)

| Skin | Paket | Windows | Android |
|---|---|---|---|
| Sonnengelb, Hell, AMOLED Schwarz (neu) | Gratis | ✅ | ✅ |
| Mitternacht, Ozean, Sonnenuntergang, Graphit, Aurora, Neon, Kirschblüte, Sand, Winter, Frühling, Pastell, Mono, Kaffee (neu) | Premium | ✅ | ✅ |
| Polaroid (Rahmen), Kodak Gold, Super 8 (Körnung) | Retro Film | ✅ | ✅ |
| Cyber, Vaporwave, Club (Glühen) | Neon Nacht, in Premium enthalten | ✅ | ✅ |
| Wald, Herbst, Bergsee (neu) | Natur | ✅ | ✅ |
| Saison-Design | Premium | ✅ | ✅ |
| 30-Sekunden-Vorschau ohne Kauf | – | ✅ | ✅ |
| Eigene Akzentfarbe | Premium | ✅ (freie Farbwahl) | ✅ (8 Farben) |

## Shop

| Angebot | Windows (Microsoft Store Add-on) | Android (Google Play) | Status |
|---|---|---|---|
| Premium für immer | `mc_lifetime` | `premium_unlock` | 🟢 Windows mit Test-Store (`SC_STORE_TEST=1`) geprüft. Echte Produkte noch nicht angelegt |
| Premium Abo monatlich | `mc_premium_monat` | `premium_abo` / Basis-Abo `monatlich` | 🟢 |
| Premium Abo jährlich (7 Tage Test möglich) | `mc_premium_jahr` | `premium_abo` / Basis-Abo `jaehrlich` | 🟢 |
| Paket Retro Film | `mc_pack_retro` | `pack_retro` | 🟢 |
| Paket Neon Nacht | `mc_pack_neon` | `pack_neon` | 🟢 |
| Paket Natur (neu) | `mc_pack_natur` | `pack_natur` | 🟢 Windows mit Test-Store gekauft |
| Alle Pakete (neu) | `mc_pack_alle` | `pack_alle` | 🟢 |
| Käufe wiederherstellen, Abo verwalten | ✅ | 🟢 | |

Setup und Portable für Windows enthalten alle Gratis-Funktionen. Käufe gibt es nur in der Microsoft-Store-Fassung (MSIX mit `MCStore.exe`).

## Animationen

| Animation | Windows | Android |
|---|---|---|
| Kacheln blenden weich ein | ✅ | ✅ |
| Seitenwechsel gleitend | ✅ | ✅ |
| Ken-Burns (Diashow, Story-Karten) | ✅ | ✅ |
| Wrapped: Zahlen zählen hoch, Fortschrittsbalken | ✅ | ✅ |
| Einlese-Ring mit Prozent und Laufband | ✅ | ✅ |
| Konfetti nach Import und Kauf | ✅ | ✅ |
| Chronik-Balken wachsen | ✅ | ✅ |
| Shop: Glanz über dem Banner, schwebende Symbole | ✅ | ✅ |
| Kalender: Monatswechsel gleitet in Blätterrichtung | ✅ | ✅ |
| Bilderrahmen: Überblenden mit unscharfem Hintergrund | ✅ | ✅ |
| Kachel drückt sich ein / Kalendertag hebt sich | ✅ | ✅ |
| Diashow-Übergänge | ✅ | ✅ |
| Bewegung reduzieren | ✅ | ✅ |
