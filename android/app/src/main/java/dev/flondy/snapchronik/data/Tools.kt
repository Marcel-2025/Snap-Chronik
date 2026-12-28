package dev.flondy.snapchronik.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.exifinterface.media.ExifInterface
import dev.flondy.snapchronik.core.Core
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.time.LocalDate

/** Premium-Werkzeuge: Datum reparieren, sortiert kopieren, Duplikate. */
class Tools(private val ctx: Context) {
    private val cr = ctx.contentResolver

    data class Proposal(val date: String, val why: String)

    /** Wie Windows repairProposal: nur JPG ohne EXIF-Datum, aus Snapchat/Dateiname, sonst Mitte des Ordner-Zeitraums. */
    fun proposal(it: MItem): Proposal? {
        if (it.video || !Regex("\\.jpe?g$", RegexOption.IGNORE_CASE).containsMatchIn(it.rel) || it.src == "exif" || it.demo >= 0) return null
        if (it.src == "snap" || it.src == "name") return Proposal(it.d, if (it.src == "snap") "Snapchat-Export" else "Dateiname")
        if (it.rangeFrom != null && it.rangeTo != null) {
            val a = LocalDate.parse(it.rangeFrom); val b = LocalDate.parse(it.rangeTo)
            val mid = a.plusDays((b.toEpochDay() - a.toEpochDay()) / 2)
            return Proposal("$mid 12:00:00", "Ordnername " + Core.fmtRange(it.rangeFrom, it.rangeTo))
        }
        return null
    }

    /** Schreibt das Aufnahmedatum (und Ort) direkt in die Datei. Nur bei Ordner-Bibliotheken (Schreibrecht über die Ordnerfreigabe). */
    suspend fun repair(items: List<MItem>, progress: (Int, Int) -> Unit): Pair<Int, Int> = withContext(Dispatchers.IO) {
        var ok = 0; var fail = 0
        items.forEachIndexed { i, it ->
            val p = proposal(it) ?: return@forEachIndexed
            runCatching {
                cr.openFileDescriptor(Uri.parse(it.uri), "rw")!!.use { pfd ->
                    val ex = ExifInterface(pfd.fileDescriptor)
                    val s = p.date.replace('-', ':').take(19)
                    ex.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, s); ex.setAttribute(ExifInterface.TAG_DATETIME_DIGITIZED, s); ex.setAttribute(ExifInterface.TAG_DATETIME, s)
                    if (it.lat != null && it.lon != null && ex.latLong == null) ex.setLatLong(it.lat, it.lon)
                    ex.saveAttributes()
                }
                ok++
            }.onFailure { fail++ }
            progress(i + 1, items.size)
        }
        ok to fail
    }

    /** Kopiert nach Jahr/Monat in den gewählten Zielordner (Tree-Uri). Vorhandene Dateien werden übersprungen. */
    suspend fun sortCopy(items: List<MItem>, target: Uri, lang: String, progress: (Int, Int) -> Unit): Triple<Int, Int, Int> = withContext(Dispatchers.IO) {
        var copied = 0; var skipped = 0; var failed = 0
        val rootDoc = DocumentsContract.buildDocumentUriUsingTree(target, DocumentsContract.getTreeDocumentId(target))
        val dirCache = HashMap<String, Uri>()
        fun child(parent: Uri, name: String): Uri? {
            val pid = DocumentsContract.getDocumentId(parent)
            cr.query(DocumentsContract.buildChildDocumentsUriUsingTree(target, pid), arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c ->
                while (c.moveToNext()) if (c.getString(1) == name) return DocumentsContract.buildDocumentUriUsingTree(target, c.getString(0))
            }
            return null
        }
        fun dir(path: String): Uri {
            dirCache[path]?.let { return it }
            var cur = rootDoc; var acc = ""
            for (part in path.split('/')) {
                acc = if (acc.isEmpty()) part else "$acc/$part"
                cur = dirCache[acc] ?: (child(cur, part) ?: DocumentsContract.createDocument(cr, cur, DocumentsContract.Document.MIME_TYPE_DIR, part)!!).also { dirCache[acc] = it }
            }
            return cur
        }
        items.forEachIndexed { i, it ->
            runCatching {
                val rel = Core.sortedTarget(it.d, it.name, lang)
                val d = dir(rel.substringBeforeLast('/')); val name = rel.substringAfterLast('/')
                if (child(d, name) != null) { skipped++; return@runCatching }
                val dst = DocumentsContract.createDocument(cr, d, it.mime ?: "application/octet-stream", name)!!
                cr.openInputStream(Uri.parse(it.uri))!!.use { ins -> cr.openOutputStream(dst)!!.use { out -> ins.copyTo(out, 256 * 1024) } }
                copied++
            }.onFailure { failed++ }
            progress(i + 1, items.size)
        }
        Triple(copied, skipped, failed)
    }

    /** Duplikate: gleiche Größe, dann Fingerabdruck aus Anfang und Ende der Datei. */
    suspend fun duplicates(items: List<MItem>, progress: (Int, Int) -> Unit): List<List<MItem>> = withContext(Dispatchers.IO) {
        val cand = items.filter { it.size > 0 }.groupBy { it.size }.values.filter { it.size > 1 }.flatten()
        val byHash = HashMap<String, MutableList<MItem>>()
        cand.forEachIndexed { i, it ->
            runCatching {
                val md = MessageDigest.getInstance("SHA-1"); md.update(it.size.toString().toByteArray())
                cr.openFileDescriptor(Uri.parse(it.uri), "r")!!.use { pfd ->
                    java.io.FileInputStream(pfd.fileDescriptor).channel.use { ch ->
                        val buf = java.nio.ByteBuffer.allocate(65536); ch.read(buf, 0); md.update(buf.array(), 0, buf.position())
                        if (it.size > 131072) { buf.clear(); ch.read(buf, it.size - 65536); md.update(buf.array(), 0, buf.position()) }
                    }
                }
                byHash.getOrPut(md.digest().joinToString("") { b -> "%02x".format(b) }) { mutableListOf() }.add(it)
            }
            if (i % 20 == 0) progress(i + 1, cand.size)
        }
        byHash.values.filter { it.size > 1 }
    }

    /** Snapchat-Daten (Chats, Freunde, Konto …) aus den JSON-Dateien des Exports. */
    fun readSnapJson(uri: String): String? = runCatching { cr.openInputStream(Uri.parse(uri))?.use { it.reader().readText() } }.getOrNull()
}
