package dev.flondy.snapchronik.core

import dev.flondy.snapchronik.data.MItem

/**
 * 1.5.0: „Was kann Snap Chronik?“ – alle Funktionen mit Tipp und Sprungziel, dazu die interaktiven Tipps beim ersten Besuch
 * eines Bereichs. Gleiche Liste wie Windows renderer/lib/guide.js. Ziel = Ansicht (feed, cal, …) oder Aktion (share, private, quest, reels, frame, storage, random).
 */
object Guide {
    data class Entry(val key: String, val icon: String, val title: String, val text: String, val tip: String, val target: String)
    val ENTRIES = listOf(
        Entry("feed", "🗓️", "Zeitreise nach Tagen", "Alle Fotos und Videos nach Tagen, mit Filtern für Fotos, Videos, Hochformat und Querformat.", "Tipp: Mit Kompakt siehst du viel mehr auf einmal. Die Zeitleiste kannst du oben ausschalten.", "feed"),
        Entry("onthisday", "🎂", "An diesem Tag", "Oben im Feed erscheint, was du heute vor einem oder mehreren Jahren erlebt hast.", "Tipp: Tippe auf die Karte „An diesem Tag“, um alle Bilder von damals als Diashow zu sehen.", "feed"),
        Entry("favs", "❤️", "Favoriten", "Deine Lieblingsbilder an einem Ort.", "Tipp: In der Großansicht genügt ein Tipp auf das Herz.", "favs"),
        Entry("cal", "📅", "Kalender", "Jeder Tag mit Vorschaubild, dazu Damals und heute aus allen Jahren.", "Tipp: Tippe auf einen Tag, um nur die Bilder dieses Tages zu sehen.", "cal"),
        Entry("back", "🎬", "Rückblick", "An diesem Tag, aktivste Tage und dein Jahresrückblick als Story.", "Tipp: Der Jahresrückblick läuft wie eine Story, rechts antippen geht weiter.", "back"),
        Entry("chron", "📚", "Chronik", "Alle Jahre auf einen Blick mit Monatsbalken.", "Tipp: Ein Monatsbalken springt direkt zu diesem Monat im Feed.", "chron"),
        Entry("map", "🗺️", "Karte", "Alle Fotos mit Ort auf der Karte, Ortsnamen auch offline.", "Tipp: Ein Punkt auf der Karte zeigt alle Bilder von diesem Ort.", "map"),
        Entry("albums", "🖼️", "Alben", "Eigene Alben und Alben aus deinen Ordnern.", "Tipp: Halte ein Bild gedrückt, wähle mehrere aus und lege daraus ein Album an.", "albums"),
        Entry("check", "🔎", "Datum prüfen", "Findet Bilder ohne Datum oder mit falschem Datum und repariert es.", "Tipp: Repariere das Datum, damit die Bilder auch in anderen Apps richtig sortiert sind.", "check"),
        Entry("storage", "💾", "Speicherplatz", "Zeigt, wie viel Platz deine Fotos und Videos belegen, und die größten Dateien.", "Tipp: Große Videos findest du hier am schnellsten, wenn du Platz brauchst.", "storage"),
        Entry("trash", "🗑️", "Papierkorb", "Gelöschte Bilder und Videos landen erst im Papierkorb und lassen sich wiederherstellen.", "Tipp: Erst wenn du den Papierkorb leerst, werden die Dateien wirklich gelöscht.", "trash"),
        Entry("private", "🔒", "Privater Bereich", "Bilder aus allen Ansichten ausblenden, geschützt mit PIN.", "Tipp: Die Originale bleiben in der Galerie, sie werden nur in Snap Chronik ausgeblendet.", "private"),
        Entry("reels", "▶️", "Snap-Feed", "Deine Fotos und Videos im Vollbild zum Durchwischen.", "Tipp: Nach oben wischen zeigt die nächste Erinnerung.", "reels"),
        Entry("frame", "🖼️", "Bilderrahmen", "Dein Gerät wird zum digitalen Bilderrahmen mit Uhr.", "Tipp: Ideal für ein altes Tablet am Ladekabel.", "frame"),
        Entry("random", "🎲", "Zufällige Erinnerung", "Zeigt dir ein zufälliges Bild aus all deinen Jahren.", "Tipp: Perfekt, wenn du nicht weißt, wo du anfangen sollst.", "random"),
        Entry("share", "📤", "Teilen und Belohnungen", "Teile die App mit Karten und fertiger Werbung und sammle XP und Premium-Testzeit.", "Tipp: Für das erste Teilen gibt es 24 Stunden Premium.", "share"),
    )
    /** Interaktiver Tipp beim ersten Besuch eines Bereichs (null = kein Tipp oder schon gesehen). */
    fun tipFor(view: String, seen: Set<String>): Entry? = if ("tip_$view" in seen) null else ENTRIES.firstOrNull { it.target == view }
    /** Fortschritt „ausprobiert“: Einträge, deren Ziel schon besucht wurde. */
    fun tried(seen: Set<String>) = ENTRIES.count { "used_${it.target}" in seen || "used_${it.key}" in seen }

    // ---------------- Speicherplatz und „An diesem Tag“ ----------------
    data class Storage(val total: Long, val photos: Long, val videos: Long, val nPhotos: Int, val nVideos: Int, val byYear: List<Pair<String, Long>>, val largest: List<MItem>)
    fun storage(items: List<MItem>, top: Int = 60): Storage {
        val p = items.filter { !it.video }; val v = items.filter { it.video }
        return Storage(items.sumOf { it.size }, p.sumOf { it.size }, v.sumOf { it.size }, p.size, v.size,
            items.groupBy { it.d.take(4) }.map { (y, l) -> y to l.sumOf { it.size } }.sortedByDescending { it.first },
            items.filter { it.size > 0 }.sortedByDescending { it.size }.take(top))
    }
    /** „An diesem Tag“: Bilder vom gleichen Tag und Monat aus früheren Jahren, neueste zuerst. today = „JJJJ-MM-TT“. */
    fun onThisDay(items: List<MItem>, today: String): List<MItem> {
        val md = today.substring(5, 10); val y = today.take(4)
        return items.filter { it.d.length >= 10 && it.d.substring(5, 10) == md && it.d.take(4) < y }.sortedByDescending { it.d }
    }
    /** Größe lesbar: 1,2 GB / 340 MB / 12 KB (Dezimaltrennzeichen je Sprache übergibt die Oberfläche). */
    fun fmtSize(b: Long, comma: Boolean = true): String {
        val (v, u) = when { b >= 1_000_000_000 -> b / 1e9 to "GB"; b >= 1_000_000 -> b / 1e6 to "MB"; b >= 1_000 -> b / 1e3 to "KB"; else -> b.toDouble() to "B" }
        val s = if (v >= 100 || u == "B") String.format(java.util.Locale.ROOT, "%.0f", v) else String.format(java.util.Locale.ROOT, "%.1f", v)
        return (if (comma) s.replace('.', ',') else s) + " " + u
    }
}
