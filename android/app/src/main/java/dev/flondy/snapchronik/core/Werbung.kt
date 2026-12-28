package dev.flondy.snapchronik.core

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * 1.5.0 (§13): fertige Werbegrafiken und Story-Videos aus der Flondy-Werbe-Bibliothek
 * (https://flondy.github.io/app-store/werbung/index.json). Bilder werden zwischengespeichert;
 * ohne Internet zeigt die App eine eingebaute Auswahl (assets/werbung).
 */
object Werbung {
    const val INDEX = "https://flondy.github.io/app-store/werbung/index.json"
    const val APP = "snap-chronik"
    data class Ad(val app: String, val type: String, val lang: String, val url: String, val thumb: String, val w: Int, val h: Int, val video: Boolean, val asset: String? = null) {
        val key get() = asset ?: url
        val name get() = (asset ?: url).substringAfterLast('/')
    }
    /** Eingebaute Auswahl (echte Werbegrafiken aus der Bibliothek, Stand 1.5.0). */
    val BUILTIN = listOf(
        Ad(APP, "feed", "de", "", "", 1080, 1350, false, "werbung/feed_1.jpg"), Ad(APP, "feed", "de", "", "", 1080, 1350, false, "werbung/feed_2.jpg"),
        Ad(APP, "feed", "de", "", "", 1080, 1350, false, "werbung/feed_3.jpg"), Ad(APP, "feed", "de", "", "", 1080, 1350, false, "werbung/feed_4.jpg"),
        Ad(APP, "story", "de", "", "", 1080, 1920, false, "werbung/story_1.jpg"), Ad("flondy", "feed", "de", "", "", 1080, 1350, false, "werbung/flondy_1.jpg"),
    )

    fun parse(json: String): List<Ad> {
        val o = JSONObject(json); val base = o.optString("base", "https://flondy.github.io/app-store/"); val a = o.getJSONArray("items")
        return (0 until a.length()).map { a.getJSONObject(it) }.filter { it.optString("type") != "screenshot" }.map {
            val t = it.optString("type"); val u = base + it.optString("url")
            Ad(it.optString("app"), t, it.optString("lang"), u, base + it.optString("thumb", it.optString("url")), it.optInt("w"), it.optInt("h"), t == "video" || u.endsWith(".mp4"))
        }
    }
    /** Auswahl für diese App bzw. „Alle Flondy-Apps“: passende Sprache zuerst, dann sprachneutral, dann der Rest. */
    fun pick(all: List<Ad>, app: String, lang: String): List<Ad> {
        val l = all.filter { it.app == app }
        return l.filter { it.lang == lang } + l.filter { it.lang.isEmpty() } + l.filter { it.lang.isNotEmpty() && it.lang != lang }
    }

    private fun dir(ctx: Context) = File(ctx.cacheDir, "share/werbung").apply { mkdirs() }
    private fun get(url: String, f: File): Boolean = runCatching {
        val c = URL(url).openConnection() as HttpURLConnection; c.connectTimeout = 8000; c.readTimeout = 20000
        try { if (c.responseCode != 200) return false; val tmp = File(f.path + ".tmp"); c.inputStream.use { i -> tmp.outputStream().use { i.copyTo(it) } }; tmp.renameTo(f) } finally { c.disconnect() }
    }.getOrDefault(false)

    /** Index laden (höchstens einmal am Tag neu), sonst zwischengespeicherte Fassung, sonst null. */
    fun index(ctx: Context, force: Boolean = false): List<Ad>? {
        val f = File(dir(ctx), "index.json")
        if (force || !f.exists() || System.currentTimeMillis() - f.lastModified() > 86_400_000L) get(INDEX, f)
        return runCatching { parse(f.readText()) }.getOrNull()
    }
    /** Datei (Vorschaubild oder Original) lokal bereitstellen. */
    fun file(ctx: Context, url: String): File? {
        val f = File(dir(ctx), url.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_"))
        return if (f.exists() && f.length() > 0 || get(url, f)) f else null
    }
    /** Teilbare Uri (eingebaute Grafik wird in den Cache kopiert). */
    fun shareUri(ctx: Context, ad: Ad): Uri? = runCatching {
        val f = if (ad.asset != null) File(dir(ctx), ad.name).also { o -> if (!o.exists()) ctx.assets.open(ad.asset).use { i -> o.outputStream().use { i.copyTo(it) } } } else file(ctx, ad.url)
        f?.let { Capture.fileUri(ctx, it) }
    }.getOrNull()
    /** In der Galerie speichern (Bilder/Flondy/Snap Chronik bzw. Filme/Flondy/Snap Chronik). */
    fun save(ctx: Context, ad: Ad): Boolean = runCatching {
        val src = if (ad.asset != null) null else file(ctx, ad.url) ?: return false
        val open = { if (ad.asset != null) ctx.assets.open(ad.asset) else src!!.inputStream() }
        if (Build.VERSION.SDK_INT >= 29) {
            val base = if (ad.video) MediaStore.Video.Media.EXTERNAL_CONTENT_URI else MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            val cv = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "SnapChronik_" + ad.name); put(MediaStore.MediaColumns.MIME_TYPE, if (ad.video) "video/mp4" else "image/jpeg")
                put(MediaStore.MediaColumns.RELATIVE_PATH, (if (ad.video) android.os.Environment.DIRECTORY_MOVIES else android.os.Environment.DIRECTORY_PICTURES) + "/" + Capture.DIR)
            }
            val uri = ctx.contentResolver.insert(base, cv) ?: return false
            ctx.contentResolver.openOutputStream(uri)?.use { o -> open().use { it.copyTo(o) } } != null
        } else {
            val d = File(ctx.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES) ?: ctx.filesDir, Capture.DIR).apply { mkdirs() }
            File(d, "SnapChronik_" + ad.name).outputStream().use { o -> open().use { it.copyTo(o) } }; true
        }
    }.getOrDefault(false)
}
