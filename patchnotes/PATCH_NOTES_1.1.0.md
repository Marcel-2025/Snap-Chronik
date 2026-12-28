# Memo Chronik 1.1.0 – Patch Notes „Tablet & Querformat“

Datum: 18.11.2026 · Entwickler: Flondy Dev. · erstellt mit Claude Code

Schwerpunkt dieser Version sind Tablets: Im Querformat stehen Ansichten nebeneinander, das Hochformat funktioniert weiter. Dazu kommen ein Kalender, neue Premium-Funktionen, 7 neue Skins und zwei neue Shop-Angebote. Die Grundfunktionen bleiben gratis, Käufe gibt es weiterhin nur über die Stores und ohne Zufallsinhalte.

## Android 1.1.0 (versionCode 2, dev.flondy.snapchronik)

### Tablet und Querformat
- **Tablet quer:** Kalender links, Tagesdetails rechts. Die Info zum Foto erscheint als Seitenleiste neben dem Bild. Die Einstellungen sind zweispaltig.
- **Tablet hoch:** Seitenleiste mit Beschriftung, Inhalte untereinander.
- **Handy quer:** Die Seitenleiste zeigt nur Symbole und scrollt. Die Jahresleiste im Feed scrollt, sobald sie zu eng wird. Info-Blatt, Einführung und Startbildschirm lassen sich scrollen.
- Die Ausrichtung ist nicht gesperrt. Die App wechselt frei zwischen Hoch- und Querformat und behält dabei ihren Zustand.

### Neue Funktionen
- **Kalender (gratis):** Monatsraster mit Vorschaubild pro Tag, Wärmefarben nach Anzahl der Fotos, Monatsleiste des Jahres, Jahres-Chips, „Heute“-Knopf und Tagesansicht mit allen Fotos. Der Kalender ist jetzt in der unteren Leiste; die Karte liegt unter „Mehr“.
- **Damals & heute (Premium):** dieselbe Woche aus allen früheren Jahren, nebeneinander.
- **Bilderrahmen-Modus (Premium):** Vollbild mit Überblenden und Ken-Burns, unscharfer Hintergrund für Hoch- und Querfotos, Uhr, Datum, „Vor X Jahren“ und Album. Der Bildschirm bleibt an. Optional nur Favoriten, Uhr ein- und ausschaltbar.
- **Diashow-Übergänge (Premium):** Schieben, Überblenden, Zoom.
- **Saison-Design (Premium):** wechselt automatisch – Winter, Frühling, Sonnenuntergang, im Herbst „Herbst“ (mit Natur-Paket), sonst „Sand“.
- Aus der Foto-Info direkt zum Tag im Kalender springen.

### Designs und Shop
- **7 neue Skins:** AMOLED Schwarz (gratis), Pastell, Mono, Kaffee (Premium), dazu das neue Paket **Natur** mit Wald, Herbst, Bergsee. Insgesamt sind es jetzt 25 Skins.
- **Neue Produkte:** `pack_natur` und das Spar-Paket `pack_alle` (Retro + Neon + Natur).
- Neue Skins und Premium-Funktionen tragen im Shop ein „NEU“-Abzeichen.

### Animationen
- Kacheln drücken sich beim Antippen leicht ein.
- Der Monatswechsel im Kalender gleitet in Blätterrichtung.
- Der Bilderrahmen blendet weich über.
- „Bewegung reduzieren“ gilt für alle neuen Animationen.

### Getestet
- 8 Kern-Tests mit denselben Fällen wie unter Windows.
- Robolectric-Durchlauf mit je 24 Aufnahmen in 4 Formaten: Handy hoch 411×891 dp, Handy quer 891×411 dp, Tablet quer 1280×800 dp, Tablet hoch 800×1280 dp.
- Debug-APK und Release-AAB sind gebaut. Das AAB ist nicht signiert.

### Noch nicht auf einem echten Gerät geprüft
- Drehen auf echtem Gerät
- Bilderrahmen über längere Zeit (Bildschirm bleibt an)
- Neue Käufe `pack_natur` und `pack_alle`: Die Produkte sind in der Play Console noch nicht angelegt.

## Windows 1.1.0 (Setup + Portable)

### Tablet und Querformat
- **Touch-Modus** mit den Stufen automatisch, an und aus. „Automatisch“ erkennt Touch-Bildschirme und vergrößert Knöpfe, Chips und Navigation.
- **Hochformat-Bildschirme** und Tablets hoch (821–1199 px): Die Navigation wird zur schmalen Symbolleiste, Kalender und Einstellungen stehen untereinander. Bei schmaleren Fenstern erscheint die untere Leiste.
- **Querformat mit wenig Höhe:** Die Symbolleiste ist kompakt, die Kopfzeile wird verkleinert. Die Info zum Foto steht neben dem Bild statt darunter.
- **Großes Querformat:** Kalender und Tag nebeneinander, Einstellungen zweispaltig.

### Neue Funktionen
- Alles aus der Android-Liste: Kalender, Damals & heute, Bilderrahmen, Diashow-Übergänge, Saison-Design, Sprung in den Kalender.
- **Bilderrahmen:** startet im Vollbild und hält den Bildschirm wach (Wake Lock). Beenden mit Klick, Esc oder Leertaste. Ideal für einen zweiten Bildschirm.
- **Kalender:** Bild auf und Bild ab blättern die Monate.

### Designs und Shop
- Dieselben 7 neuen Skins wie unter Android.
- Neue Microsoft-Store-Add-ons `mc_pack_natur` und `mc_pack_alle`.
- Premium-Hinweise zeigen jetzt immer die passende Funktion.

### Getestet
- 34 Selbsttests.
- Playwright-Klick-Durchlauf durch alle Ansichten in 1440×900, Tablet quer 1280×800, Tablet hoch 800×1280, Handy quer 891×411 und Handy hoch 412×880, ohne Fehler in der Oberfläche.
- Käufe des Natur-Pakets und von Premium mit dem Test-Store geprüft.

### Noch nicht geprüft
- Echter Windows-PC und echtes Windows-Tablet: Touch-Erkennung, Vollbild, Wake Lock
- MSIX und echte Store-Käufe: `MCStore.exe` ist noch nicht eingebunden.
- Die EXEs sind nicht signiert.

---

## Google Play – Versionshinweise 1.1.0 (versionCode 2)

<de-DE>
Memo Chronik 1.1.0 – Tablet & Querformat
• Für Tablets optimiert: Querformat mit Ansichten nebeneinander, Hochformat geht weiter
• Neu: Kalender mit Vorschaubildern und Wärmefarben
• Premium: Damals & heute – dieselbe Woche aus allen Jahren
• Premium: Bilderrahmen-Modus mit Uhr
• Premium: Diashow-Übergänge und Saison-Design
• 7 neue Skins, darunter AMOLED Schwarz gratis
• Neues Paket Natur und Spar-Paket „Alle Pakete“
</de-DE>
<en-US>
Memo Chronik 1.1.0 – Tablet & landscape
• Optimised for tablets: landscape with side-by-side views, portrait still works
• New: calendar with thumbnails and heat colours
• Premium: Then & now – the same week from every year
• Premium: photo frame mode with clock
• Premium: slideshow transitions and seasonal design
• 7 new skins, including free AMOLED Black
• New Nature pack and “All packs” bundle
</en-US>

Gezählt: de-DE 421 Zeichen, en-US 399 Zeichen (Grenze 500).

## Microsoft Store – Neuigkeiten in dieser Version

Memo Chronik 1.1.0 – Tablet & Querformat.
Optimiert für Windows-Tablets und Hochformat-Bildschirme, mit Touch-Modus für größere Knöpfe. Neu ist der Kalender mit Vorschaubildern und Wärmefarben. Mit Premium kommen dazu: Damals & heute (dieselbe Woche aus allen Jahren), Bilderrahmen-Modus mit Uhr, Diashow-Übergänge und Saison-Design. 7 neue Skins, darunter AMOLED Schwarz gratis, außerdem das Paket Natur und das Spar-Paket „Alle Pakete“.

Gezählt: 438 Zeichen.
