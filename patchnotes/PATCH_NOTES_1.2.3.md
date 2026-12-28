# Snap Chronik – Patch Notes Android 1.2.3 (vc 6) / Windows 1.2.2

Stand 21.11.2026 · Flondy Dev.

**Anlass (Marcel, 21.11.2026 00:54):** „Beim Bilder anschauen kann man nicht rechts und links swipen zum nächste Bild das geht in anderen Apps immer“

## Ursache
- Android: Die Zoom-Erkennung der Großansicht (`detectTransformGestures`) fing jede Fingerbewegung ab – auch ungezoomt mit einem Finger. Dadurch kam das Wischen nie beim Bild-Blätterer (HorizontalPager) an. Bei Videos fing der eingebaute Regler des PlayerView die Berührungen ab.
- Windows: Wischen ging nur per Touch; mit Maus oder Touchpad nicht.

## Behoben
- **Android 1.2.3:** Ein Finger wischt jetzt zum nächsten/vorigen Bild (Bild folgt dem Finger). Zoomen mit zwei Fingern oder Doppeltippen; im gezoomten Bild verschieben, am Bildrand weiterwischen = nächstes Bild. Videos ohne den alten Regler: Tippen zeigt Wiedergabe/Pause und eine Zeitleiste, Doppeltippen = Wiedergabe/Pause, Wischen funktioniert.
- **Windows 1.2.2:** In der Großansicht zusätzlich mit gedrückter Maus ziehen und mit zwei Fingern auf dem Touchpad wischen (Touch wie bisher).

## Tests
- Android: neuer UI-Test `SwipeTest` (wischen links, links, rechts → Bild 2, 3, 2) – mit dem alten Code schlägt er fehl, mit dem neuen besteht er. 11/11 Kern-Tests, Layout-Check 0 Fundstellen auf 7 Profilen.
- Windows: 39/39 Selbsttests, Klick-Durchlauf `tests/e2e_122.js` (Maus ziehen, Touchpad, senkrecht ohne Wechsel) ohne Fehler.

**Nicht geprüft:** echtes Handy (Gefühl beim Zoomen/Wischen, Video-Bedienung), echtes Windows-Touchpad.
