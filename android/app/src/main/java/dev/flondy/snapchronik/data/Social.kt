package dev.flondy.snapchronik.data

import dev.flondy.snapchronik.core.Core
import org.json.JSONArray
import org.json.JSONObject

/**
 * 1.2.0: Instagram-, Facebook- und Snapchat-Export komplett auslesen – wie src/social.js der Windows-Version.
 * Arbeitet nur mit Pfaden (rel) und einer Lesefunktion, damit es mit SAF-Ordnern, PC-Bibliotheken und im Test gleich läuft.
 */
object Social {
    private val MSG_DIRS = setOf("inbox", "archived_threads", "e2ee_cutover", "message_requests", "filtered_threads")

    data class Export(val platform: String, val dir: String, var owner: String = "", var me: String = "", var exportedAt: String? = null,
                      val people: MutableMap<String, MutableList<Core.Person>> = linkedMapOf(), val counts: MutableMap<String, Int> = linkedMapOf(),
                      val sections: MutableList<Section> = mutableListOf(), val threads: MutableList<Thread> = mutableListOf(), var error: String? = null)
    data class Section(val rel: String, val cat: String, val title: String, val n: Int, val uri: String)
    data class Thread(val id: String, val title: String, val n: Int, val first: String?, val last: String?, val media: Int, val uris: List<String>)
    data class Row(val title: String, val texts: List<String>, val date: String?, val links: List<String> = emptyList())
    data class Msg(val from: String, val text: String, val d: String?, val me: Boolean = false, val media: List<String> = emptyList())

    /** Exporte in einer Dateiliste finden: Präfix (Ordner) + Plattform. */
    fun find(rels: Collection<String>): List<Pair<String, String>> {
        val out = linkedMapOf<String, String>()
        for (r in rels) {
            for ((marker, pf) in listOf("your_instagram_activity/" to "insta", "your_facebook_activity/" to "fb")) {
                val i = r.indexOf(marker); if (i < 0 || (i > 0 && r[i - 1] != '/')) continue
                val pre = r.substring(0, i); if (pre.count { it == '/' } <= 3) out.putIfAbsent(pre, pf)
            }
        }
        return out.map { it.key to it.value }
    }

    private fun nice(f: String) = f.substringAfterLast('/').replace(Regex("\\.(html|json)$"), "").replace(Regex("_\\d+$"), "").replace('_', ' ')
    private fun titleOf(html: String, fb: String) = (Regex("<h1[^>]*>([\\s\\S]*?)</h1>").find(html) ?: Regex("<title>([\\s\\S]*?)</title>").find(html))?.let { Core.decodeHtml(it.groupValues[1].replace(Regex("<[^>]+>"), "")).trim() } ?: fb
    private fun stamp(ms: Long) = java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(ms), java.time.ZoneId.systemDefault()).format(Core.STAMP)

    fun biggestArray(o: Any?): JSONArray {
        var best: JSONArray? = null
        fun walk(x: Any?, d: Int) { if (d > 5) return; when (x) { is JSONArray -> { if (best == null || x.length() > best!!.length()) best = x; for (i in 0 until minOf(50, x.length())) walk(x.opt(i), d + 1) }; is JSONObject -> x.keys().forEach { walk(x.opt(it), d + 1) } } }
        walk(o, 0); return best ?: JSONArray()
    }
    fun parseJson(s: String): Any? = runCatching { if (s.trimStart().startsWith("[")) JSONArray(s) else JSONObject(s) }.getOrNull()

    /** Personen aus JSON (Instagram string_list_data, Facebook friends_v2 …). */
    fun peopleOfJson(o: Any?): List<Core.Person> {
        val out = mutableListOf<Core.Person>()
        fun walk(x: Any?, d: Int) {
            if (d > 6) return
            when (x) {
                is JSONArray -> for (i in 0 until x.length()) walk(x.opt(i), d + 1)
                is JSONObject -> {
                    val sl = x.optJSONArray("string_list_data")
                    if (sl != null && sl.length() > 0) { val s = sl.getJSONObject(0); val n = x.optString("title").ifEmpty { s.optString("value") }.ifEmpty { s.optString("href").trimEnd('/').substringAfterLast('/') }; if (n.isNotEmpty()) out += Core.Person(n, s.optLong("timestamp").takeIf { it > 0 }?.let { stamp(it * 1000) }); return }
                    if (x.has("name") && x.opt("name") is String && (x.has("timestamp") || x.length() <= 3)) { out += Core.Person(x.getString("name"), x.optLong("timestamp").takeIf { it > 0 }?.let { stamp(it * 1000) }); return }
                    x.keys().forEach { walk(x.opt(it), d + 1) }
                }
            }
        }
        walk(o, 0); return out
    }

    /** Medien-Einträge aus Meta-JSON (uri + creation_timestamp). */
    fun metaJsonEntries(o: Any?, platform: String): List<Core.MetaEntry> {
        val out = mutableListOf<Core.MetaEntry>()
        fun walk(x: Any?, d: Int) {
            if (d > 12) return
            when (x) {
                is JSONArray -> for (i in 0 until x.length()) walk(x.opt(i), d + 1)
                is JSONObject -> {
                    val u = x.opt("uri"); val ts = x.opt("creation_timestamp")
                    if (u is String && ts is Number && !u.startsWith("http")) {
                        var lat: Double? = null; var lon: Double? = null
                        val mm = x.optJSONObject("media_metadata"); val ex = (mm?.optJSONObject("photo_metadata") ?: mm?.optJSONObject("video_metadata"))?.optJSONArray("exif_data")
                        if (ex != null) for (i in 0 until ex.length()) { val e = ex.optJSONObject(i) ?: continue; if (e.has("latitude") && e.has("longitude") && (e.optDouble("latitude") != 0.0 || e.optDouble("longitude") != 0.0)) { lat = e.optDouble("latitude"); lon = e.optDouble("longitude") } }
                        out += Core.MetaEntry(Core.metaKey(u), stamp(ts.toLong() * 1000), lat, lon, platform)
                    }
                    x.keys().forEach { k -> val v = x.opt(k); if (v is JSONObject || v is JSONArray) walk(v, d + 1) }
                }
            }
        }
        walk(o, 0); return out
    }

    /** Zusammenfassung aller Exporte. docs: rel → uri. read: Text einer Datei. */
    fun build(docs: Map<String, String>, snapData: Map<String, String>, read: (String) -> String?): List<Export> {
        val out = mutableListOf<Export>()
        for ((pre, pf) in find(docs.keys)) out += runCatching { summarize(pre, pf, docs.filterKeys { it.startsWith(pre) }.mapKeys { it.key.removePrefix(pre) }, read) }.getOrElse { Export(pf, pre.trimEnd('/'), error = it.message) }
        if (snapData.isNotEmpty()) out += runCatching { summarizeSnap(snapData, read) }.getOrElse { Export("snap", "", error = it.message) }
        return out
    }

    private fun summarize(pre: String, pf: String, files: Map<String, String>, read: (String) -> String?): Export {
        val x = Export(pf, pre.trimEnd('/').ifEmpty { "." })
        Regex("(\\d{4})-(\\d{2})-(\\d{2})|(\\d{2})\\.(\\d{2})\\.(\\d{4})").find(pre.trimEnd('/').substringAfterLast('/'))?.groupValues?.let { g -> x.exportedAt = if (g[1].isNotEmpty()) "${g[1]}-${g[2]}-${g[3]} 00:00:00" else "${g[6]}-${g[5]}-${g[4]} 00:00:00" }
        val threadFiles = linkedMapOf<String, MutableList<String>>()
        var maxDate: String? = null
        for ((rel, uri) in files.toSortedMap()) {
            val parts = rel.split('/')
            val mi = parts.indexOfFirst { it in MSG_DIRS }
            if (mi > 0 && parts[mi - 1] == "messages") { if (parts.size == mi + 3 && Regex("^message_\\d+\\.(html|json)$").matches(parts.last())) threadFiles.getOrPut(parts.take(mi + 2).joinToString("/")) { mutableListOf() } += uri; continue }
            if (!rel.endsWith(".html") && !rel.endsWith(".json")) continue
            if (rel.endsWith("start_here.html") || rel.endsWith("index.html")) continue
            val txt = read(uri) ?: continue
            var n: Int; var title = nice(rel); val kind = Core.socialKind(rel)
            if (rel.endsWith(".html")) {
                val bl = Core.htmlBlocks(txt); n = bl.size; title = titleOf(txt, title)
                bl.forEach { b -> b.date?.let { if (maxDate == null || it > maxDate!!) maxDate = it } }
                if (kind != null) x.people.getOrPut(kind) { mutableListOf() } += bl.mapNotNull { Core.personOf(it) }
                if (x.owner.isEmpty()) Regex("<aside[^>]*>\\s*(?:Von|By)\\s+(.+?)\\s+(?:am|on)\\s+<time").find(txt)?.let { x.owner = Core.decodeHtml(it.groupValues[1]) }
            } else {
                val j = parseJson(txt) ?: continue; n = biggestArray(j).length()
                if (kind != null) x.people.getOrPut(kind) { mutableListOf() } += peopleOfJson(j)
            }
            x.sections += Section(rel, rel.substringBefore('/'), title, n, uri)
        }
        val senders = HashMap<String, Int>()
        for ((id, uris) in threadFiles) {
            var n = 0; var first: String? = null; var last: String? = null; var title = ""; var media = 0; val who = HashSet<String>()
            for (u in uris) {
                val txt = read(u) ?: continue
                if (txt.trimStart().startsWith("{")) { val j = parseJson(txt) as? JSONObject ?: continue; if (title.isEmpty()) title = Core.decodeHtml(j.optString("title")); val ms = j.optJSONArray("messages") ?: continue
                    for (i in 0 until ms.length()) { val m = ms.getJSONObject(i); n++; m.optString("sender_name").takeIf { it.isNotEmpty() }?.let { who += it }; if (m.has("photos") || m.has("videos")) media++; val t = m.optLong("timestamp_ms").takeIf { it > 0 }?.let { stamp(it) }; if (t != null) { if (first == null || t < first!!) first = t; if (last == null || t > last!!) last = t } }
                    continue }
                if (title.isEmpty()) title = titleOf(txt, id.substringAfterLast('/'))
                for (b in Core.htmlBlocks(txt)) { n++; if (b.title.isNotEmpty()) who += b.title; if (b.media.isNotEmpty()) media++; b.date?.let { t -> if (first == null || t < first!!) first = t; if (last == null || t > last!!) last = t } }
            }
            if (n == 0) continue
            who.forEach { senders[it] = (senders[it] ?: 0) + 1 }
            x.threads += Thread(id, title.ifEmpty { id.substringAfterLast('/') }, n, first, last, media, uris)
        }
        x.threads.sortByDescending { it.last ?: "" }
        if (x.owner.isEmpty()) Regex("^(?:instagram|facebook)-(.+?)-\\d{2,4}[-.]", RegexOption.IGNORE_CASE).find(pre.trimEnd('/').substringAfterLast('/'))?.let { x.owner = it.groupValues[1] }
        senders.maxByOrNull { it.value }?.let { if (it.value >= maxOf(2, (x.threads.size * 0.6).toInt())) x.me = it.key; if (x.owner.isEmpty()) x.owner = it.key }
        if (x.exportedAt == null) x.exportedAt = maxDate
        for (k in x.people.keys.toList()) x.people[k] = x.people[k]!!.distinctBy { it.n.lowercase() + "|" + (it.d ?: "") }.toMutableList()
        fun sec(re: Regex) = x.sections.filter { re.containsMatchIn(it.rel) }.sumOf { it.n }
        x.counts["messages"] = x.threads.sumOf { it.n }; x.counts["chats"] = x.threads.size
        x.counts["likes"] = sec(Regex("likes/(liked_posts|liked_comments)|reactions", RegexOption.IGNORE_CASE)); x.counts["comments"] = sec(Regex("comments/(post_comments|reels_comments|comments)", RegexOption.IGNORE_CASE))
        x.counts["posts"] = sec(Regex("media/posts|your_posts|posts/your_photos", RegexOption.IGNORE_CASE)); x.counts["searches"] = sec(Regex("search", RegexOption.IGNORE_CASE))
        x.counts["logins"] = sec(Regex("login_activity|logins_and_logouts|account_activity")); x.counts["advertisers"] = sec(Regex("advertisers_using_your_activity"))
        return x
    }

    private fun summarizeSnap(snap: Map<String, String>, read: (String) -> String?): Export {
        val x = Export("snap", "")
        val js = snap.mapValues { (_, u) -> read(u)?.let { parseJson(it) } }
        for ((n, j) in js) if (j != null) x.sections += Section(n, "snapchat", nice(n), biggestArray(j).length(), snap[n]!!)
        val fr = js["friends.json"] as? JSONObject
        fun nm(k: String): MutableList<Core.Person> { val a = fr?.optJSONArray(k) ?: return mutableListOf(); return (0 until a.length()).mapNotNull { a.optJSONObject(it) }.mapNotNull { o -> o.optString("Username").ifEmpty { o.optString("Display Name") }.takeIf { it.isNotEmpty() }?.let { Core.Person(it, o.optString("Creation Timestamp").take(19).takeIf { s -> s.length == 19 }) } }.toMutableList() }
        listOf("friends" to "Friends", "removedFriends" to "Deleted Friends", "blocked" to "Blocked Users", "sentRequests" to "Friend Requests Sent", "pending" to "Pending Requests").forEach { (k, v) -> nm(v).takeIf { it.isNotEmpty() }?.let { x.people[k] = it } }
        (js["account.json"] as? JSONObject)?.optJSONObject("Basic Information")?.let { x.owner = it.optString("Username").ifEmpty { it.optString("Name") } }
        (js["chat_history.json"] as? JSONObject)?.let { ch -> ch.keys().forEach { u -> val a = ch.optJSONArray(u) ?: return@forEach; val ts = (0 until a.length()).mapNotNull { a.optJSONObject(it)?.optString("Created")?.take(19) }.filter { it.length == 19 }.sorted()
            x.threads += Thread("snap:$u", u, a.length(), ts.firstOrNull(), ts.lastOrNull(), (0 until a.length()).count { a.optJSONObject(it)?.optString("Media Type").let { m -> m != null && m != "TEXT" && m.isNotEmpty() } }, listOf(snap["chat_history.json"]!!)) } }
        x.threads.sortByDescending { it.last ?: "" }
        x.counts["messages"] = x.threads.sumOf { it.n }; x.counts["chats"] = x.threads.size
        return x
    }

    fun section(txt: String, rel: String, limit: Int = 3000): Pair<Int, List<Row>> {
        if (rel.endsWith(".json")) { val a = biggestArray(parseJson(txt)); return a.length() to (0 until minOf(limit, a.length())).map { flatRow(a.opt(it)) } }
        val bl = Core.htmlBlocks(txt); return bl.size to bl.take(limit).map { Row(it.title, it.texts.take(12), it.date, it.links.take(3)) }
    }
    private fun flatRow(o: Any?): Row {
        if (o !is JSONObject) return Row(o.toString(), emptyList(), null)
        var title = ""; var date: String? = null; val texts = mutableListOf<String>()
        fun walk(x: Any?, k: String, d: Int) {
            if (d > 4 || x == null || x == JSONObject.NULL) return
            when (x) { is JSONObject -> x.keys().forEach { walk(x.opt(it), it, d + 1) }; is JSONArray -> for (i in 0 until minOf(20, x.length())) walk(x.opt(i), k, d + 1)
                else -> { val s = x.toString()
                    if (k.contains("timestamp", true) && x is Number && x.toLong() > 100_000_000) { date = stamp(if (x.toLong() > 1_000_000_000_000) x.toLong() else x.toLong() * 1000); return }
                    if (title.isEmpty() && k.lowercase() in setOf("title", "name", "value", "display name", "username")) title = s else texts += (if (k.isNotEmpty()) "$k: " else "") + s } }
        }
        walk(o, "", 0); return Row(title, texts.take(12), date)
    }
    fun thread(t: Thread, me: String, owner: String, read: (String) -> String?): List<Msg> {
        val out = mutableListOf<Msg>()
        if (t.id.startsWith("snap:")) { val a = (parseJson(read(t.uris[0]) ?: "{}") as? JSONObject)?.optJSONArray(t.id.removePrefix("snap:")) ?: return out
            for (i in 0 until a.length()) { val m = a.getJSONObject(i); out += Msg(if (m.optBoolean("IsSender")) "" else m.optString("From"), m.optString("Content"), m.optString("Created").take(19).ifEmpty { null }, m.optBoolean("IsSender"), listOfNotNull(m.optString("Media Type").takeIf { it.isNotEmpty() && it != "TEXT" })) }
            return out.sortedBy { it.d ?: "" } }
        for (u in t.uris) { val txt = read(u) ?: continue
            if (txt.trimStart().startsWith("{")) { val ms = (parseJson(txt) as? JSONObject)?.optJSONArray("messages") ?: continue; for (i in 0 until ms.length()) { val m = ms.getJSONObject(i); val f = Core.decodeHtml(m.optString("sender_name")); out += Msg(f, Core.decodeHtml(m.optString("content")), m.optLong("timestamp_ms").takeIf { it > 0 }?.let { stamp(it) }, f == me || f == owner) }; continue }
            for (b in Core.htmlBlocks(txt)) out += Msg(b.title, b.texts.joinToString("\n"), b.date, b.title == me || b.title == owner, b.media) }
        return out.sortedBy { it.d ?: "" }
    }

    // ---------- Speichern ----------
    fun toJson(list: List<Export>): String = JSONArray().apply { list.forEach { x -> put(JSONObject().apply {
        put("platform", x.platform); put("dir", x.dir); put("owner", x.owner); put("me", x.me); put("exportedAt", x.exportedAt ?: ""); x.error?.let { put("error", it) }
        put("people", JSONObject().apply { x.people.forEach { (k, l) -> put(k, JSONArray().apply { l.forEach { p -> put(JSONArray().put(p.n).put(p.d ?: "")) } }) } })
        put("counts", JSONObject(x.counts as Map<*, *>))
        put("sections", JSONArray().apply { x.sections.forEach { s -> put(JSONArray().put(s.rel).put(s.cat).put(s.title).put(s.n).put(s.uri)) } })
        put("threads", JSONArray().apply { x.threads.forEach { t -> put(JSONObject().put("id", t.id).put("title", t.title).put("n", t.n).put("first", t.first ?: "").put("last", t.last ?: "").put("media", t.media).put("uris", JSONArray(t.uris))) } })
    }) } }.toString()
    fun fromJson(s: String?): List<Export> = runCatching { val a = JSONArray(s ?: return emptyList()); (0 until a.length()).map { i -> val o = a.getJSONObject(i)
        Export(o.getString("platform"), o.getString("dir"), o.optString("owner"), o.optString("me"), o.optString("exportedAt").ifEmpty { null },
            linkedMapOf<String, MutableList<Core.Person>>().apply { val p = o.getJSONObject("people"); p.keys().forEach { k -> val l = p.getJSONArray(k); put(k, (0 until l.length()).map { val e = l.getJSONArray(it); Core.Person(e.getString(0), e.optString(1).ifEmpty { null }) }.toMutableList()) } },
            linkedMapOf<String, Int>().apply { val c = o.getJSONObject("counts"); c.keys().forEach { put(it, c.getInt(it)) } },
            (0 until o.getJSONArray("sections").length()).map { val e = o.getJSONArray("sections").getJSONArray(it); Section(e.getString(0), e.getString(1), e.getString(2), e.getInt(3), e.getString(4)) }.toMutableList(),
            (0 until o.getJSONArray("threads").length()).map { val t = o.getJSONArray("threads").getJSONObject(it); Thread(t.getString("id"), t.getString("title"), t.getInt("n"), t.optString("first").ifEmpty { null }, t.optString("last").ifEmpty { null }, t.optInt("media"), t.getJSONArray("uris").let { u -> (0 until u.length()).map { k -> u.getString(k) } }) }.toMutableList(),
            o.optString("error").ifEmpty { null }) } }.getOrDefault(emptyList())

    /** Vergleich mit früheren Exporten: gespeicherte Namenslisten (lokal). */
    fun snapshotKey(x: Export) = x.platform + ":" + x.owner.lowercase()
}
