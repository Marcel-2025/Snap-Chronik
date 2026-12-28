package dev.flondy.snapchronik.core

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Snap Chronik – gemeinsamer Kern. 1:1 zur Windows-Version (renderer/lib/core.js):
 * Ordner-Zeitraum, Datum aus Dateinamen, Snapchat-Namen, Datum prüfen, Sortier-Ziel, Suche.
 */
object Core {
    // ---------- 1.4.0: Feedback, Bewertung, Links (Auftrag „Sprachen · Feedback & Bewertung · Navigation“) ----------
    const val FEEDBACK_MAIL = "flondy.dev@gmail.com"
    /** Offizielles Bewertungsfenster nur nach einem Erfolgsmoment: frühestens 3 Tage nach dem ersten Start, ab 5 Starts, höchstens alle 60 Tage. */
    fun reviewDue(now: Long, firstStart: Long, launches: Int, lastAsk: Long): Boolean {
        val day = 86_400_000L
        return firstStart > 0 && now - firstStart >= 3 * day && launches >= 5 && (lastAsk <= 0 || now - lastAsk >= 60 * day)
    }
    /** Betreff „[App Version] Art“ und Text; Geräte-Infos nur auf Wunsch, ohne persönliche Daten. */
    fun feedbackMail(app: String, version: String, kind: String, text: String, reply: String?, device: String?): Pair<String, String> {
        val body = StringBuilder(text.trim())
        if (!reply.isNullOrBlank()) body.append("\n\n— Antwort an: ").append(reply.trim())
        if (!device.isNullOrBlank()) body.append("\n\n— ").append(device)
        return "[$app $version] $kind" to body.toString()
    }
    /** Links der Über-Seite; PayPal/Patreon/Wix nur auf Windows/Web (Google erlaubt in Android-Apps nur die eigene Bezahlung). */
    val ABOUT_LINKS = listOf(
        "Flondy.Dev" to "https://flondy.github.io/Flondy.Dev/", "Flondy Store" to "https://flondy.github.io/app-store/",
        "Google Play" to "https://play.google.com/store/apps/dev?id=6892475632884505831", "App Store" to "https://apps.apple.com/de/developer/marcel-single/id6823302676",
        "Linktree" to "https://linktr.ee/flondy", "Telegram" to "https://t.me/Flondy", "Instagram" to "https://www.instagram.com/flondy.dev",
        "TikTok" to "https://www.tiktok.com/@flondy.dev", "YouTube" to "https://www.youtube.com/@Flondy-dev",
        "Impressum" to "https://flondy.github.io/app-store/impressum.html", "Nutzungsbedingungen" to "https://marcel-2025.github.io/nutzungsbedingungen.html",
        "Datenschutz" to "https://marcel-2025.github.io/datenschutz.html",
    )

    /** 1.4.0: Ziehen beim Auswählen (wie in einer Galerie): alle Elemente zwischen Start und aktuellem Element
     *  werden ausgewählt (Start war nicht ausgewählt) bzw. abgewählt (Start war ausgewählt). base = Auswahl vor dem Ziehen. */
    fun dragRange(ids: List<String>, base: Set<String>, anchor: String, current: String, add: Boolean): Set<String> {
        val a = ids.indexOf(anchor); val b = ids.indexOf(current)
        if (a < 0 || b < 0) return base
        val range = ids.subList(minOf(a, b), maxOf(a, b) + 1)
        return if (add) base + range else base - range.toSet()
    }

    val MON_DE = listOf("Januar", "Februar", "März", "April", "Mai", "Juni", "Juli", "August", "September", "Oktober", "November", "Dezember")
    val MON_EN = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    val MON_SHORT = listOf("Jan.", "Feb.", "März", "Apr.", "Mai", "Juni", "Juli", "Aug.", "Sept.", "Okt.", "Nov.", "Dez.")
    private val MON_KEYS = mapOf("jan" to 1, "feb" to 2, "mär" to 3, "mae" to 3, "mar" to 3, "mrz" to 3, "apr" to 4, "mai" to 5, "may" to 5, "jun" to 6, "jul" to 7, "aug" to 8, "sep" to 9, "okt" to 10, "oct" to 10, "nov" to 11, "dez" to 12, "dec" to 12)
    const val MIN_YEAR = 1995
    val STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    fun pad(n: Int) = n.toString().padStart(2, '0')

    private fun monthFromWord(w: String?): Int? {
        if (w == null) return null
        val k = w.lowercase().replace(".", "")
        return MON_KEYS[k.take(3)] ?: MON_KEYS[k.take(4)]
    }

    private fun validDate(y: Int, m: Int, d: Int): Boolean = try { LocalDate.of(y, m, d); true } catch (_: Exception) { false }

    data class Range(val from: String, val to: String)

    private data class Pt(val pos: Int, var y: Int?, var mo: Int?, val d: Int)

    /** Zeitraum aus einem Ordnernamen wie „Affenberg (3. Aug. 2017)“, „(14.–22. Mai 2017)“, „(21.07.2015)“, „(Okt. 2019)“, „(2013 - 2014)“. */
    fun parseFolderRange(name: String?, ctxYear: Int? = null): Range? {
        val s = (name ?: "").replace(' ', ' ').replace(' ', ' ').replace(' ', ' ')
        val pts = mutableListOf<Pt>()
        Regex("(\\d{1,2})\\.(\\d{1,2})\\.(\\d{4})").findAll(s).forEach { pts += Pt(it.range.first, it.groupValues[3].toInt(), it.groupValues[2].toInt(), it.groupValues[1].toInt()) }
        Regex("(\\d{1,2})\\.\\s*([A-Za-zÄäÖöÜü]+)\\.?,?(?:\\s+(\\d{4}))?").findAll(s).forEach { m ->
            monthFromWord(m.groupValues[2])?.let { mo -> pts += Pt(m.range.first, m.groupValues[3].takeIf { it.isNotEmpty() }?.toInt(), mo, m.groupValues[1].toInt()) }
        }
        Regex("(?:^|[^\\d.])(\\d{1,2})\\.\\s*[–-]").findAll(s).forEach { m -> pts += Pt(m.groups[1]!!.range.first, null, null, m.groupValues[1].toInt()) }
        Regex("\\(([A-Za-zÄäÖöÜü]+)\\.?\\s+(\\d{4})\\)").findAll(s).forEach { m -> monthFromWord(m.groupValues[1])?.let { mo -> pts += Pt(m.range.first, m.groupValues[2].toInt(), mo, 0) } }
        pts.sortBy { it.pos }
        val years = Regex("(?<!\\d)(?:19|20)\\d{2}(?!\\d)").findAll(s).map { it.value.toInt() }.filter { it >= MIN_YEAR }.toList()
        if (pts.isEmpty()) {
            if (years.isEmpty()) return null
            return Range("${years.min()}-01-01", "${years.max()}-12-31")
        }
        var nm: Int? = null; var ny: Int? = null
        for (i in pts.indices.reversed()) { val p = pts[i]; p.mo = p.mo ?: nm; p.y = p.y ?: ny; nm = p.mo; ny = p.y }
        val out = mutableListOf<String>()
        for (p in pts) {
            val y = p.y ?: ctxYear ?: continue
            val mo = p.mo ?: continue
            if (p.d == 0) { out += "$y-${pad(mo)}-01"; out += "$y-${pad(mo)}-${pad(LocalDate.of(y, mo, 1).lengthOfMonth())}" }
            else if (validDate(y, mo, p.d)) out += "$y-${pad(mo)}-${pad(p.d)}"
        }
        if (out.isEmpty()) return null
        out.sort()
        return Range(out.first(), out.last())
    }

    /** Datum aus Dateinamen (IMG_20170803_142233, Screenshot_2019-01-02-10-11-12, IMG-20170803-WA0001, Unix-ms). */
    fun dateFromFilename(name: String?): String? {
        val n = name ?: return null
        Regex("(19\\d{2}|20[0-3]\\d)[-_.]?([01]\\d)[-_.]?([0-3]\\d)[-_ T.]?([0-2]\\d)[-_.:]?([0-5]\\d)[-_.:]?([0-5]\\d)").find(n)?.let { m ->
            val g = m.groupValues
            if (validDate(g[1].toInt(), g[2].toInt(), g[3].toInt()) && g[4].toInt() < 24) return "${g[1]}-${g[2]}-${g[3]} ${g[4]}:${g[5]}:${g[6]}"
        }
        Regex("(19\\d{2}|20[0-3]\\d)[-_.]?([01]\\d)[-_.]?([0-3]\\d)").find(n)?.let { m ->
            val g = m.groupValues
            if (validDate(g[1].toInt(), g[2].toInt(), g[3].toInt()) && g[1].toInt() >= MIN_YEAR) return "${g[1]}-${g[2]}-${g[3]} 12:00:00"
        }
        Regex("(?<!\\d)(1[3-7]\\d{11})(?!\\d)").find(n)?.let { m ->
            return LocalDateTime.ofInstant(Instant.ofEpochMilli(m.value.toLong()), ZoneId.systemDefault()).format(STAMP)
        }
        return null
    }

    data class SnapName(val day: String, val key: String, val kind: String, val mid: String? = null)

    /** Snapchat-Dateinamen: Original (2020-01-31_<uuid>-main.mp4 / -overlay.png) und sortiert (2020-01-31_14-23-05_<8 Zeichen>.mp4). */
    fun snapName(name: String): SnapName? {
        Regex("^(\\d{4}-\\d{2}-\\d{2})_([0-9A-Fa-f]{8}-[0-9A-Fa-f-]{27,})-(main|overlay)\\.(\\w+)$").find(name)?.let {
            return SnapName(it.groupValues[1], it.groupValues[2].take(8).lowercase(), it.groupValues[3], it.groupValues[2].lowercase())
        }
        Regex("^(\\d{4}-\\d{2}-\\d{2})_(\\d{2})-(\\d{2})-(\\d{2})_([0-9a-fA-F]{8})\\.(\\w+)$").find(name)?.let {
            return SnapName(it.groupValues[1], it.groupValues[5].lowercase(), "main")
        }
        return null
    }

    data class SnapEntry(val key: String, val utcMillis: Long, val video: Boolean, val lat: Double?, val lon: Double?)

    /** Eintrag aus memories_history.json („Saved Media“). */
    fun snapHistoryEntry(date: String?, mediaType: String?, location: String?, link: String?): SnapEntry? {
        val mid = Regex("mid=([0-9A-Fa-f-]+)").find(link ?: "")?.groupValues?.get(1)?.lowercase() ?: return null
        val utc = try { Instant.parse((date ?: "").replace(" UTC", "Z").replace(' ', 'T')).toEpochMilli() } catch (_: Exception) { return null }
        val loc = Regex("(-?\\d+\\.\\d+),\\s*(-?\\d+\\.\\d+)").find(location ?: "")
        val lat = loc?.groupValues?.get(1)?.toDouble(); val lon = loc?.groupValues?.get(2)?.toDouble()
        val has = lat != null && lon != null && (lat != 0.0 || lon != 0.0)
        return SnapEntry(mid.take(8), utc, mediaType == "Video", if (has) lat else null, if (has) lon else null)
    }

    private val GENERIC = Regex("^(google ?fotos export|goolge fotos export|google photos|ganze bilder sammlung|ganze sammlung|ganze bilder und fotos|ganze rest bilder|fotos \\(|neue fotos|pictures|bilder$|pic$|upload|100andro|dcim|camera|kamera|img-\\d{4}|übertragen|photoorganizer|rest|reste|aussortieren|abchecken|duplikate|\\d{4} bilder|iphone|music|dokumente|img mit datum|img ?-? ?\\d{0,4}$|bilder ohne datum|win$|\\d{2}$|\\d{4}$|\\d{4}_\\d{2}_\\d{2}$|memories|videos|sticker|thumbs|snapchat export|snapchat$|snapchat bilder$|fotos$|photos$|bilder$|images$|pictures$|screenshots?$|whatsapp( images| bilder)?$|telegram|downloads?$|desktop$|onedrive|dropbox$|icloud|\\d{4}-\\d{2} )", RegexOption.IGNORE_CASE)
    private val CHECK = Regex("^(datum passt nicht|falsches datum|wrong date)", RegexOption.IGNORE_CASE)
    fun isGenericFolder(n: String?) = GENERIC.containsMatchIn((n ?: "").trim())
    fun isCheckFolder(n: String?) = CHECK.containsMatchIn((n ?: "").trim())

    data class Check(val status: String, val range: Range? = null)

    /** 'ok' | 'none' (kein Datum) | 'folder' (passt nicht zum Ordner) | 'flagged' (Ordner „Datum passt nicht…“) */
    fun checkDate(dateStr: String?, src: String, folders: List<String>): Check {
        if (folders.any { isCheckFolder(it) }) return Check("flagged")
        if (dateStr == null || src == "mtime" || src == "folder") {
            var r0: Range? = null; for (f in folders) parseFolderRange(f)?.let { r0 = it }
            return Check("none", r0)
        }
        val year = dateStr.take(4).toInt()
        var range: Range? = null
        for (f in folders) parseFolderRange(f, year)?.let { range = it }
        val r = range ?: return Check("ok")
        val day = dateStr.take(10)
        val lo = LocalDate.parse(r.from).minusDays(3).toString(); val hi = LocalDate.parse(r.to).plusDays(3).toString()
        return if (day in lo..hi) Check("ok", r) else Check("folder", r)
    }

    fun fmtRange(a: String, b: String): String {
        val A = a.split("-").map { it.toInt() }; val B = b.split("-").map { it.toInt() }
        fun s(x: List<Int>, y: Boolean) = "${x[2]}. ${MON_SHORT[x[1] - 1]}" + if (y) " ${x[0]}" else ""
        return when {
            a == b -> s(A, true)
            A[0] == B[0] && A[1] == B[1] -> "${A[2]}.–${B[2]}. ${MON_SHORT[A[1] - 1]} ${A[0]}"
            A[0] == B[0] -> "${s(A, false)} – ${s(B, true)}"
            else -> "${s(A, true)} – ${s(B, true)}"
        }
    }

    /** Ziel beim „Sortiert kopieren“: 2020/2020-01 Januar/2020-01-31_14-23-05_<name>.<ext> */
    fun sortedTarget(dateStr: String, fileName: String, lang: String): String {
        val y = dateStr.take(4); val mo = dateStr.substring(5, 7).toInt()
        val months = if (lang == "de") MON_DE else MON_EN
        val stamp = dateStr.take(10) + "_" + dateStr.substring(11, 19).replace(":", "-")
        val ext = Regex("\\.[^.]+$").find(fileName)?.value?.lowercase() ?: ""
        var base = fileName.replace(Regex("\\.[^.]+$"), "")
        val sn = snapName(fileName)
        base = when {
            sn != null -> sn.key
            base.startsWith(dateStr.take(10)) -> base.drop(10).trimStart('_', ' ', '-').ifEmpty { "foto" }
            else -> base
        }
        base = base.replace(Regex("[<>:\"/\\\\|?*]"), "").take(60)
        return "$y/$y-${pad(mo)} ${months[mo - 1]}/${stamp}_$base$ext"
    }

    /** Suche: „2020“, „Januar 2020“, „31.01.2020“, „01.2020“, „video“, „foto“, „sticker“, „ort“, „favorit“, Ordner. */
    /** 1.3.0: Gleiche Elemente (ID und Datum) – für den laufenden Abgleich. */
    fun sameItems(a: List<Pair<String, String>>, b: List<Pair<String, String>>): Boolean = a.size == b.size && a.toSet() == b.toSet()

    /** 1.3.0: Abgleich Ordner ↔ Index. known: Pfad → (Größe, Änderungszeit; 0 = unbekannt). Ergebnis: unverändert, neu/geändert, entfernt (Pfade). */
    data class SyncPlan(val same: Set<String>, val changed: Set<String>, val gone: Set<String>) { val unchanged: Boolean get() = changed.isEmpty() && gone.isEmpty() }
    fun planSync(known: Map<String, Pair<Long, Long>>, files: List<Triple<String, Long, Long>>): SyncPlan {
        val same = HashSet<String>(); val changed = HashSet<String>()
        for ((rel, size, mt) in files) { val k = known[rel]; if (k != null && k.first == size && (k.second == 0L || k.second == mt)) same += rel else changed += rel }
        val present = files.mapTo(HashSet()) { it.first }
        return SyncPlan(same, changed, known.keys.filterTo(HashSet()) { it !in present })
    }

    /** 1.3.0: Was ist neu, was ist weg? (IDs) */
    fun diffIds(old: Collection<String>, new: Collection<String>): Pair<Set<String>, Set<String>> { val o = old.toHashSet(); val n = new.toHashSet(); return (n - o) to (o - n) }

    /** 1.3.0: Sortierung: new = neueste zuerst, old = älteste zuerst, name = Dateiname A–Z, size = größte zuerst. Gruppen: Tag (new/old) oder eine Gruppe „*“. */
    fun <T> sortAndGroup(items: List<T>, sort: String, d: (T) -> String, name: (T) -> String, size: (T) -> Long): List<Pair<String, List<T>>> = when (sort) {
        "old" -> items.sortedBy(d).groupBy { d(it).take(10) }.toList()
        "name" -> listOf("*" to items.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER, name)))
        "size" -> listOf("*" to items.sortedByDescending(size))
        else -> items.sortedByDescending(d).groupBy { d(it).take(10) }.toList()
    }

    fun matchQuery(day: String, video: Boolean, overlay: Boolean, hasLoc: Boolean, fav: Boolean, album: String?, rel: String, q: String): Boolean {
        val query = q.trim().lowercase()
        if (query.isEmpty()) return true
        Regex("^(\\d{1,2})\\.(\\d{1,2})\\.(\\d{4})$").find(query)?.let { return day == "${it.groupValues[3]}-${pad(it.groupValues[2].toInt())}-${pad(it.groupValues[1].toInt())}" }
        Regex("^(\\d{1,2})\\.(\\d{4})$").find(query)?.let { return day.startsWith("${it.groupValues[2]}-${pad(it.groupValues[1].toInt())}") }
        val mo = day.substring(5, 7).toInt()
        val hay = listOf(day, MON_DE[mo - 1] + " " + day.take(4), MON_EN[mo - 1] + " " + day.take(4),
            if (video) "video" else "foto bild photo picture", if (overlay) "sticker text overlay" else "", if (hasLoc) "ort gps location" else "",
            if (fav) "favorit favorite" else "", album ?: "", rel).joinToString(" ").lowercase()
        return query.split(Regex("\\s+")).all { hay.contains(it) }
    }

    // ---------- 1.1.0 (gleich wie Windows core.js) ----------
    data class Cell(val day: String, val d: Int, val n: Int)

    /** Monatskalender, Woche ab Montag, null = leere Zelle. */
    fun calendarMonth(y: Int, m: Int, counts: Map<String, Int>): List<List<Cell?>> {
        val first = LocalDate.of(y, m, 1)
        val lead = first.dayOfWeek.value - 1
        val cells = MutableList<Cell?>(lead) { null }
        for (d in 1..first.lengthOfMonth()) { val day = "$y-${pad(m)}-${pad(d)}"; cells += Cell(day, d, counts[day] ?: 0) }
        while (cells.size % 7 != 0) cells += null
        return cells.chunked(7)
    }

    fun heatLevel(n: Int, max: Int) = if (n <= 0 || max <= 0) 0 else minOf(4, 1 + (n.toDouble() / max * 3.999).toInt())

    /** „Damals & heute“: Tage derselben Woche (±3 Tage) in allen Jahren, neuestes Jahr zuerst. */
    fun sameWeekYears(days: Collection<String>, refDay: String): List<Pair<String, List<String>>> {
        fun doy(s: String) = LocalDate.parse(s).dayOfYear - 1
        val r = doy(refDay)
        return days.filter { val diff = kotlin.math.abs(doy(it) - r); diff <= 3 || diff >= 362 }
            .groupBy { it.take(4) }.toSortedMap(compareByDescending { it }).map { (y, l) -> y to l.sorted() }
    }

    data class Layout(val size: String, val landscape: Boolean)
    fun layoutClass(w: Int, h: Int) = Layout(if (w < 600) "compact" else if (w < 840) "medium" else "expanded", w > h)

    // ---------- 1.2.0 (wie core.js) ----------
    /** Instagram-/Facebook-Export: Schlüssel aus den letzten zwei Pfadteilen, klein. */
    fun metaKey(p: String?): String = (p ?: "").replace('\\', '/').split('/').filter { it.isNotEmpty() }.takeLast(2).joinToString("/").lowercase()
    /** Ist diese Datei (.json/.html) Teil eines Instagram- oder Facebook-Exports? "insta" | "fb" | null */
    fun metaPlatform(rel: String?): String? {
        val r = (rel ?: "").lowercase().replace('\\', '/')
        if (!r.endsWith(".json") && !r.endsWith(".html")) return null
        if (r.endsWith(".html") && Regex("(^|/)(connections|ads_information|security_and_login_information|preferences|personal_information|logged_information|apps_and_websites_off_of_\\w+)/").containsMatchIn(r)) return null
        if (Regex("(^|/)(your_instagram_activity|instagram|media/stories|content/(stories|posts|reels))").containsMatchIn(r) || (Regex("(^|/)(stories|posts_\\d+|reels)\\.json$").containsMatchIn(r) && Regex("instagram|content/").containsMatchIn(r))) return "insta"
        if (Regex("(^|/)(your_facebook_activity|facebook|photos_and_videos|posts/(album|your_posts)|your_posts)").containsMatchIn(r)) return "fb"
        return null
    }
    private val META_MON = mapOf("jan" to 1, "feb" to 2, "mär" to 3, "märz" to 3, "mrz" to 3, "mar" to 3, "apr" to 4, "mai" to 5, "may" to 5, "jun" to 6, "juni" to 6, "jul" to 7, "juli" to 7, "aug" to 8, "sep" to 9, "sept" to 9, "okt" to 10, "oct" to 10, "nov" to 11, "dez" to 12, "dec" to 12)
    private val META_DATE = Regex("([A-Za-zÄÖÜäöü]{3,5})\\.? (\\d{1,2}),? (\\d{4}),? (\\d{1,2}):(\\d{2})(?::(\\d{2}))?\\s*([ap]\\.?m\\.?)?", RegexOption.IGNORE_CASE)
    /** "Dez. 24, 2025 6:13 pm" → lokale Zeit "2025-12-24 18:13:00" (oder null). */
    fun parseMetaDate(s: String?): String? {
        val m = META_DATE.find(s ?: "") ?: return null; val g = m.groupValues
        val mo = META_MON[g[1].lowercase()] ?: return null
        var h = g[4].toInt(); val ap = g[7].firstOrNull()?.lowercaseChar()
        if (ap == 'p' && h < 12) h += 12; if (ap == 'a' && h == 12) h = 0
        if (!validDate(g[3].toInt(), mo, g[2].toInt()) || h > 23) return null
        return "${g[3]}-${pad(mo)}-${pad(g[2].toInt())} ${pad(h)}:${g[5]}:${pad((g[6].ifEmpty { "0" }).toInt())}"
    }
    fun decodeHtml(s: String): String = s.replace(Regex("&#x([0-9a-fA-F]+);")) { String(Character.toChars(it.groupValues[1].toInt(16))) }.replace(Regex("&#(\\d+);")) { String(Character.toChars(it.groupValues[1].toInt())) }
        .replace("&quot;", "\"").replace("&#039;", "'").replace("&apos;", "'").replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ").replace("&amp;", "&")
    data class Block(val title: String, val texts: List<String>, val date: String?, val media: List<String>, val links: List<String>, val lat: Double?, val lon: Double?)
    private val MEDIA_RE = Regex("\\.(jpe?g|png|webp|heic|gif|mp4|mov|m4v|webm|3gp)$", RegexOption.IGNORE_CASE)
    private fun isDateText(s: String) = s.length < 60 && parseMetaDate(s) != null
    /** Eine Seite des Meta-Exports in Einträge zerlegen (Instagram: div.pam, Facebook: section._a6-g). */
    fun htmlBlocks(html: String): List<Block> {
        var i = html.indexOf("<main"); if (i < 0) i = html.indexOf("<body"); val body = if (i < 0) html else html.substring(i)
        val parts = body.split(Regex("(?=<div class=\"pam |<section class=\"_a6-g\")"))
        val out = mutableListOf<Block>()
        for (p in parts) {
            if (!(p.startsWith("<div class=\"pam ") || p.startsWith("<section class=\"_a6-g\""))) continue
            val title = Regex("<h2[^>]*>([\\s\\S]*?)</h2>").find(p)?.let { decodeHtml(it.groupValues[1].replace(Regex("<[^>]+>"), "")).trim() } ?: ""
            val texts = p.replace(Regex("<(script|style)[\\s\\S]*?</\\1>"), "").split(Regex("<[^>]+>")).map { decodeHtml(it).trim() }.filter { it.isNotEmpty() }
            val media = mutableListOf<String>(); val links = mutableListOf<String>()
            for (m in Regex("(?:src|href)=\"([^\"]+)\"").findAll(p)) { val u = decodeHtml(m.groupValues[1]); if (u.startsWith("http", true)) { if (u !in links) links += u } else if (!u.startsWith("data:") && !u.startsWith("#") && MEDIA_RE.containsMatchIn(u) && u !in media) media += u }
            var date: String? = null; for (t in texts) if (isDateText(t) && !Regex("aktualisiert|updated", RegexOption.IGNORE_CASE).containsMatchIn(t)) date = parseMetaDate(t)
            if (date == null) date = texts.firstOrNull { isDateText(it) }?.let { parseMetaDate(it) }
            var lat: Double? = null; var lon: Double? = null
            texts.forEachIndexed { k, t -> val v = texts.getOrNull(k + 1)?.toDoubleOrNull() ?: return@forEachIndexed; if (t.equals("Breitengrad", true) || t.equals("Latitude", true)) lat = v; if (t.equals("Längengrad", true) || t.equals("Longitude", true)) lon = v }
            if (lat == 0.0 && lon == 0.0) { lat = null; lon = null }
            out += Block(title, texts.filter { it != title && !isDateText(it) && !it.startsWith("http") }, date, media, links, lat, lon)
        }
        return out
    }
    data class MetaEntry(val key: String, val d: String, val lat: Double?, val lon: Double?, val platform: String)
    fun metaHtmlEntries(html: String, platform: String): List<MetaEntry> = htmlBlocks(html).filter { it.date != null }.flatMap { b -> b.media.map { MetaEntry(metaKey(it), b.date!!, b.lat, b.lon, platform) } }
    data class Person(val n: String, val d: String?)
    fun personOf(b: Block): Person? {
        var n = b.title.ifEmpty { b.texts.firstOrNull() ?: "" }
        if (n.isEmpty()) b.links.firstOrNull { it.contains("instagram.com/") }?.let { n = it.trimEnd('/').substringAfterLast('/') }
        return if (n.isEmpty()) null else Person(n, b.date)
    }
    /** Welche Liste ist diese Datei? "followers", "following", "friends" … oder null. */
    fun socialKind(rel: String?): String? {
        val r = (rel ?: "").lowercase().replace('\\', '/'); val f = r.substringAfterLast('/').replace(Regex("\\.(html|json)$"), "")
        if (r.contains("connections/followers_and_following/")) return when {
            Regex("^followers(_\\d+)?$").matches(f) -> "followers"; f == "following" -> "following"
            f == "recently_unfollowed_profiles" || f == "recently_unfollowed_accounts" -> "unfollowedByMe"; f == "close_friends" -> "closeFriends"
            f == "blocked_profiles" || f == "blocked_accounts" -> "blocked"; f == "pending_follow_requests" -> "pending"; f == "recent_follow_requests" -> "requests"; else -> null }
        if (r.contains("connections/friends/")) return when (f) { "your_friends", "friends" -> "friends"; "removed_friends" -> "removedFriends"; "sent_friend_requests" -> "sentRequests"; "received_friend_requests" -> "receivedRequests"; "rejected_friend_requests" -> "rejectedRequests"; else -> null }
        if (r.contains("connections/followers/")) { if (f == "people_who_followed_you") return "followers"; if (Regex("^who_you('|’)?ve_followed$").matches(f)) return "following" }
        return null
    }
    data class Diff(val added: List<String>, val removed: List<String>)
    fun socialDiff(prev: List<String>, cur: List<String>): Diff { val a = prev.map { it.lowercase() }.toSet(); val b = cur.map { it.lowercase() }.toSet(); return Diff(cur.filter { it.lowercase() !in a }, prev.filter { it.lowercase() !in b }) }
    fun toCsv(rows: List<List<String?>>): String = rows.joinToString("\r\n") { r -> r.joinToString(";") { c -> val s = c ?: ""; if (Regex("[\";\n]").containsMatchIn(s)) "\"" + s.replace("\"", "\"\"") + "\"" else s } }
    /** Karten-Pins: Punkte in Zellen zusammenfassen. points: (x, y, index). Größte zuerst. */
    data class Pin(val x: Float, val y: Float, val idx: List<Int>)
    fun clusterPins(points: List<Triple<Float, Float, Int>>, cell: Float): List<Pin> {
        val g = LinkedHashMap<Pair<Int, Int>, MutableList<Triple<Float, Float, Int>>>()
        for (p in points) g.getOrPut(Math.floorDiv(p.first.toInt(), cell.toInt()) to Math.floorDiv(p.second.toInt(), cell.toInt())) { mutableListOf() } += p
        return g.values.map { l -> Pin(l.sumOf { it.first.toDouble() }.toFloat() / l.size, l.sumOf { it.second.toDouble() }.toFloat() / l.size, l.map { it.third }) }.sortedByDescending { it.idx.size }
    }
    /** Monatsmarken für die Scroll-Leiste: (yyyy-MM, Index des ersten Tages), neueste zuerst. */
    fun monthMarks(days: List<String>): List<Pair<String, Int>> { val out = mutableListOf<Pair<String, Int>>(); var last = ""; days.forEachIndexed { i, d -> val ym = d.take(7); if (ym != last) { out += ym to i; last = ym } }; return out }
}
