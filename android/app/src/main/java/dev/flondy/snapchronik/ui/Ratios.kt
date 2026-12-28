package dev.flondy.snapchronik.ui

import androidx.compose.runtime.mutableStateMapOf
import dev.flondy.snapchronik.data.MItem
import java.io.File
import kotlin.math.abs

/**
 * 1.2.2: Seitenverhältnis jedes Bildes (Breite/Höhe), gelernt aus den Vorschaubildern und auf dem Gerät gespeichert.
 * Damit zeigt der Feed jedes Foto ganz – hoch, quer oder Panorama – in Zeilen wie bei Google Fotos.
 */
object Ratios {
    val map = mutableStateMapOf<String, Float>()
    private var file: File? = null
    @Volatile private var dirty = 0

    fun init(dir: File) {
        if (file != null) return
        file = File(dir, "ratios.txt")
        runCatching { file!!.takeIf { it.exists() }?.forEachLine { l -> val t = l.indexOf('\t'); if (t > 0) l.substring(t + 1).toFloatOrNull()?.let { map[l.substring(0, t)] = it } } }
    }

    /** Bekanntes Verhältnis oder eine Schätzung (Videos meist 9:16, Fotos meist 3:4). */
    fun of(m: MItem): Float = map[m.id] ?: if (m.demo >= 0) dev.flondy.snapchronik.data.Demo.ratio(m) else if (m.video) 0.5625f else 0.75f

    fun put(id: String, w: Int, h: Int) {
        if (w <= 0 || h <= 0) return
        val r = (w.toFloat() / h).coerceIn(0.2f, 5f)
        // 1.3.0: Zustand nur auf dem Hauptthread ändern (Hintergrund-Schreiben konnte mit einer laufenden Komposition kollidieren)
        val apply = { val old = map[id]; if (old == null || abs(old - r) >= 0.01f) { map[id] = r; if (++dirty >= 50) save() } }
        val main = runCatching { android.os.Looper.getMainLooper() }.getOrNull()
        if (main == null || android.os.Looper.myLooper() == main) apply() else android.os.Handler(main).post { runCatching { apply() } }
    }

    @Synchronized fun save() {
        val f = file ?: return; dirty = 0
        runCatching { val tmp = File(f.path + ".tmp"); tmp.bufferedWriter().use { w -> map.toMap().forEach { (k, v) -> w.write(k); w.write("\t"); w.write("%.3f".format(java.util.Locale.ROOT, v)); w.write("\n") } }; tmp.renameTo(f) }
    }

    data class TileRow(val items: List<MItem>, val height: Float, val full: Boolean)

    /** Zeilen für das Fotoformat-Raster: jede Zeile füllt die Breite, Höhe nahe [target]; die letzte Zeile bleibt in Zielhöhe. */
    fun rows(items: List<MItem>, width: Float, target: Float, gap: Float, fill: Boolean): List<TileRow> {
        if (items.isEmpty() || width <= 0f) return emptyList()
        val out = ArrayList<TileRow>(); var cur = ArrayList<MItem>(); var sum = 0f
        for (m in items) {
            cur.add(m); sum += if (fill) 1f else of(m)
            val h = (width - gap * (cur.size - 1)) / sum
            if (h <= target) { out.add(TileRow(cur, h, true)); cur = ArrayList(); sum = 0f }
        }
        if (cur.isNotEmpty()) out.add(TileRow(cur, minOf(target, (width - gap * (cur.size - 1)) / sum), false))
        return out
    }
}
