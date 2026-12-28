# Snap Chronik 1.4.0 – Patch Notes

Stand: 27.11.2026 · Android versionCode 9 / versionName 1.4.0 · Windows 1.4.0 (Portable + MSIX 1.4.0.0)

## Beide Plattformen
- **8 Sprachen:** Deutsch, Englisch, Spanisch, Französisch, Italienisch, Niederländisch, Polnisch, Portugiesisch (523 Texte je Sprache, gemeinsame Quelle `shared/i18n/`). Englisch ist die Rückfallsprache.
- **„Sprache & Land“ beim ersten Start:** Vorauswahl nach Gerät, Land frei wählbar (Datum, Wochentage, Monate, Zahlen nach Sprache + Land), später in den Einstellungen änderbar.
- **Gedrückt halten und ziehen** markiert mehrere Fotos/Videos am Stück (wie in einer Galerie); Ziehen über bereits markierte wählt ab; Rand-Autoscroll.
- **Feedback & Ideen:** Dialog mit Art (Verbesserungsvorschlag, Fehler, Lob, Frage), Nachricht, optionaler Antwort-Adresse und optionalen Geräte-Infos (ohne persönliche Daten). Öffnet das E-Mail-Programm an flondy.dev@gmail.com mit Betreff „[Snap Chronik Version] Art“.
- **App bewerten, App teilen, Über Snap Chronik** (Links zu Flondy.Dev, Flondy Store, Google Play, App Store, Linktree, Telegram, Instagram, TikTok, YouTube, Impressum, Nutzungsbedingungen, Datenschutz). Fußzeile „© 2019–2026 Flondy Dev. · flondy.dev@gmail.com“.
- Dazu aus 1.3 im Paket: Snap-Feed (TikTok-Stil), Video-Gesten wie Cine Wave, Alben, Sortieren, laufender Ordnerabgleich.

## Android
- Seitenleiste mit allen Bereichen und Werkzeugen jetzt auch am Handy (☰ oben links, Wischen vom Rand); untere Leiste auf 4 Tabs (Fotos, Favoriten, Kalender, Rückblick).
- Android 13+: App-Sprache wird an das System übergeben (`locales_config.xml`, LocaleManager) – auch in den System-Einstellungen der App wählbar.
- Bewertung: offizielles In-App-Review von Google Play, nur nach einem Erfolgsmoment, frühestens 3 Tage nach dem ersten Start, ab 5 Starts, höchstens alle 60 Tage.
- „Entwickler unterstützen“: drei Danke-Kaffees über Google Play Billing (verbrauchbar, schalten nichts frei; Preise kommen aus Google Play). Keine PayPal-/Patreon-Links in der Android-App.
- Snap-Feed im Querformat am Handy: kompakte Seitenknöpfe (nichts mehr unter der Statusleiste).
- Layout-Check vor jedem Release: 7 Geräte, zusätzlich Sprache-&-Land-Auswahl, Seitenleiste, Snap-Feed und alle 8 Sprachen.

## Windows
- Feedback-Bereich in den Einstellungen (Feedback, Bewerten, Teilen, Unterstützen, Über).
- „Entwickler unterstützen“ mit Patreon und PayPal (nur Desktop), „Über“ zusätzlich mit Downloads.
- „App teilen“ kopiert den Store-Link in die Zwischenablage.

## Tests
- Android: Unit- und Oberflächentests (Robolectric) inkl. SelectionTest (gedrückt halten + ziehen), I18nTest, DrawerTest, ReelsTest, VideoGesturesTest, CoreTest (Bewertungsregel, Feedback-Mail, keine PayPal/Patreon-Links), Layout-Check.
- Windows: selftest (42), e2e, e2e_120/121/122/130/130_video/140 (Sprache & Land, alle 8 Sprachen, Feedback/Über/Unterstützen DE+PL, Ziehen-Markieren).
