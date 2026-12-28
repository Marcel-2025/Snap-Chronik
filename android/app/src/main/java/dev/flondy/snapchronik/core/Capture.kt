package dev.flondy.snapchronik.core

import android.app.Activity
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.view.PixelCopy
import androidx.core.content.FileProvider
import androidx.core.view.drawToBitmap
import kotlinx.coroutines.suspendCancellableCoroutine
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.coroutines.resume

/**
 * 1.4.2 (§8 der Zentralen Regeln): eigene Screenshots der App.
 * Ablage: Bilder/Flondy/Snap Chronik (MediaStore, ohne Speicher-Berechtigung). Wenn das nicht geht (Android 8/9, Tests):
 * App-Ordner Pictures/Flondy/Snap Chronik. Nichts wird hochgeladen.
 */
object Capture {
    const val DIR = "Flondy/Snap Chronik"
    /** Nur für Tests: MediaStore auslassen (Robolectric speichert dort nichts). */
    @Volatile var filesOnly = false
    data class Shot(val uri: Uri, val name: String, val time: Long, val video: Boolean)

    fun fileName(now: Date = Date()): String = "SnapChronik_" + SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.ROOT).format(now) + ".png"

    /** Bild des App-Fensters (ohne Statusleiste/Navigationsleiste des Systems). */
    suspend fun grab(activity: Activity): Bitmap? {
        val v = activity.window.decorView
        if (v.width <= 0 || v.height <= 0) return null
        val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
        val ok = runCatching {
            suspendCancellableCoroutine { c ->
                PixelCopy.request(activity.window, bmp, { r -> if (c.isActive) c.resume(r == PixelCopy.SUCCESS) }, Handler(Looper.getMainLooper()))
            }
        }.getOrDefault(false)
        return if (ok) bmp else runCatching { v.drawToBitmap() }.getOrNull()
    }

    private fun fallbackDir(ctx: Context): File = File(ctx.getExternalFilesDir(android.os.Environment.DIRECTORY_PICTURES) ?: ctx.filesDir, DIR).apply { mkdirs() }

    /** Speichert das Bild als PNG und gibt eine teilbare Uri zurück. */
    fun savePng(ctx: Context, bmp: Bitmap, name: String = fileName()): Uri? {
        if (Build.VERSION.SDK_INT >= 29 && !filesOnly) runCatching {
            val cv = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name); put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, android.os.Environment.DIRECTORY_PICTURES + "/" + DIR); put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv) ?: error("kein MediaStore")
            val ok = ctx.contentResolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } == true
            if (!ok) { ctx.contentResolver.delete(uri, null, null); error("nicht geschrieben") }
            ctx.contentResolver.update(uri, ContentValues().apply { put(MediaStore.Images.Media.IS_PENDING, 0) }, null, null)
            return uri
        }
        return runCatching {
            val f = File(fallbackDir(ctx), name); f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            fileUri(ctx, f)
        }.getOrNull()
    }

    fun fileUri(ctx: Context, f: File): Uri = FileProvider.getUriForFile(ctx, ctx.packageName + ".files", f)

    /** Teilen-Karte im Cache (wird beim nächsten Teilen überschrieben). */
    fun saveCard(ctx: Context, bmp: Bitmap): Uri? = runCatching {
        val d = File(ctx.cacheDir, "share").apply { mkdirs() }; val f = File(d, "SnapChronik_Teilen.png")
        f.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }; fileUri(ctx, f)
    }.getOrNull()

    /** Eigene Screenshots und Aufnahmen, neueste zuerst. */
    fun list(ctx: Context): List<Shot> {
        val out = ArrayList<Shot>()
        if (Build.VERSION.SDK_INT >= 29 && !filesOnly) {
            for ((base, video) in listOf(MediaStore.Images.Media.EXTERNAL_CONTENT_URI to false, MediaStore.Video.Media.EXTERNAL_CONTENT_URI to true)) runCatching {
                ctx.contentResolver.query(base, arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, MediaStore.MediaColumns.DATE_ADDED),
                    "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?", arrayOf("%/$DIR/%"), "${MediaStore.MediaColumns.DATE_ADDED} DESC")?.use { c ->
                    while (c.moveToNext()) out += Shot(ContentUris.withAppendedId(base, c.getLong(0)), c.getString(1) ?: "", c.getLong(2) * 1000, video)
                }
            }
        }
        fallbackDir(ctx).listFiles()?.filter { it.isFile && Regex("\\.(png|jpe?g|mp4)$", RegexOption.IGNORE_CASE).containsMatchIn(it.name) }?.forEach {
            out += Shot(fileUri(ctx, it), it.name, it.lastModified(), it.name.endsWith(".mp4", true))
        }
        return out.sortedByDescending { it.time }
    }

    fun delete(ctx: Context, s: Shot): Boolean = runCatching {
        if (s.uri.authority == ctx.packageName + ".files") File(fallbackDir(ctx), s.name).delete() else ctx.contentResolver.delete(s.uri, null, null) > 0
    }.getOrDefault(false)
}
