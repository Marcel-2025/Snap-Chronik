# Snap Chronik 1.5.0 (Android versionCode 16, Windows 1.5.0, MSIX 1.5.0.0)

Datum: 18.12.2026

## Anlass
Marcel (16:32): Prompt `PROMPT_Flondy_Alle_Apps_Update.md` komplett umsetzen (Teilen mit Belohnungen und XP, fertige Werbung, Teilen und Bewerten nach Erfolgsmomenten).
Marcel (20:10): „Ja klingt gut so machen wir das aber wir brauchen noch mehr nützliche Funktionen für beides und der Nutzer soll sehen können was er alles machen kann mit interaktiver Anleitung beim benutzen Tipps und Tricks“

## Android
- Teilen und Belohnungen: XP für Teilen (20), Story (30), Karte (10), Einladung (25), Serienbonus; höchstens 5 Belohnungen pro Tag. 6 Ränge (Fan bis Legende), 12 Erfolge.
- Premium Testzeit als Belohnung: erstes Teilen 24 Stunden, Rang 3 drei Tage, Rang 5 sieben Tage; höchstens 14 Tage pro Jahr.
- Neues Teilen Fenster mit Rangleiste und drei Bereichen: Teilen, fertige Werbung, Flondy Apps. Karten als Feed, Story oder Funktions Karte, Kartenstile (Standard, Gold, Neon, Legende), Hinweis #Werbung zuschaltbar.
- Ziele: WhatsApp und WhatsApp Status, Instagram und Instagram Story, Facebook und Facebook Story, X, Snapchat, Threads, Telegram und weitere.
- Fertige Werbung: Bilder aus der App und aktuelle Motive von flondy.github.io, speichern oder teilen.
- Freunde einladen: persönlicher Link über Google Play, Eingeladene bekommen 3 Tage Premium.
- Teilen Hinweis nach Erfolgsmomenten (Scan fertig, Album erstellt, Rückblick angesehen); Bewertung hat Vorrang. Nach 3 Mal Wegklicken 7 Tage Pause.
- Was kann Snap Chronik?: 15 Funktionen mit Erklärung und Tipp, ein Tipp öffnet die Funktion direkt.
- Tipps beim Benutzen: je Bereich einmal eine Tipp Blase, abschaltbar und zurücksetzbar.
- An diesem Tag: Erinnerungen von heute vor Jahren oben in Fotos, ausblendbar.
- Speicherplatz: Größe je Jahr, Fotos und Videos, größte Dateien.
- Einstellungen: neue Abschnitte „Teilen und Belohnungen“ und „Hilfe“.

## Windows
- Dieselben Funktionen wie Android: Teilen und Belohnungen, XP, Ränge, Erfolge, Premium Testzeit, Teilen Fenster mit Werbung und Funktions Karten, Ziele Facebook, X und Threads.
- Was kann Snap Chronik?, Tipps beim Benutzen, An diesem Tag, Speicherplatz.
- Bewerten direkt im Microsoft Store nach Erfolgsmomenten.
- Entwickler unterstützen über den Microsoft Store: drei Danke Geschenke (1,99 €, 4,99 €, 9,99 €) als Add ons; außerhalb des Stores weiter PayPal und Patreon.
- Fertige Werbung speichern nach Bilder\Flondy\Snap Chronik\Werbung.
- Store Paket enthält jetzt MCStore.exe und SCTip.exe.

## Sprachen
- 840 Texte in 8 Sprachen (DE, EN, ES, FR, IT, NL, PL, PT), keine fehlenden.

## Geprüft
- Android: Unit Tests inklusive QuestTest, GuideTest, ShareTest, SelectionTest; Layout Check mit neuen Bildschirmen (teilen, belohnungen, funktionen, speicherplatz, teilen_hinweis) ohne Fundstellen; Release signiert mit demselben Zertifikat.
- Windows: selftest 52/52, e2e_150 ohne Fehler.
- Nicht auf echtem Gerät geprüft: Kauf der Danke Geschenke (SCTip.exe), Install Referrer, Story Intents von Instagram und Facebook.
