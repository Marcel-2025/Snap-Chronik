package dev.flondy.snapchronik.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.DocumentsContract
import android.util.LruCache
import android.util.Size
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import dev.flondy.snapchronik.data.Demo
import dev.flondy.snapchronik.data.MItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

/** Vorschaubilder ohne Fremdbibliothek: Speicher-Cache + Datei-Cache, System-Thumbnails wo möglich. */
object Thumbs {
    private val mem = object : LruCache<String, Bitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) { override fun sizeOf(key: String, value: Bitmap) = value.byteCount }
    private val gate = Semaphore(6)
    /** 1.4.1: Anzahl laufender Anfragen sichtbarer Kacheln – das Vorab-Erzeugen im Hintergrund wartet solange. */
    val busy = java.util.concurrent.atomic.AtomicInteger(0)
    var cacheDir: File? = null

    fun cached(key: String): Bitmap? = mem.get(key)
    /** 1.4.3: Vorschaubilder einer Datei vergessen (z. B. nach dem Verschieben in den privaten Bereich). */
    fun forget(id: String) { mem.snapshot().keys.filter { it.startsWith(id + "_") }.forEach { mem.remove(it) }; cacheDir?.listFiles { f -> f.name.startsWith(id + "_") }?.forEach { it.delete() } }

    suspend fun load(ctx: Context, item: MItem, size: Int = 320): Bitmap? {
        val key = item.id + "_" + size
        mem.get(key)?.let { return it }
        busy.incrementAndGet()
        try { return gate.withPermit {
            withContext(Dispatchers.IO) {
                val b = runCatching { if (item.demo >= 0) Demo.bitmap(item, size) else fromDisk(item.id, size) ?: make(ctx, item, size)?.also { toDisk(item.id, size, it) } }.getOrNull()
                b?.also { mem.put(key, it); Ratios.put(item.id, it.width, it.height) }
            }
        } } finally { busy.decrementAndGet() }
    }

    /**
     * 1.4.1: Sofort-Vorschau – die kleine Vorschau, die Kameras/Handys schon in jedes JPEG schreiben (EXIF).
     * Liest nur den Dateianfang, nicht das ganze Foto. Wird nur genommen, wenn sie das ganze Bild zeigt (gleiches Seitenverhältnis).
     */
    suspend fun quick(ctx: Context, item: MItem): Bitmap? {
        if (item.video || item.demo >= 0) return null
        val key = item.id + "_q"; mem.get(key)?.let { return it }
        val n = item.rel.lowercase(); if (!(n.endsWith(".jpg") || n.endsWith(".jpeg"))) return null
        return withContext(Dispatchers.IO) {
            runCatching {
                val uri = Uri.parse(item.uri); if (uri.scheme == "http" || uri.scheme == "https") return@runCatching null
                ctx.contentResolver.openInputStream(uri)?.use { st ->
                    val ex = androidx.exifinterface.media.ExifInterface(st)
                    val raw = ex.thumbnailBitmap ?: return@use null
                    val deg = when (ex.getAttributeInt(androidx.exifinterface.media.ExifInterface.TAG_ORIENTATION, 1)) { 6, 5 -> 90; 3, 4 -> 180; 8, 7 -> 270; else -> 0 }
                    var w = ex.getAttributeInt(androidx.exifinterface.media.ExifInterface.TAG_PIXEL_X_DIMENSION, 0).takeIf { it > 0 } ?: ex.getAttributeInt(androidx.exifinterface.media.ExifInterface.TAG_IMAGE_WIDTH, 0)
                    var h = ex.getAttributeInt(androidx.exifinterface.media.ExifInterface.TAG_PIXEL_Y_DIMENSION, 0).takeIf { it > 0 } ?: ex.getAttributeInt(androidx.exifinterface.media.ExifInterface.TAG_IMAGE_LENGTH, 0)
                    if (w <= 0 || h <= 0) return@use null
                    if (abs(raw.width.toFloat() / raw.height - w.toFloat() / h) > 0.03f * maxOf(raw.width.toFloat() / raw.height, w.toFloat() / h)) return@use null   // Ränder/Ausschnitt → nicht nehmen
                    if (deg == 0) raw else Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, android.graphics.Matrix().apply { postRotate(deg.toFloat()) }, true)
                }
            }.getOrNull()?.also { mem.put(key, it) }
        }
    }

    suspend fun loadUri(ctx: Context, uri: String, size: Int): Bitmap? = withContext(Dispatchers.IO) {
        if (uri == "demo-overlay") return@withContext Demo.overlay(size)
        mem.get(uri + size) ?: runCatching { decode(ctx, Uri.parse(uri), size) }.getOrNull()?.also { mem.put(uri + size, it) }
    }

    fun onDisk(id: String, size: Int) = f(id, size)?.exists() == true
    /** Nur auf Platte erzeugen (für das Vorab-Erzeugen im Hintergrund, ohne den Speicher-Cache zu füllen). */
    fun ensure(ctx: Context, item: MItem, size: Int) {
        if (item.demo >= 0) return
        if (onDisk(item.id, size)) { if (Ratios.map[item.id] == null) f(item.id, size)?.let { val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(it.path, o); Ratios.put(item.id, o.outWidth, o.outHeight) }; return }
        runCatching { make(ctx, item, size)?.let { toDisk(item.id, size, it); Ratios.put(item.id, it.width, it.height); it.recycle() } }
    }

    // 1.2.2: „_w“ = Vorschaubild zeigt immer das ganze Bild (ältere Vorschauen konnten Ausschnitte sein) → werden neu erzeugt
    private fun f(id: String, size: Int) = cacheDir?.let { File(it, "${id}_${size}_w.jpg") }
    private fun fromDisk(id: String, size: Int): Bitmap? = f(id, size)?.takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }
    private fun toDisk(id: String, size: Int, b: Bitmap) { f(id, size)?.let { runCatching { it.parentFile?.mkdirs(); it.outputStream().use { o -> b.compress(Bitmap.CompressFormat.JPEG, 82, o) } } } }

    private fun make(ctx: Context, item: MItem, size: Int): Bitmap? {
        val uri = Uri.parse(item.uri); val cr = ctx.contentResolver
        if (uri.scheme == "http" || uri.scheme == "https") {
            // PC-Bibliothek: erst das fertige Vorschaubild vom PC, sonst das Original
            Regex("^(https?://[^/]+)/m/([a-z0-9]+)/").find(item.uri)?.let { m -> PcLink.bytes("${m.groupValues[1]}/t/${m.groupValues[2]}/${item.id}.jpg")?.let { b -> BitmapFactory.decodeByteArray(b, 0, b.size)?.let { return it } } }
            if (item.video) return null
            return decode(ctx, uri, size)
        }
        // Fotos: System-Vorschau nur, wenn sie das ganze Bild zeigt (gleiches Seitenverhältnis wie das Original), sonst selbst verkleinern
        val orig = if (!item.video) runCatching { sizeOf(ctx, uri) }.getOrNull() else null
        fun whole(b: Bitmap?): Bitmap? = b?.takeIf { orig == null || abs(it.width.toFloat() / it.height - orig.first.toFloat() / orig.second) <= 0.03f * maxOf(it.width.toFloat() / it.height, orig.first.toFloat() / orig.second) }
        if (Build.VERSION.SDK_INT >= 29 && uri.authority == "media") runCatching { whole(cr.loadThumbnail(uri, Size(size, size), null))?.let { return it } }
        if (!item.video && orig != null) decode(ctx, uri, size)?.let { return it }
        if (DocumentsContract.isDocumentUri(ctx, uri)) runCatching { whole(DocumentsContract.getDocumentThumbnail(cr, uri, android.graphics.Point(size, size), null))?.let { return it } }
        if (item.video) {
            val r = MediaMetadataRetriever()
            return try { r.setDataSource(ctx, uri); if (Build.VERSION.SDK_INT >= 27) r.getScaledFrameAtTime(300_000, MediaMetadataRetriever.OPTION_CLOSEST_SYNC, size, size) else r.getFrameAtTime(300_000) } catch (_: Exception) { null } finally { r.release() }
        }
        return decode(ctx, uri, size)
    }

    fun decode(ctx: Context, uri: Uri, size: Int): Bitmap? {
        if (uri.scheme == "http" || uri.scheme == "https") { val b = PcLink.bytes(uri.toString()) ?: return null
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeByteArray(b, 0, b.size, o)
            var s = 1; while (o.outWidth / (s * 2) >= size && o.outHeight / (s * 2) >= size) s *= 2
            return BitmapFactory.decodeByteArray(b, 0, b.size, BitmapFactory.Options().apply { inSampleSize = s }) }
        val cr = ctx.contentResolver
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
        var s = 1; while (o.outWidth / (s * 2) >= size && o.outHeight / (s * 2) >= size) s *= 2
        val b = cr.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) } ?: return null
        // 1.2.2: EXIF-Drehung beachten (Handyfotos im Hochformat werden oft quer gespeichert)
        val deg = orientation(ctx, uri); if (deg == 0) return b
        val r = Bitmap.createBitmap(b, 0, 0, b.width, b.height, android.graphics.Matrix().apply { postRotate(deg.toFloat()) }, true); if (r != b) b.recycle(); return r
    }

    private fun orientation(ctx: Context, uri: Uri): Int = runCatching {
        ctx.contentResolver.openInputStream(uri)?.use { when (androidx.exifinterface.media.ExifInterface(it).getAttributeInt(androidx.exifinterface.media.ExifInterface.TAG_ORIENTATION, 1)) { 6, 5 -> 90; 3, 4 -> 180; 8, 7 -> 270; else -> 0 } } ?: 0
    }.getOrDefault(0)

    /** Größe des Originals (nach EXIF-Drehung), ohne das Bild zu laden. */
    fun sizeOf(ctx: Context, uri: Uri): Pair<Int, Int>? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, o) }
        if (o.outWidth <= 0 || o.outHeight <= 0) return null
        val d = orientation(ctx, uri); return if (d == 90 || d == 270) o.outHeight to o.outWidth else o.outWidth to o.outHeight
    }
}

/** Kachelbild mit weichem Einblenden. */
@Composable
fun ThumbImage(item: MItem, modifier: Modifier = Modifier, size: Int = 320, scale: ContentScale = ContentScale.Fit) {
    val ctx = LocalContext.current
    var bmp by remember(item.id, size) { mutableStateOf(Thumbs.cached(item.id + "_" + size)) }
    var low by remember(item.id) { mutableStateOf<Bitmap?>(null) }
    val a by animateFloatAsState(if (bmp != null) 1f else 0f, tween(if (Motion.reduced) 0 else 420), label = "fade")
    // 1.4.1: zuerst die Sofort-Vorschau aus der Datei, das scharfe Vorschaubild kommt darüber
    LaunchedEffect(item.id, size) { if (bmp == null && !Thumbs.onDisk(item.id, size)) low = Thumbs.quick(ctx, item) }
    LaunchedEffect(item.id, size) { if (bmp == null) bmp = Thumbs.load(ctx, item, size) }
    if (bmp == null || a < 1f) low?.let { Image(it.asImageBitmap(), null, modifier, contentScale = scale) }
    bmp?.let { Image(it.asImageBitmap(), null, modifier.alpha(a), contentScale = scale) }
}

@Composable
fun UriImage(uri: String, modifier: Modifier = Modifier, size: Int = 1080, scale: ContentScale = ContentScale.Fit) {
    val ctx = LocalContext.current
    var bmp by remember(uri, size) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(uri, size) { bmp = Thumbs.loadUri(ctx, uri, size) }
    bmp?.let { Image(it.asImageBitmap(), null, modifier, contentScale = scale) }
}

object Motion { @Volatile var reduced = false }
