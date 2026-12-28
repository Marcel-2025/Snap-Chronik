package dev.flondy.snapchronik.data

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import android.util.JsonReader
import androidx.exifinterface.media.ExifInterface
import dev.flondy.snapchronik.core.Core
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.concurrent.atomic.AtomicInteger
import kotlin.coroutines.coroutineContext

/** Liest Bibliotheken ein: Handy-Galerie (MediaStore), freigegebener Ordner (SAF, inkl. Snapchat-Export) oder Demo. */
class Scanner(private val ctx: Context) {
    private val cr = ctx.contentResolver
    private val IMG = setOf("jpg", "jpeg", "png", "heic", "heif", "webp", "gif", "bmp", "avif")
    private val VID = setOf("mp4", "mov", "m4v", "3gp", "mkv", "webm")
    private val EXIF = setOf("jpg", "jpeg", "heic", "heif", "png", "webp")
    private val LOCAL_MEDIA = Regex("(src|href)=\"(?!https?:|data:)[^\"]+\\.(jpe?g|png|webp|heic|gif|mp4|mov)\"", RegexOption.IGNORE_CASE)
    private val SKIP = setOf("node_modules", ".dropbox.cache", "\$RECYCLE.BIN", "Thumbs", ".thumbnails", "_to_delete", ".git")

    private fun stamp(ms: Long) = LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.systemDefault()).format(Core.STAMP)
    private fun idOf(s: String) = MessageDigest.getInstance("SHA-1").digest(s.lowercase().toByteArray()).joinToString("") { "%02x".format(it) }.take(16)
    private fun plausible(ms: Long) = ms > 788918400000L /* 1995 */ && ms < System.currentTimeMillis() + 86_400_000L

    /**
     * Einlesen. Mit [prev] (1.3.0) nur abgleichen: unveränderte Dateien (gleicher Pfad, Größe und Änderungszeit) werden übernommen,
     * nur neue oder geänderte Dateien werden gelesen. Gibt [prev] selbst zurück, wenn sich nichts geändert hat.
     */
    suspend fun scan(lib: Library, prev: LibIndex? = null, progress: (ScanProgress) -> Unit): LibIndex = withContext(Dispatchers.IO) {
        when (lib.kind) {
            "gallery" -> scanGallery(progress).let { n -> if (prev != null && Core.sameItems(prev.items.map { it.id to it.d }, n.items.map { it.id to it.d })) prev else n }
            "folder" -> scanFolder(Uri.parse(lib.uri!!), prev, progress)
            "pc" -> scanPc(lib.uri!!, progress).let { n -> if (prev != null && Core.sameItems(prev.items.map { it.id to it.d }, n.items.map { it.id to it.d })) prev else n }
            else -> Demo.index()
        }
    }

    // ---------- Handy-Galerie ----------
    private suspend fun scanGallery(progress: (ScanProgress) -> Unit): LibIndex {
        val out = mutableListOf<MItem>()
        val vol = if (Build.VERSION.SDK_INT >= 29) MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL) else MediaStore.Files.getContentUri("external")
        val relCol = if (Build.VERSION.SDK_INT >= 29) MediaStore.MediaColumns.RELATIVE_PATH else MediaStore.MediaColumns.DATA
        val proj = arrayOf(MediaStore.Files.FileColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, relCol, MediaStore.MediaColumns.DATE_TAKEN, MediaStore.MediaColumns.DATE_MODIFIED,
            MediaStore.MediaColumns.SIZE, MediaStore.MediaColumns.MIME_TYPE, MediaStore.Files.FileColumns.MEDIA_TYPE)
        val sel = "${MediaStore.Files.FileColumns.MEDIA_TYPE}=? OR ${MediaStore.Files.FileColumns.MEDIA_TYPE}=?"
        val args = arrayOf(MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(), MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString())
        cr.query(vol, proj, sel, args, null)?.use { c ->
            val total = c.count; var n = 0
            while (c.moveToNext()) {
                coroutineContext.ensureActive()
                val id = c.getLong(0); val name = c.getString(1) ?: continue
                var rel = (c.getString(2) ?: "").replace('\\', '/')
                if (Build.VERSION.SDK_INT < 29) rel = rel.substringAfter("/0/", rel).substringBeforeLast('/') + "/"
                val taken = c.getLong(3); val mod = c.getLong(4) * 1000; val size = c.getLong(5); val mime = c.getString(6); val video = c.getInt(7) == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO
                val uri = ContentUris.withAppendedId(if (video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id).toString()
                var src: String; var d: String
                if (taken > 0 && plausible(taken)) { src = if (video) "video" else "exif"; d = stamp(taken) }
                else { val fn = Core.dateFromFilename(name); if (fn != null) { src = "name"; d = fn } else { src = "mtime"; d = stamp(mod) } }
                val folders = rel.trim('/').split('/').filter { it.isNotEmpty() }
                out += finish(uri, (folders + name).joinToString("/"), name, video, d, src, null, null, null, folders, size, mime, mod)
                if (++n % 200 == 0) progress(ScanProgress("read", n, total, name))
            }
        }
        return LibIndex(out.sortedByDescending { it.d }, emptyMap(), stamp(System.currentTimeMillis()))
    }

    // ---------- Ordner (SAF) ----------
    private data class Doc(val uri: Uri, val name: String, val mime: String, val size: Long, val mod: Long, val rel: String)

    private suspend fun walk(tree: Uri, progress: (ScanProgress) -> Unit): List<Doc> {
        val out = mutableListOf<Doc>()
        val rootId = DocumentsContract.getTreeDocumentId(tree)
        val stack = ArrayDeque(listOf(rootId to ""))
        val cols = arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME, DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_SIZE, DocumentsContract.Document.COLUMN_LAST_MODIFIED)
        while (stack.isNotEmpty()) {
            coroutineContext.ensureActive()
            val (docId, prefix) = stack.removeLast()
            val q: Cursor? = runCatching { cr.query(DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId), cols, null, null, null) }.getOrNull()
            q?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0); val name = c.getString(1) ?: continue; val mime = c.getString(2) ?: ""
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) { if (name !in SKIP && !name.startsWith(".")) stack.add(id to "$prefix$name/") }
                    else out += Doc(DocumentsContract.buildDocumentUriUsingTree(tree, id), name, mime, c.getLong(3), c.getLong(4), prefix + name)
                }
            }
            if (out.size % 500 < 50) progress(ScanProgress("walk", out.size, 0))
        }
        return out
    }

    private suspend fun scanFolder(tree: Uri, prev: LibIndex?, progress: (ScanProgress) -> Unit): LibIndex = coroutineScope {
        progress(ScanProgress("walk", 0, 0))
        val docs = walk(tree, progress)
        // 1.3.0: Abgleich – was ist neu, geändert oder entfernt?
        val known = prev?.items?.associateBy { it.rel }
        var reuse: List<MItem> = emptyList()
        var todo: Set<String>? = null
        if (known != null) {
            val mediaDocs = docs.filter { d -> val ext = d.name.substringAfterLast('.', "").lowercase(); (ext in IMG || ext in VID) && Core.snapName(d.name)?.kind != "overlay" }
            val plan = Core.planSync(known.mapValues { it.value.size to it.value.mt }, mediaDocs.map { Triple(it.rel, it.size, it.mod) })
            if (plan.unchanged) return@coroutineScope prev
            val same = mediaDocs.filter { it.rel in plan.same }
            reuse = same.map { d -> known[d.rel]!!.let { if (it.mt == 0L) it.copy(mt = d.mod) else it } }
            todo = plan.changed
        }
        // Snapchat-Export?
        val hist = docs.firstOrNull { it.name.equals("memories_history.json", true) }
        val history = hist?.let { runCatching { readHistory(it.uri) }.getOrNull() } ?: emptyMap()
        val dataDir = hist?.rel?.substringBeforeLast('/', "")
        val snapData = if (hist != null) docs.filter { it.rel.substringBeforeLast('/', "") == dataDir && it.name.endsWith(".json") }.associate { it.name to it.uri.toString() } else emptyMap()
        // 1.2.0: Instagram-/Facebook-Export (JSON oder HTML) – Datum und Ort aus den Export-Seiten
        val readTxt: (String) -> String? = { u -> runCatching { cr.openInputStream(Uri.parse(u))?.use { it.reader().readText() } }.getOrNull() }
        val meta = HashMap<String, Core.MetaEntry>()
        for (d in docs) {
            val pf = Core.metaPlatform(d.rel) ?: continue; if (d.size > 80L * 1024 * 1024) continue
            val txt = readTxt(d.uri.toString()) ?: continue
            val es = if (d.rel.endsWith(".html", true)) { if (!LOCAL_MEDIA.containsMatchIn(txt)) continue; Core.metaHtmlEntries(txt, pf) } else Social.metaJsonEntries(Social.parseJson(txt), pf)
            for (e in es) meta.putIfAbsent(e.key, e)
        }
        progress(ScanProgress("walk", docs.size, 0, "Social"))
        val social = if (todo != null) null else runCatching { Social.toJson(Social.build(docs.filter { it.name.endsWith(".html", true) || it.name.endsWith(".json", true) }.associate { it.rel to it.uri.toString() }, snapData, readTxt)) }.getOrNull()
        val overlays = mutableMapOf<String, String>()
        val media = mutableListOf<Doc>()
        for (d in docs) {
            val ext = d.name.substringAfterLast('.', "").lowercase()
            val sn = Core.snapName(d.name)
            if (sn != null && sn.kind == "overlay") { overlays[sn.key] = d.uri.toString(); continue }
            if ((ext in IMG || ext in VID) && (todo == null || d.rel in todo!!)) media += d
        }
        val total = media.size; val done = AtomicInteger(0)
        val chunks = media.chunked(maxOf(1, total / 6 + 1))
        val items = chunks.map { chunk ->
            async(Dispatchers.IO) {
                chunk.map { doc ->
                    ensureActive()
                    val ext = doc.name.substringAfterLast('.', "").lowercase(); val video = ext in VID
                    var src: String? = null; var d: String? = null; var lat: Double? = null; var lon: Double? = null
                    val sn = Core.snapName(doc.name)
                    history[sn?.key]?.let { h -> src = "snap"; d = stamp(h.utcMillis); lat = h.lat; lon = h.lon }
                    if (d == null && meta.isNotEmpty()) meta[Core.metaKey(doc.rel)]?.let { e -> d = e.d; src = e.platform; if (e.lat != null) { lat = e.lat; lon = e.lon } }
                    if (d == null && !video && ext in EXIF) runCatching {
                        cr.openFileDescriptor(doc.uri, "r")?.use { pfd ->
                            val ex = ExifInterface(pfd.fileDescriptor)
                            val dt = ex.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: ex.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED)
                            if (dt != null && !dt.startsWith("0000") && dt.length >= 19) { val s = dt.take(10).replace(':', '-') + " " + dt.substring(11, 19); if (s.take(4).toInt() >= Core.MIN_YEAR) { d = s; src = "exif" } }
                            ex.latLong?.let { if (it[0] != 0.0 || it[1] != 0.0) { lat = it[0]; lon = it[1] } }
                        }
                    }
                    if (d == null && video) runCatching {
                        val r = MediaMetadataRetriever(); try { r.setDataSource(ctx, doc.uri); r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE)?.let { parseVideoDate(it) }?.takeIf { plausible(it) }?.let { d = stamp(it); src = "video" } } finally { r.release() }
                    }
                    if (d == null) Core.dateFromFilename(doc.name)?.let { d = it; src = "name" }
                    val folders = doc.rel.split('/').dropLast(1)
                    if (d == null) {
                        var fr: Core.Range? = null; for (f in folders) Core.parseFolderRange(f)?.let { fr = it }
                        if (fr != null) { d = fr!!.from + " 12:00:00"; src = "folder" } else { d = stamp(doc.mod); src = "mtime" }
                    }
                    val n = done.incrementAndGet(); if (n % 25 == 0) progress(ScanProgress("read", n, total, doc.rel))
                    finish(doc.uri.toString(), doc.rel, doc.name, video, d!!, src!!, lat, lon, sn?.let { overlays[it.key] }, folders, doc.size, doc.mime, doc.mod)
                }
            }
        }.awaitAll().flatten()
        LibIndex((reuse + items).sortedByDescending { it.d }, snapData, stamp(System.currentTimeMillis()), social)
    }

    private fun finish(uri: String, rel: String, name: String, video: Boolean, d: String, src: String, lat: Double?, lon: Double?, overlay: String?, folders: List<String>, size: Long, mime: String?, mt: Long = 0): MItem {
        val album = folders.reversed().firstOrNull { !Core.isGenericFolder(it) && !Core.isCheckFolder(it) }
        val chk = Core.checkDate(d, src, folders)
        return MItem(idOf(rel), uri, rel, video, d, src, lat?.let { Math.round(it * 1e5) / 1e5 }, lon?.let { Math.round(it * 1e5) / 1e5 }, overlay, album,
            chk.status.takeIf { it != "ok" }, chk.range?.from?.takeIf { chk.status != "ok" }, chk.range?.to?.takeIf { chk.status != "ok" }, size, mime, mt = mt)
    }

    /** "20200131T132000.000Z" → ms */
    private fun parseVideoDate(s: String): Long? = runCatching {
        val m = Regex("^(\\d{4})(\\d{2})(\\d{2})T(\\d{2})(\\d{2})(\\d{2})").find(s) ?: return null
        val g = m.groupValues; Instant.parse("${g[1]}-${g[2]}-${g[3]}T${g[4]}:${g[5]}:${g[6]}Z").toEpochMilli()
    }.getOrNull()

    /** memories_history.json streamend lesen (die Datei kann > 20 MB groß sein). */
    private fun readHistory(uri: Uri): Map<String, Core.SnapEntry> {
        val out = HashMap<String, Core.SnapEntry>()
        cr.openInputStream(uri)?.use { ins ->
            JsonReader(ins.reader()).use { r ->
                r.beginObject()
                while (r.hasNext()) {
                    if (r.nextName() != "Saved Media") { r.skipValue(); continue }
                    r.beginArray()
                    while (r.hasNext()) {
                        var date: String? = null; var type: String? = null; var loc: String? = null; var link: String? = null
                        r.beginObject()
                        while (r.hasNext()) { when (r.nextName()) { "Date" -> date = r.nextString(); "Media Type" -> type = r.nextString(); "Location" -> loc = r.nextString(); "Download Link" -> link = r.nextString(); "Media Download Url" -> { val v = r.nextString(); if (link == null) link = v } else -> r.skipValue() } }
                        r.endObject()
                        Core.snapHistoryEntry(date, type, loc, link)?.let { out[it.key] = it }
                    }
                    r.endArray()
                }
                r.endObject()
            }
        }
        return out
    }

    // ---------- 1.2.0: Vom PC laden (Snap Chronik für Windows, „Aufs Handy“) ----------
    /** uri = "http://host:port|schlüssel|bibliotheks-id". Lädt nur den Index; Bilder kommen beim Ansehen direkt vom PC. */
    private fun scanPc(uri: String, progress: (ScanProgress) -> Unit): LibIndex {
        val (base, key, rid) = uri.split('|').let { Triple(it[0], it[1], it[2]) }
        dev.flondy.snapchronik.ui.PcLink.keys[dev.flondy.snapchronik.ui.PcLink.hostOf(base)] = key
        progress(ScanProgress("read", 0, 0, base))
        val txt = dev.flondy.snapchronik.ui.PcLink.get("$base/api/index/$rid") ?: throw IllegalStateException("PC nicht erreichbar: $base")
        val a = org.json.JSONObject(txt).getJSONArray("items")
        val enc = { r: String -> r.split('/').joinToString("/") { java.net.URLEncoder.encode(it, "UTF-8").replace("+", "%20") } }
        val items = (0 until a.length()).map { i -> val o = a.getJSONObject(i); val rel = o.getString("rel")
            MItem(o.getString("id"), "$base/m/$rid/${enc(rel)}", rel, o.optString("t") == "v", o.getString("d"), o.optString("src", "mtime"),
                if (o.has("lat")) o.getDouble("lat") else null, if (o.has("lon")) o.getDouble("lon") else null,
                o.optString("o").ifEmpty { null }?.let { "$base/m/$rid/${enc(it)}" }, o.optString("album").ifEmpty { null }, o.optString("c").ifEmpty { null }, size = o.optLong("size")) }
        return LibIndex(items.sortedByDescending { it.d }, emptyMap(), stamp(System.currentTimeMillis()))
    }
    /** Bibliotheken des PCs auflisten: [(id, name, anzahl)] */
    fun pcLibraries(base: String, key: String): List<Triple<String, String, Int>> {
        dev.flondy.snapchronik.ui.PcLink.keys[dev.flondy.snapchronik.ui.PcLink.hostOf(base)] = key
        val a = org.json.JSONArray(dev.flondy.snapchronik.ui.PcLink.get("$base/api/libraries") ?: throw IllegalStateException("PC nicht erreichbar"))
        return (0 until a.length()).map { a.getJSONObject(it).let { o -> Triple(o.getString("id"), o.optString("name"), o.optInt("count", -1)) } }
    }
}
