package dev.flondy.snapchronik.data

import android.content.Context
import android.content.SharedPreferences
import java.io.File

/** Einstellungen, Bibliotheken, Index und Favoriten – alles lokal auf dem Gerät. */
class Repo(private val ctx: Context) {
    private val prefs: SharedPreferences = ctx.getSharedPreferences("snapchronik", Context.MODE_PRIVATE)
    private fun dir(id: String) = File(ctx.filesDir, "libraries/$id").apply { mkdirs() }

    var libraries: List<Library>
        get() = Library.listFrom(prefs.getString("libraries", null))
        set(v) = prefs.edit().putString("libraries", Library.listTo(v)).apply()

    fun saveIndex(id: String, idx: LibIndex) {
        val f = File(dir(id), "index.json"); val tmp = File(dir(id), "index.json.tmp")
        tmp.writeText(idx.toJson()); tmp.renameTo(f)
    }
    fun saveSocial(id: String, json: String) { File(dir(id), "social.json").writeText(json) }
    fun loadSocial(id: String): String? = File(dir(id), "social.json").takeIf { it.exists() }?.readText()
    /** Namenslisten früherer Exporte für „Wer ist neu, wer hat entfolgt“ (nur lokal). */
    fun loadSnapshots(): String? = File(ctx.filesDir, "social_snapshots.json").takeIf { it.exists() }?.readText()
    fun saveSnapshots(s: String) { File(ctx.filesDir, "social_snapshots.json").writeText(s) }
    fun loadIndex(id: String): LibIndex? = File(dir(id), "index.json").takeIf { it.exists() }?.let { runCatching { LibIndex.fromJson(it.readText()) }.getOrNull() }
    fun removeLibrary(id: String) { libraries = libraries.filter { it.id != id }; File(ctx.filesDir, "libraries/$id").deleteRecursively() }

    /** 1.3.0: eigene Alben je Bibliothek */
    fun albums(id: String): List<UAlbum> = UAlbum.listFrom(File(dir(id), "albums.json").takeIf { it.exists() }?.readText())
    fun saveAlbums(id: String, l: List<UAlbum>) { val f = File(dir(id), "albums.json"); val tmp = File(dir(id), "albums.json.tmp"); tmp.writeText(UAlbum.listTo(l)); tmp.renameTo(f) }

    fun favorites(id: String): Set<String> = prefs.getStringSet("fav_$id", emptySet())!!.toSet()
    fun setFavorites(id: String, s: Set<String>) = prefs.edit().putStringSet("fav_$id", s).apply()

    /** 1.4.4: privater Bereich – nur in Snap Chronik ausgeblendete Dateien (die Originale bleiben in der Galerie). */
    fun hidden(id: String): Set<String> = prefs.getStringSet("hidden_$id", emptySet())!!.toSet()
    fun setHidden(id: String, s: Set<String>) = prefs.edit().putStringSet("hidden_$id", s).apply()
    /** 1.6.0: Papierkorb je Bibliothek: Kennung -> Zeitpunkt des Löschens (ms). removed = endgültig entfernt (PC Bibliotheken). */
    fun trash(id: String): Map<String, Long> = runCatching { val o = org.json.JSONObject(prefs.getString("trash_$id", "{}")!!); o.keys().asSequence().associateWith { o.getLong(it) } }.getOrDefault(emptyMap())
    fun setTrash(id: String, m: Map<String, Long>) = prefs.edit().putString("trash_$id", org.json.JSONObject(m as Map<*, *>).toString()).apply()
    fun removed(id: String): Set<String> = prefs.getStringSet("removed_$id", emptySet())!!.toSet()
    fun setRemoved(id: String, s: Set<String>) = prefs.edit().putStringSet("removed_$id", s).apply()
    fun excludedFolders(id: String): Set<String> = prefs.getStringSet("excludedFolders_$id", emptySet())!!.toSet()
    fun setExcludedFolders(id: String, paths: Set<String>) =
        prefs.edit().putStringSet("excludedFolders_$id", paths.toSet()).apply()

    fun str(k: String, d: String? = null) = prefs.getString(k, d)
    fun setStr(k: String, v: String?) = prefs.edit().putString(k, v).apply()
    fun bool(k: String, d: Boolean = false) = prefs.getBoolean(k, d)
    fun setBool(k: String, v: Boolean) = prefs.edit().putBoolean(k, v).apply()
    fun int(k: String, d: Int) = prefs.getInt(k, d)
    fun setInt(k: String, v: Int) = prefs.edit().putInt(k, v).apply()
    fun long(k: String, d: Long = 0L) = prefs.getLong(k, d)
    fun setLong(k: String, v: Long) = prefs.edit().putLong(k, v).apply()
    var owned: Set<String>
        get() = prefs.getStringSet("owned", emptySet())!!.toSet()
        set(v) = prefs.edit().putStringSet("owned", v).apply()

    fun thumbDir(id: String) = File(ctx.filesDir, "thumbs/$id").apply { mkdirs() }
}
