# Snap Chronik – Android-Arbeitsprojekt 1.2.4 (7)

Dieses Projekt ist die am 22.11.2026 aktualisierte Arbeitskopie von AndroidStudioProjects/Snap Chronik 1.2.3. Es enthält das vollständige Kotlin-/Compose-Projekt. Das Original wurde nicht geändert.

Öffnen: diesen Ordner in Android Studio auswählen, Android SDK 36 und ein passendes JDK (hier JDK 21) verwenden. Gradle lädt die projektierten Versionen über Google/Maven Central. Keine Abhängigkeiten wurden für den lokalen Cache herabgestuft.

Prüfen und Debug-APK bauen: PRUEFEN_UND_APK_BAUEN.bat. Die Prüfungen müssen erfolgreich sein, bevor eine APK nach ../Release Builds/V1.2.4 kopiert wird. Release-Builds behalten den verpflichtenden Prüfablauf. Ein Release-AAB lässt sich anschließend mit gradlew.bat bundleRelease bauen; ohne eingerichtete Signierung ist es nicht für einen Store-Upload vorbereitet.

Stand dieser Sitzung: fünf Datums-Tests bestanden. Vollständiger Build, neue UI-Prüfungen und Gerätetest stehen wegen fehlender lokaler Abhängigkeiten/gesperrter Downloads aus. Details in ../UPDATE_1.2.4.md. Schlüssel, keystore.properties und lokale SDK-Pfade gehören nicht in Quellcodepakete.
