package dev.flondy.snapchronik.ui.screens

import dev.flondy.snapchronik.ui.barsPadding
import androidx.compose.foundation.layout.WindowInsetsSides

import android.content.Context
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.i18n.en
import dev.flondy.snapchronik.core.Core
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.Chip
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sinh
import kotlin.math.tan

object MapMath {
    fun tile(lat: Double, lon: Double, z: Int): Pair<Double, Double> { val n = 2.0.pow(z); return (lon + 180) / 360 * n to (1 - ln(tan(lat * PI / 180) + 1 / cos(lat * PI / 180)) / PI) / 2 * n }
    fun inv(x: Double, y: Double, z: Int): Pair<Double, Double> { val n = 2.0.pow(z); return atan(sinh(PI * (1 - 2 * y / n))) * 180 / PI to x / n * 360 - 180 }
    fun labelPaint(c: Color, size: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = c.toArgb(); textSize = size; textAlign = Paint.Align.CENTER; isFakeBoldText = true }
}

data class City(val name: String, val lat: Double, val lon: Double, val pop: Int)

/** Ortsnamen offline (GeoNames, CC BY 4.0) – gleiche Datei wie Windows. */
object Cities {
    @Volatile private var cache: List<City>? = null
    fun load(ctx: Context): List<City> = cache ?: synchronized(this) {
        cache ?: runCatching {
            val a = JSONArray(ctx.assets.open("cities.json").reader().readText())
            (0 until a.length()).map { val c = a.getJSONArray(it); City(c.getString(0), c.getDouble(1), c.getDouble(2), c.getInt(3)) }
        }.getOrDefault(emptyList()).also { cache = it }
    }
    fun nearest(ctx: Context, lat: Double, lon: Double): String {
        var best = ""; var bd = 1e9
        for (c in load(ctx)) { val d = (c.lat - lat).pow(2) + ((c.lon - lon) * cos(lat * PI / 180)).pow(2); if (d < bd) { bd = d; best = c.name } }
        return if (bd < 0.04) "· $best" else ""
    }
}

@Composable
fun MapScreen(vm: MainViewModel) {
    val p = LocalPal.current; val ctx = LocalContext.current; val act = dev.flondy.snapchronik.ui.LocalActions.current
    val geo = remember(vm.index, vm.excludedFolders) { vm.visibleItems.filter { it.hasLoc } }
    var cities by remember { mutableStateOf<List<City>>(emptyList()) }
    LaunchedEffect(Unit) { cities = withContext(Dispatchers.IO) { Cities.load(ctx) } }
    var z by remember { mutableIntStateOf(10) }; var cx by remember { mutableDoubleStateOf(0.0) }; var cy by remember { mutableDoubleStateOf(0.0) }
    var ready by remember(vm.libId) { mutableStateOf(false) }
    var sel by remember(vm.libId) { mutableStateOf<List<dev.flondy.snapchronik.data.MItem>?>(null) }
    var canvasW by remember { mutableStateOf(0f) }; var canvasH by remember { mutableStateOf(0f) }
    fun reset() {
        if (geo.isEmpty()) return
        val cell = geo.groupingBy { Math.round(it.lat!! * 5) to Math.round(it.lon!! * 5) }.eachCount().maxByOrNull { it.value }!!.key
        z = 10; val t = MapMath.tile(cell.first / 5.0, cell.second / 5.0, z); cx = t.first; cy = t.second; ready = true
    }
    if (!ready) reset()
    fun zoom(d: Int) { val nz = (z + d).coerceIn(3, 17); if (nz == z) return; val f = 2.0.pow(nz - z); cx *= f; cy *= f; z = nz }
    fun centerOn(la: Double, lo: Double, nz: Int) { z = nz; val t = MapMath.tile(la, lo, z); cx = t.first; cy = t.second }
    // 1.2.0: Mein Standort
    LaunchedEffect(vm.myLoc) { vm.myLoc?.let { (la, lo) -> centerOn(la, lo, maxOf(z, 12)) } }
    // 1.2.0: Pins (Gruppen) für die aktuelle Ansicht
    val density = androidx.compose.ui.platform.LocalDensity.current.density
    fun pins(): List<Core.Pin> {
        if (canvasW <= 0f) return emptyList()
        val ox = canvasW / 2 - cx * 256; val oy = canvasH / 2 - cy * 256
        val pts = geo.mapIndexedNotNull { i, g -> val (x, y) = MapMath.tile(g.lat!!, g.lon!!, z); val px = (ox + x * 256).toFloat(); val py = (oy + y * 256).toFloat(); if (px > -40 && py > -40 && px < canvasW + 40 && py < canvasH + 40) Triple(px, py, i) else null }
        return Core.clusterPins(pts, 58f * density)
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().background(p.panel).padding(10.dp(1)), horizontalArrangement = Arrangement.spacedBy(6.dp(1)), verticalAlignment = Alignment.CenterVertically) {
            Text(if (geo.isEmpty()) (dev.flondy.snapchronik.i18n.loc("Keine Fotos mit Ort.", "No photos with location.")) else "${geo.size} ${tr("mit Ort")} · Zoom $z", color = p.muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Chip("◎ " + tr("Mein Standort"), false) { act.myLocation() }
            Chip("＋", false) { zoom(1) }; Chip("－", false) { zoom(-1) }; Chip(dev.flondy.snapchronik.i18n.loc("Zurück", "Reset"), false) { reset() }
        }
        Box(Modifier.fillMaxSize()) {
            Canvas(Modifier.fillMaxSize().background(p.panel2)
                .pointerInput(z) { detectTransformGestures { _, pan, zoomF, _ -> cx -= pan.x / 256.0; cy -= pan.y / 256.0; if (zoomF > 1.25f) zoom(1) else if (zoomF < 0.8f) zoom(-1) } }
                .pointerInput(z, cx, cy, geo) { detectTapGestures(onTap = { o ->
                    val hit = pins().firstOrNull { abs(it.x - o.x) < 26 * density && o.y > it.y - 46 * density && o.y < it.y + 8 * density }
                    sel = hit?.idx?.map { geo[it] }?.sortedByDescending { it.d }
                }, onDoubleTap = { o ->
                    val (la, lo) = MapMath.inv(cx + (o.x - size.width / 2) / 256.0, cy + (o.y - size.height / 2) / 256.0, z)
                    val rad = 0.02 * 2.0.pow(12 - z); val near = geo.filter { abs(it.lat!! - la) < rad && abs(it.lon!! - lo) < rad * 1.5 }
                    if (near.isNotEmpty()) vm.viewer = near to 0 else vm.toast = dev.flondy.snapchronik.i18n.loc("Hier gibt es keine Snaps", "No snaps here")
                }) }) {
                canvasW = size.width; canvasH = size.height
                val ox = size.width / 2 - cx * 256; val oy = size.height / 2 - cy * 256
                val grid = p.line.copy(alpha = .5f); var gx = ((ox % 64) + 64) % 64; while (gx < size.width) { drawLine(grid, Offset(gx.toFloat(), 0f), Offset(gx.toFloat(), size.height)); gx += 64 }
                var gy = ((oy % 64) + 64) % 64; while (gy < size.height) { drawLine(grid, Offset(0f, gy.toFloat()), Offset(size.width, gy.toFloat())); gy += 64 }
                val minPop = when { z >= 12 -> 3000; z >= 10 -> 15000; z >= 8 -> 60000; z >= 6 -> 300000; else -> 1500000 }
                val used = mutableListOf<Triple<Float, Float, Float>>(); val paint = MapMath.labelPaint(p.fg, 30f); val stroke = MapMath.labelPaint(p.bg, 30f).apply { style = Paint.Style.STROKE; strokeWidth = 6f }
                for (c in cities) {
                    if (c.pop < minPop) break
                    val (x, y) = MapMath.tile(c.lat, c.lon, z); val px = (ox + x * 256).toFloat(); val py = (oy + y * 256).toFloat()
                    if (px < 0 || px > size.width || py < 0 || py > size.height) continue
                    val w = paint.measureText(c.name) + 12
                    if (used.any { abs(it.first - px) < (it.third + w) / 2 && abs(it.second - py) < 40 }) continue
                    used += Triple(px, py, w); if (used.size > 60) break
                    drawCircle(p.fg, 4f, Offset(px, py)); drawContext.canvas.nativeCanvas.drawText(c.name, px, py - 12, stroke); drawContext.canvas.nativeCanvas.drawText(c.name, px, py - 12, paint)
                }
                // Pins: Tropfen mit Anzahl, darunter das Datum des neuesten Fotos
                val numP = MapMath.labelPaint(p.onAcc, 12.5f * density); val dateP = MapMath.labelPaint(p.fg, 10.5f * density); val dateS = MapMath.labelPaint(p.bg, 10.5f * density).apply { style = Paint.Style.STROKE; strokeWidth = 3f * density }
                val selIds = sel?.map { it.id }?.toSet()
                val labeled = mutableListOf<Pair<Float, Float>>()
                for (pin in pins()) {
                    val r = (13 + minOf(6.0, ln(pin.idx.size.toDouble() + 1) * 1.6)).toFloat() * density; val hx = pin.x; val hy = pin.y - r - 6 * density
                    val on = selIds != null && pin.idx.any { geo[it].id in selIds }
                    val path = androidx.compose.ui.graphics.Path().apply { moveTo(pin.x, pin.y); lineTo(hx - r * .62f, hy + r * .6f); lineTo(hx + r * .62f, hy + r * .6f); close() }
                    drawPath(path, if (on) p.fg else p.acc); drawCircle(if (on) p.fg else p.acc, r, Offset(hx, hy)); drawCircle(p.bg.copy(alpha = .25f), r, Offset(hx, hy), style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f * density))
                    drawContext.canvas.nativeCanvas.drawText(if (pin.idx.size > 999) "${pin.idx.size / 1000}k" else "${pin.idx.size}", hx, hy + 4.5f * density, if (on) MapMath.labelPaint(p.bg, 12.5f * density) else numP)
                    val freeLbl = labeled.none { abs(it.first - pin.x) < 70 * density && abs(it.second - pin.y) < 18 * density }
                    if (freeLbl && (z >= 9 || pin.idx.size > 3)) { labeled += pin.x to pin.y; val d = pin.idx.maxOf { geo[it].d }.take(10); val t = "${d.substring(8, 10)}.${d.substring(5, 7)}.${d.take(4)}"; drawContext.canvas.nativeCanvas.drawText(t, pin.x, pin.y + 13 * density, dateS); drawContext.canvas.nativeCanvas.drawText(t, pin.x, pin.y + 13 * density, dateP) }
                }
                vm.myLoc?.let { (la, lo) -> val (x, y) = MapMath.tile(la, lo, z); val o = Offset((ox + x * 256).toFloat(), (oy + y * 256).toFloat()); drawCircle(Color(0x334285F4), 22 * density, o); drawCircle(Color.White, 9 * density, o); drawCircle(Color(0xFF4285F4), 7 * density, o) }
            }
            Text("Orte: GeoNames (CC BY 4.0) · ${dev.flondy.snapchronik.i18n.loc("Pin antippen", "tap a pin")}", color = p.muted, fontSize = 10.sp, modifier = Modifier.align(Alignment.BottomEnd).padding(6.dp(1)))
            sel?.let { items -> PinSheet(vm, items, Modifier.align(Alignment.BottomCenter).barsPadding(WindowInsetsSides.Horizontal), onClose = { sel = null }, onZoom = { centerOn(items.sumOf { it.lat!! } / items.size, items.sumOf { it.lon!! } / items.size, minOf(17, z + 2)) }) }
        }
    }
    if (vm.homeAsk) HomeDialog(vm, cities) { vm.homeAsk = false }
}

/** 1.2.0: Übersicht zu einem Pin – Ort, Zeitraum, Anzahl und Vorschaubilder. */
@Composable
private fun PinSheet(vm: MainViewModel, items: List<dev.flondy.snapchronik.data.MItem>, modifier: Modifier, onClose: () -> Unit, onZoom: () -> Unit) {
    val p = LocalPal.current; val ctx = LocalContext.current
    val place = remember(items) { Cities.nearest(ctx, items.sumOf { it.lat!! } / items.size, items.sumOf { it.lon!! } / items.size).removePrefix("· ") }
    val days = items.map { it.day }.distinct(); val v = items.count { it.video }; val st = items.count { it.overlay != null }
    val range = if (days.size == 1) fmtDay(days[0]) else Core.fmtRange(days.minOrNull()!!, days.maxOrNull()!!)
    Column(modifier.fillMaxWidth().padding(10.dp(1)).androidxClip(16).background(p.panel).padding(14.dp(1))) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("📍 " + place.ifEmpty { "%.3f, %.3f".format(items[0].lat, items[0].lon) }, color = p.fg, fontSize = 16.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                Text(range + " · " + (if (days.size == 1) tr("1 Tag") else tr("{0} Tage", days.size)), color = p.muted, fontSize = 12.sp)
                Text(listOfNotNull("${items.size - v} ${tr("Fotos")}", "$v Videos", if (st > 0) "$st Sticker" else null).joinToString(" · "), color = p.muted, fontSize = 12.sp)
            }
            Text("✕", color = p.fg, fontSize = 18.sp, modifier = Modifier.clickableNoRipple(onClose).padding(8.dp(1)))
        }
        androidx.compose.foundation.lazy.LazyRow(Modifier.padding(vertical = 10.dp(1)), horizontalArrangement = Arrangement.spacedBy(6.dp(1))) {
            items(items.size.coerceAtMost(40)) { i -> dev.flondy.snapchronik.ui.ThumbImage(items[i], Modifier.size(64.dp(1)).androidxClip(8).clickableNoRipple { vm.viewer = items to i }, 200) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp(1))) { Btn(tr("Alle ansehen"), primary = true) { vm.viewer = items to 0 }; Btn("＋ Zoom") { onZoom() } }
    }
}

@Composable
private fun HomeDialog(vm: MainViewModel, cities: List<City>, onDone: () -> Unit) {
    val p = LocalPal.current; var q by remember { mutableStateOf("") }
    val hits = remember(q, cities) { if (q.length < 2) emptyList() else cities.filter { it.name.startsWith(q, true) }.take(8) }
    androidx.compose.material3.AlertDialog(onDismissRequest = onDone, containerColor = p.panel, confirmButton = { androidx.compose.material3.TextButton(onDone) { Text(tr("Schließen"), color = p.acc) } },
        title = { Text(tr("Heimatort festlegen"), color = p.fg) },
        text = { Column {
            androidx.compose.material3.OutlinedTextField(q, { q = it }, placeholder = { Text(tr("Ort suchen …")) }, singleLine = true)
            hits.forEach { c -> Text(c.name, color = p.fg, modifier = Modifier.fillMaxWidth().clickableNoRipple { vm.chooseHome(c.lat, c.lon); vm.myLoc = c.lat to c.lon; onDone() }.padding(vertical = 10.dp(1))) }
        } })
}

private fun Modifier.androidxClip(r: Int) = this.clip(androidx.compose.foundation.shape.RoundedCornerShape(androidx.compose.ui.unit.Dp(r.toFloat())))
private fun Modifier.clickableNoRipple(onClick: () -> Unit) = this.clickable(onClick = onClick)
private fun Int.dp(@Suppress("UNUSED_PARAMETER") x: Int) = androidx.compose.ui.unit.Dp(this.toFloat())
