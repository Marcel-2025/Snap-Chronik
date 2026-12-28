package dev.flondy.snapchronik.ui.screens

import dev.flondy.snapchronik.ui.barsPadding
import androidx.compose.foundation.layout.WindowInsetsSides

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.core.Core
import dev.flondy.snapchronik.data.MItem
import dev.flondy.snapchronik.i18n.en
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.Badge
import dev.flondy.snapchronik.ui.Chip
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.Motion
import dev.flondy.snapchronik.ui.ThumbImage
import dev.flondy.snapchronik.ui.UriImage
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter

/**
 * Kalender (1.1.0, gratis): Monatsraster mit Vorschaubild und Wärmefarbe pro Tag, Monatsleiste des Jahres,
 * Tagesdetails und „Damals & heute“ (Premium). Tablet/Querformat: Kalender links, Details rechts.
 */
@Composable
fun CalScreen(vm: MainViewModel) {
    val p = LocalPal.current
    val items = vm.visibleItems
    if (items.isEmpty()) { Empty(vm); return }
    val counts = vm.dayCounts
    val byDay = remember(vm.index) { items.groupBy { it.day } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val twoPane = maxWidth >= 840.dp || (maxWidth >= 600.dp && maxWidth > maxHeight)
        val calendar: @Composable (Modifier) -> Unit = { mod -> CalendarPart(vm, counts, byDay, mod) }
        val details: @Composable (Modifier) -> Unit = { mod -> DayPart(vm, byDay, mod) }
        if (twoPane) Row(Modifier.fillMaxSize()) {
            Column(Modifier.weight(1.05f).fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) { calendar(Modifier) }
            Box(Modifier.width(1.dp).fillMaxSize().background(p.line))
            Column(Modifier.weight(1f).fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) { details(Modifier) }
        } else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp)) { calendar(Modifier); details(Modifier) }
    }
}

@Composable
private fun CalendarPart(vm: MainViewModel, counts: Map<String, Int>, byDay: Map<String, List<MItem>>, modifier: Modifier) {
    val p = LocalPal.current
    val ym = vm.calMonth
    var dir by remember { mutableIntStateOf(1) }
    fun go(d: Int) { dir = d; vm.calMonth = vm.calMonth.plusMonths(d.toLong()) }
    Column(modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("‹", color = p.fg, fontSize = 26.sp, modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { go(-1) }.padding(horizontal = 12.dp))
            Text("${monthName(ym.monthValue)} ${ym.year}", color = p.fg, fontSize = 21.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            Text("›", color = p.fg, fontSize = 26.sp, modifier = Modifier.clip(RoundedCornerShape(10.dp)).clickable { go(1) }.padding(horizontal = 12.dp))
        }
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip(tr("Heute"), false) { dir = if (YearMonth.now() > ym) 1 else -1; vm.calMonth = YearMonth.now(); vm.calDay = LocalDate.now().toString() }
            val years = remember(counts) { counts.keys.filter { it.length >= 4 }.map { it.take(4) }.distinct().sorted() }
            years.forEach { y -> Chip(y, y.toInt() == ym.year) { dir = if (y.toInt() > ym.year) 1 else -1; vm.calMonth = YearMonth.of(y.toInt(), ym.monthValue) } }
        }
        // Monatsleiste des Jahres (Wärme pro Monat)
        val monthCounts = (1..12).map { m -> counts.entries.filter { it.key.startsWith("${ym.year}-${Core.pad(m)}") }.sumOf { it.value } }
        val maxM = monthCounts.maxOrNull() ?: 0
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            monthCounts.forEachIndexed { i, n ->
                val lvl = Core.heatLevel(n, maxM)
                Column(Modifier.weight(1f).clip(RoundedCornerShape(6.dp)).background(heat(lvl)).border(1.5.dp, if (i + 1 == ym.monthValue) p.acc else Color.Transparent, RoundedCornerShape(6.dp))
                    .clickable { dir = if (i + 1 > ym.monthValue) 1 else -1; vm.calMonth = YearMonth.of(ym.year, i + 1) }.padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(shortMonthName(i + 1), color = if (lvl >= 3) p.onAcc else p.fg, fontSize = 10.sp, maxLines = 1)
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            dev.flondy.snapchronik.i18n.DateFormats.weekdaysShort().forEach {
                Text(it, color = p.muted, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
            }
        }
        AnimatedContent(ym, transitionSpec = {
            val d = if (Motion.reduced) 0 else 280
            (slideInHorizontally(tween(d)) { w -> dir * w / 3 } + fadeIn(tween(d))) togetherWith (slideOutHorizontally(tween(d)) { w -> -dir * w / 3 } + fadeOut(tween(d / 2)))
        }, label = "month") { month ->
            val weeks = Core.calendarMonth(month.year, month.monthValue, counts)
            val max = weeks.flatten().maxOfOrNull { it?.n ?: 0 } ?: 0
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                weeks.forEach { w ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        w.forEach { c ->
                            if (c == null) Spacer(Modifier.weight(1f).aspectRatio(1f))
                            else DayCell(vm, c, byDay[c.day]?.firstOrNull { !it.video } ?: byDay[c.day]?.firstOrNull(), Core.heatLevel(c.n, max), Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        val active = counts.keys.count { it.startsWith(ym.toString()) }
        Text("$active " + tr("Tage mit Fotos in diesem Monat"), color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun heat(level: Int): Color {
    val p = LocalPal.current
    return when (level) { 0 -> p.panel2; 1 -> p.acc.copy(alpha = .22f); 2 -> p.acc.copy(alpha = .45f); 3 -> p.acc.copy(alpha = .7f); else -> p.acc }
}

@Composable
private fun DayCell(vm: MainViewModel, c: Core.Cell, thumb: MItem?, level: Int, modifier: Modifier) {
    val p = LocalPal.current
    val sel = vm.calDay == c.day; val today = c.day == LocalDate.now().toString()
    Box(modifier.aspectRatio(1f).clip(RoundedCornerShape(8.dp)).background(heat(level))
        .border(if (sel) 2.5.dp else if (today) 1.5.dp else 0.dp, if (sel) p.fg else p.acc, RoundedCornerShape(8.dp))
        .clickable { vm.calDay = c.day }) {
        if (thumb != null) {
            ThumbImage(thumb, Modifier.fillMaxSize(), size = 160)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent, Color(0x66000000)))))
            Box(Modifier.align(Alignment.BottomStart).padding(3.dp).size(7.dp).clip(RoundedCornerShape(4.dp)).background(heat(level.coerceAtLeast(1))))
        }
        Text("${c.d}", color = if (thumb != null) Color.White else if (level >= 3) p.onAcc else p.fg, fontSize = 12.sp, fontWeight = if (today) FontWeight.Bold else FontWeight.Medium, modifier = Modifier.padding(4.dp))
        if (c.n > 0) Text("${c.n}", color = Color.White, fontSize = 9.5.sp, modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp))
    }
}

@Composable
private fun DayPart(vm: MainViewModel, byDay: Map<String, List<MItem>>, modifier: Modifier) {
    val p = LocalPal.current
    val day = vm.calDay ?: byDay.keys.filter { it.startsWith(vm.calMonth.toString()) }.maxOrNull() ?: LocalDate.now().toString()
    val list = byDay[day] ?: emptyList()
    Column(modifier) {
        SectionTitle(if (day.length == 10) fmtDay(day) else day)
        if (list.isEmpty()) Text(tr("Keine Fotos an diesem Tag."), color = p.muted)
        else PhotoGrid(vm, list, if (list.size > 12) 100.dp else 140.dp)
        // Damals & heute (Premium)
        SectionTitle("🕰️ " + tr("Damals & heute"))
        Text(tr("Diese Woche in früheren Jahren"), color = p.muted, fontSize = 12.sp)
        if (!vm.ent.allowed("compare")) {
            Column(Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(p.panel).clickable { vm.premiumAsk = "compare" }.padding(16.dp)) {
                Badge("PRO", ghost = true)
                Text(dev.flondy.snapchronik.i18n.loc("Sieh dieselbe Woche aus allen Jahren nebeneinander.", "See the same week from every year side by side."), color = p.fg, modifier = Modifier.padding(top = 6.dp))
            }
        } else {
            val groups = remember(day, byDay) { Core.sameWeekYears(byDay.keys.filter { it.length == 10 && it.take(4) != day.take(4) }, if (day.length == 10) day else LocalDate.now().toString()) }
            if (groups.isEmpty()) Text(dev.flondy.snapchronik.i18n.loc("Aus dieser Woche gibt es nichts aus anderen Jahren.", "Nothing from this week in other years."), color = p.muted, modifier = Modifier.padding(top = 8.dp))
            groups.forEach { (y, days) ->
                val ms = days.flatMap { byDay[it] ?: emptyList() }
                Row(Modifier.padding(top = 10.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(y, color = p.fg, fontWeight = FontWeight.SemiBold); Spacer(Modifier.width(8.dp))
                    Text(tr("Vor {0} Jahren", day.take(4).toInt() - y.toInt()) + " · ${ms.size}", color = p.muted, fontSize = 12.sp)
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ms.take(20).forEach { m -> Tile(vm, m, ms, Modifier.size(86.dp)) }
                }
            }
        }
    }
}

/** Kacheln in Zeilen (funktioniert in scrollbaren Spalten, anders als ein Lazy-Grid). */
@Composable
fun TileGrid(vm: MainViewModel, list: List<MItem>, minCell: Dp) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cols = (maxWidth / minCell).toInt().coerceAtLeast(2)
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            list.chunked(cols).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    row.forEach { m -> Tile(vm, m, list, Modifier.weight(1f)) }
                    repeat(cols - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** Bilderrahmen-Modus (Premium): Vollbild, Überblenden mit Ken-Burns, Uhr und Datum, Bildschirm bleibt an. */
@Composable
fun FrameMode(vm: MainViewModel) {
    val items = remember(vm.index, vm.frameFavs) { vm.frameItems() }
    var k by remember { mutableIntStateOf(0) }
    var hint by remember { mutableStateOf(true) }
    var now by remember { mutableStateOf(LocalTime.now()) }
    val view = LocalView.current
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
    BackHandler { vm.frameMode = false }
    LaunchedEffect(items) { while (items.isNotEmpty()) { kotlinx.coroutines.delay(vm.slideMs.toLong().coerceAtLeast(4000) + 2000); k = (k + 1) % items.size } }
    LaunchedEffect(Unit) { kotlinx.coroutines.delay(3500); hint = false }
    LaunchedEffect(Unit) { while (true) { now = LocalTime.now(); kotlinx.coroutines.delay(15_000) } }
    Box(Modifier.fillMaxSize().background(Color.Black).clickable { vm.frameMode = false }) {
        if (items.isEmpty()) return@Box
        Crossfade(items[k % items.size], animationSpec = tween(if (Motion.reduced) 0 else 1400), label = "frame") { m ->
            val kb = remember(m.id) { Animatable(1f) }
            LaunchedEffect(m.id) { if (!Motion.reduced) kb.animateTo(1.1f, tween(9000)) }
            Box(Modifier.fillMaxSize()) {
                // unscharfer Hintergrund füllt Hoch- wie Querformat, das Foto selbst bleibt ganz sichtbar
                ThumbImage(m, Modifier.fillMaxSize().graphicsLayer { alpha = .35f; scaleX = 1.2f; scaleY = 1.2f }, size = 120, scale = ContentScale.Crop)
                val mod = Modifier.fillMaxSize().graphicsLayer { scaleX = kb.value; scaleY = kb.value }
                if (m.demo >= 0) ThumbImage(m, mod, size = 1080, scale = ContentScale.Fit) else UriImage(m.uri, mod, 1600, ContentScale.Fit)
            }
        }
        val m = items[k % items.size]
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xB3000000)))).barsPadding(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal).padding(horizontal = 28.dp, vertical = 22.dp)) {
            if (vm.frameClock) Text(now.format(DateTimeFormatter.ofPattern("HH:mm")), color = Color.White, fontSize = 54.sp, fontWeight = FontWeight.Light)
            val years = LocalDate.now().year - m.day.take(4).toIntOrNull().let { it ?: LocalDate.now().year }
            Text(fmtDay(m.day) + if (years > 0) "  ·  " + tr(if (years == 1) "Vor {0} Jahr" else "Vor {0} Jahren", years) else "", color = Color(0xE6FFFFFF), fontSize = 15.sp)
            m.album?.let { Text(it, color = Color(0xB3FFFFFF), fontSize = 13.sp) }
        }
        if (hint) Text(tr("Tippen zum Beenden"), color = Color.White, fontSize = 13.sp, modifier = Modifier.align(Alignment.TopCenter).padding(top = 40.dp).clip(RoundedCornerShape(16.dp)).background(Color(0x80000000)).padding(horizontal = 14.dp, vertical = 6.dp))
    }
}
