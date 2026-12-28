package dev.flondy.snapchronik.data

import org.json.JSONArray
import org.json.JSONObject

/** Ein Foto oder Video der Bibliothek. d = lokale Zeit "yyyy-MM-dd HH:mm:ss". */
data class MItem(
    val id: String,
    val uri: String,
    val rel: String,
    val video: Boolean,
    val d: String,
    val src: String,              // snap | insta | fb | exif | video | name | folder | mtime
    val lat: Double? = null,
    val lon: Double? = null,
    val overlay: String? = null,  // Uri des Snapchat-Sticker-Overlays
    val album: String? = null,
    val check: String? = null,    // none | folder | flagged
    val rangeFrom: String? = null,
    val rangeTo: String? = null,
    val size: Long = 0,
    val mime: String? = null,
    val demo: Int = -1,
    val mt: Long = 0,             // 1.3.0: Änderungszeit der Datei (für den laufenden Abgleich)
) {
    val day: String get() = d.take(10)
    val hasLoc: Boolean get() = lat != null && lon != null
    val name: String get() = rel.substringAfterLast('/')

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id); put("u", uri); put("r", rel); put("v", video); put("d", d); put("s", src); put("z", size)
        lat?.let { put("la", it) }; lon?.let { put("lo", it) }; overlay?.let { put("o", it) }; album?.let { put("a", it) }
        check?.let { put("c", it) }; rangeFrom?.let { put("cf", it) }; rangeTo?.let { put("ct", it) }; mime?.let { put("m", it) }
        if (mt > 0) put("t", mt)
    }

    companion object {
        fun fromJson(o: JSONObject) = MItem(
            o.getString("id"), o.getString("u"), o.getString("r"), o.getBoolean("v"), o.getString("d"), o.getString("s"),
            if (o.has("la")) o.getDouble("la") else null, if (o.has("lo")) o.getDouble("lo") else null,
            o.optString("o").ifEmpty { null }, o.optString("a").ifEmpty { null }, o.optString("c").ifEmpty { null },
            o.optString("cf").ifEmpty { null }, o.optString("ct").ifEmpty { null }, o.optLong("z"), o.optString("m").ifEmpty { null },
            mt = o.optLong("t"),
        )
    }
}

/** Bibliothek: Handy-Galerie (kind=gallery), ein freigegebener Ordner (kind=folder, uri = Tree-Uri) oder Demo. */
data class Library(val id: String, val name: String, val kind: String, val uri: String?, val count: Int = -1, val scannedAt: String? = null, val snap: Boolean = false) {
    fun toJson(): JSONObject = JSONObject().apply { put("id", id); put("name", name); put("kind", kind); put("uri", uri ?: ""); put("count", count); put("scannedAt", scannedAt ?: ""); put("snap", snap) }
    companion object {
        fun fromJson(o: JSONObject) = Library(o.getString("id"), o.getString("name"), o.getString("kind"), o.optString("uri").ifEmpty { null }, o.optInt("count", -1), o.optString("scannedAt").ifEmpty { null }, o.optBoolean("snap"))
        fun listFrom(s: String?): List<Library> = if (s.isNullOrBlank()) emptyList() else JSONArray(s).let { a -> (0 until a.length()).map { fromJson(a.getJSONObject(it)) } }
        fun listTo(l: List<Library>): String = JSONArray().apply { l.forEach { put(it.toJson()) } }.toString()
    }
}

/** Ergebnis eines Einlesens. snapData: Dateiname -> Uri der Snapchat-JSON-Dateien (Chats, Freunde …). */
/** social: Zusammenfassung der Instagram-/Facebook-/Snapchat-Exporte (JSON, wird separat gespeichert). */
data class LibIndex(val items: List<MItem>, val snapData: Map<String, String> = emptyMap(), val scannedAt: String = "", val social: String? = null) {
    fun toJson(): String = JSONObject().apply {
        put("scannedAt", scannedAt)
        put("snap", JSONObject().apply { snapData.forEach { (k, v) -> put(k, v) } })
        put("items", JSONArray().apply { items.forEach { put(it.toJson()) } })
    }.toString()

    companion object {
        fun fromJson(s: String): LibIndex {
            val o = JSONObject(s); val a = o.getJSONArray("items"); val sn = o.optJSONObject("snap")
            return LibIndex((0 until a.length()).map { MItem.fromJson(a.getJSONObject(it)) }, sn?.keys()?.asSequence()?.associateWith { sn.getString(it) } ?: emptyMap(), o.optString("scannedAt"))
        }
    }
}

data class ScanProgress(val phase: String, val done: Int, val total: Int, val current: String = "")

/** 1.3.0: Eigenes Album (vom Nutzer angelegt) – nur Verweise auf Elemente der Bibliothek, Dateien bleiben unverändert. */
data class UAlbum(val id: String, val name: String, val items: List<String>, val created: Long = System.currentTimeMillis()) {
    fun toJson(): JSONObject = JSONObject().apply { put("id", id); put("name", name); put("created", created); put("items", JSONArray(items)) }
    companion object {
        fun fromJson(o: JSONObject) = UAlbum(o.getString("id"), o.getString("name"), o.optJSONArray("items")?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList(), o.optLong("created"))
        fun listFrom(s: String?): List<UAlbum> = if (s.isNullOrBlank()) emptyList() else runCatching { JSONArray(s).let { a -> (0 until a.length()).map { fromJson(a.getJSONObject(it)) } } }.getOrDefault(emptyList())
        fun listTo(l: List<UAlbum>): String = JSONArray().apply { l.forEach { put(it.toJson()) } }.toString()
    }
}
