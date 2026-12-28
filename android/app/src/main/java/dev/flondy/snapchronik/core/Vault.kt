package dev.flondy.snapchronik.core

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.provider.MediaStore
import dev.flondy.snapchronik.data.MItem
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * 1.4.3: Privater Bereich.
 * Dateien werden in den internen App Speicher kopiert (filesDir/privat, für andere Apps und die Galerie unsichtbar,
 * nicht in der Cloud Sicherung) und das Original danach gelöscht. Sie erscheinen dann nur noch hier.
 */
object Vault {
    const val DIR = "privat"
    data class Entry(val id: String, val file: String, val name: String, val video: Boolean, val d: String, val lat: Double?, val lon: Double?, val added: Long, val size: Long)

    fun dir(ctx: Context): File = File(ctx.filesDir, DIR).apply { mkdirs() }
    private fun indexFile(ctx: Context) = File(dir(ctx), "index.json")
    private val lock = Any()

    fun list(ctx: Context): List<Entry> = synchronized(lock) {
        val f = indexFile(ctx); if (!f.exists()) return emptyList()
        runCatching {
            val a = JSONArray(f.readText()); (0 until a.length()).map { i -> val o = a.getJSONObject(i)
                Entry(o.getString("id"), o.getString("file"), o.optString("name"), o.optBoolean("video"), o.optString("d"),
                    if (o.has("lat")) o.getDouble("lat") else null, if (o.has("lon")) o.getDouble("lon") else null, o.optLong("added"), o.optLong("size"))
            }.filter { File(dir(ctx), it.file).exists() }.sortedByDescending { it.d }
        }.getOrDefault(emptyList())
    }

    private fun save(ctx: Context, l: List<Entry>) = synchronized(lock) {
        val a = JSONArray(); l.forEach { e -> a.put(JSONObject().apply {
            put("id", e.id); put("file", e.file); put("name", e.name); put("video", e.video); put("d", e.d); put("added", e.added); put("size", e.size)
            e.lat?.let { put("lat", it) }; e.lon?.let { put("lon", it) } }) }
        val tmp = File(dir(ctx), "index.tmp"); tmp.writeText(a.toString()); tmp.renameTo(indexFile(ctx))
    }

    fun fileOf(ctx: Context, e: Entry) = File(dir(ctx), e.file)

    /** Eintrag als MItem für Großansicht und Vorschaubilder (Kennung „privat:“ trennt ihn vom normalen Index). */
    fun toItem(ctx: Context, e: Entry) = MItem(id = "privat:" + e.id, uri = Uri.fromFile(fileOf(ctx, e)).toString(), rel = e.name, video = e.video, d = e.d, src = "privat", lat = e.lat, lon = e.lon)
    fun isPrivate(m: MItem) = m.src == "privat"

    /** Kopiert die Dateien in den privaten Bereich. Gibt je erfolgreicher Kopie den neuen Eintrag zurück. */
    fun copyIn(ctx: Context, items: List<MItem>): List<Pair<MItem, Entry>> {
        val out = ArrayList<Pair<MItem, Entry>>(); val cur = list(ctx).toMutableList()
        for (m in items) {
            if (m.demo >= 0 || m.uri.startsWith("http") || isPrivate(m)) continue
            val ext = m.rel.substringAfterLast('.', if (m.video) "mp4" else "jpg").lowercase().take(5)
            val id = UUID.randomUUID().toString(); val f = File(dir(ctx), "$id.$ext")
            val ok = runCatching { ctx.contentResolver.openInputStream(Uri.parse(m.uri))!!.use { i -> f.outputStream().use { o -> i.copyTo(o) } }; f.length() > 0 }.getOrDefault(false)
            if (!ok) { f.delete(); continue }
            val e = Entry(id, f.name, m.rel.substringAfterLast('/'), m.video, m.d, m.lat, m.lon, System.currentTimeMillis(), f.length())
            cur += e; out += m to e
        }
        save(ctx, cur); return out
    }

    /** Nimmt Einträge wieder heraus (z. B. wenn das Original nicht gelöscht werden durfte). */
    fun drop(ctx: Context, ids: Collection<String>) {
        val l = list(ctx); l.filter { it.id in ids }.forEach { fileOf(ctx, it).delete() }; save(ctx, l.filter { it.id !in ids })
    }

    /** Zurück in die Galerie: Bilder nach Bilder/Snap Chronik, Videos nach Filme/Snap Chronik. */
    fun restore(ctx: Context, e: Entry): Uri? {
        val src = fileOf(ctx, e); if (!src.exists()) return null
        val mime = mime(e.name, e.video)
        val uri = if (Build.VERSION.SDK_INT >= 29) runCatching {
            val base = if (e.video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            val cv = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, e.name); put(MediaStore.MediaColumns.MIME_TYPE, mime)
                put(MediaStore.MediaColumns.RELATIVE_PATH, (if (e.video) "Movies" else "Pictures") + "/Snap Chronik")
                millis(e.d)?.let { put(MediaStore.MediaColumns.DATE_TAKEN, it) }
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }
            val u = ctx.contentResolver.insert(base, cv)!!
            ctx.contentResolver.openOutputStream(u)!!.use { o -> src.inputStream().use { it.copyTo(o) } }
            ctx.contentResolver.update(u, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null); u
        }.getOrNull() else runCatching {
            val d = File(ctx.getExternalFilesDir(if (e.video) android.os.Environment.DIRECTORY_MOVIES else android.os.Environment.DIRECTORY_PICTURES), "Snap Chronik").apply { mkdirs() }
            val t = File(d, e.name); src.copyTo(t, overwrite = true); Uri.fromFile(t)
        }.getOrNull()
        if (uri != null) drop(ctx, listOf(e.id))
        return uri
    }

    /** „2024-05-01 12:34:56“ oder „2024-05-01T12:34:56“ → Millisekunden (Ortszeit). */
    fun millis(d: String): Long? = runCatching { java.time.LocalDateTime.parse(d.take(19).replace(' ', 'T')).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() }.getOrNull()

    fun mime(name: String, video: Boolean): String = when (name.substringAfterLast('.').lowercase()) {
        "png" -> "image/png"; "webp" -> "image/webp"; "gif" -> "image/gif"; "heic", "heif" -> "image/heic"
        "mov" -> "video/quicktime"; "webm" -> "video/webm"; "3gp" -> "video/3gpp"; "mkv" -> "video/x-matroska"
        else -> if (video) "video/mp4" else "image/jpeg"
    }

    /**
     * Löscht die Originale. Ordner (Dokumente) direkt; Galerie Dateien sammelt die Funktion als MediaStore Uris,
     * denn deren Löschen muss Android ab Version 11 einmal bestätigen lassen.
     */
    fun deleteOriginals(ctx: Context, items: List<MItem>): Pair<List<MItem>, List<Pair<MItem, Uri>>> {
        val done = ArrayList<MItem>(); val ask = ArrayList<Pair<MItem, Uri>>(); val cr = ctx.contentResolver
        for (m in items) {
            val u = Uri.parse(m.uri)
            if (u.authority == MediaStore.AUTHORITY) { ask += m to u; continue }
            val ok = runCatching { DocumentsContract.isDocumentUri(ctx, u) && DocumentsContract.deleteDocument(cr, u) }.getOrDefault(false)
            if (ok) { done += m; continue }
            mediaUriFor(ctx, u)?.let { ask += m to it }
        }
        return done to ask
    }

    /** Zu einer Ordner Datei (Dokument „primary:DCIM/Camera/x.jpg“) den Galerie Eintrag suchen. */
    fun mediaUriFor(ctx: Context, u: Uri): Uri? {
        if (Build.VERSION.SDK_INT < 29) return null
        val doc = runCatching { DocumentsContract.getDocumentId(u) }.getOrNull() ?: return null
        val path = doc.substringAfter(':', ""); if (path.isEmpty()) return null
        val name = path.substringAfterLast('/'); val rel = path.substringBeforeLast('/', "") + "/"
        val base = MediaStore.Files.getContentUri("external")
        return runCatching { ctx.contentResolver.query(base, arrayOf(MediaStore.MediaColumns._ID), "${MediaStore.MediaColumns.DISPLAY_NAME}=? AND ${MediaStore.MediaColumns.RELATIVE_PATH}=?", arrayOf(name, rel), null)?.use { c ->
            if (c.moveToFirst()) ContentUris.withAppendedId(base, c.getLong(0)) else null } }.getOrNull()
    }
}
