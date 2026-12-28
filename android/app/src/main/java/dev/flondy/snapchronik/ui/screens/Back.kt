package dev.flondy.snapchronik.ui.screens

import dev.flondy.snapchronik.ui.barsPadding
import androidx.compose.foundation.layout.WindowInsetsSides

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.data.MItem
import dev.flondy.snapchronik.i18n.en
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.Badge
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.Motion
import dev.flondy.snapchronik.ui.ThumbImage
import java.time.LocalDate

@Composable
fun BackScreen(vm: MainViewModel) {
    val p = LocalPal.current; val items = vm.visibleItems
    if (items.isEmpty()) { Empty(vm); return }
    val now = LocalDate.now(); val md = "-%02d-%02d".format(now.monthValue, now.dayOfMonth)
    val today = remember(items) { items.filter { it.day.endsWith(md) && !it.day.startsWith(now.year.toString()) }.groupBy { it.day }.toSortedMap(reverseOrder()) }
    val years = remember(items) { items.map { it.day.take(4) }.distinct().sortedDescending() }
    val top = remember(items) { items.groupBy { it.day }.entries.sortedByDescending { it.value.size }.take(8) }
    val months = remember(items) { items.groupBy { it.day.take(7) }.entries.shuffled().take(8) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(tr("Rückblick"), color = p.fg, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text(tr("{0} Erinnerungen", items.size), color = p.muted)
        Row(verticalAlignment = Alignment.CenterVertically) { SectionTitle(tr("Jahresrückblick")); if (!vm.ent.premium) { Spacer(Modifier.width(8.dp)); Badge("PRO", ghost = true) } }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(years) { y ->
                Box(Modifier.size(140.dp, 210.dp).clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(p.acc, p.acc2))).clickable { if (vm.requirePremium("wrapped")) vm.wrappedYear = y }, contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(y, color = p.onAcc, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold); Text("Wrapped", color = p.onAcc.copy(alpha = .8f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                    if (!vm.ent.premium) Text("PRO", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x99000000)).padding(horizontal = 7.dp, vertical = 2.dp))
                }
            }
        }
        SectionTitle("${tr("An diesem Tag")} – ${dev.flondy.snapchronik.i18n.DateFormats.dayMonth(now.monthValue, now.dayOfMonth)}")
        if (today.isEmpty()) Text(tr("Heute gibt es keine Erinnerungen aus früheren Jahren."), color = p.muted)
        else LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) { items(today.entries.toList()) { (d, ms) -> val n = now.year - d.take(4).toInt(); Story(vm, tr(if (n == 1) "Vor {0} Jahr" else "Vor {0} Jahren", n), "${d.take(4)} · ${ms.size}", ms) } }
        SectionTitle(tr("Deine aktivsten Tage"))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) { items(top) { (d, ms) -> Story(vm, fmtDay(d).substringAfter(", "), "${ms.size} ${tr("Erinnerungen")}", ms) } }
        SectionTitle(tr("Zufällige Monate"))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) { items(months) { (k, ms) -> Story(vm, "${monthName(k.substring(5, 7).toInt())} ${k.take(4)}", "${ms.size} ${tr("Erinnerungen")}", ms.filterIndexed { i, _ -> i % maxOf(1, ms.size / 40) == 0 }) } }
        Spacer(Modifier.height(30.dp))
    }
}

@Composable
private fun Story(vm: MainViewModel, title: String, sub: String, ms: List<MItem>) {
    val p = LocalPal.current
    val inf = rememberInfiniteTransition(label = "kb")
    val s by inf.animateFloat(1f, if (Motion.reduced) 1f else 1.14f, infiniteRepeatable(tween(12000, easing = LinearEasing), RepeatMode.Reverse), label = "s")
    Box(Modifier.size(140.dp, 210.dp).clip(RoundedCornerShape(16.dp)).background(p.panel2).clickable { vm.slideshow = true; vm.viewer = ms to 0 }) {
        ThumbImage(ms[ms.size / 2], Modifier.fillMaxSize().graphicsLayer { scaleX = s; scaleY = s })
        Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xD0000000)))).padding(start = 10.dp, end = 10.dp, top = 36.dp, bottom = 10.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp); Text(sub, color = Color(0xD9FFFFFF), fontSize = 12.sp)
        }
    }
}

/** Jahresrückblick als animierte Story (Premium). */
@Composable
fun WrappedStory(vm: MainViewModel, year: String) {
    val p = LocalPal.current
    val items = remember(year, vm.excludedFolders) { vm.visibleItems.filter { it.day.startsWith(year) } }
    if (items.isEmpty()) { vm.wrappedYear = null; return }
    val byM = remember(items) { IntArray(12).also { a -> items.forEach { a[it.day.substring(5, 7).toInt() - 1]++ } } }
    val topM = byM.indices.maxBy { byM[it] }
    val topD = remember(items) { items.groupBy { it.day }.maxBy { it.value.size } }
    val vids = items.count { it.video }
    fun pick(l: List<MItem>, n: Int) = l.filterIndexed { i, _ -> i % maxOf(1, l.size / n) == 0 }.take(n)
    val slides = 5
    var k by remember { mutableIntStateOf(0) }
    val prog = remember { Animatable(0f) }
    LaunchedEffect(k) { prog.snapTo(0f); prog.animateTo(1f, tween(5000, easing = LinearEasing)); if (k < slides - 1) k++ }
    BackHandler { vm.wrappedYear = null; vm.successMoment() }
    Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(Unit) { detectTapGestures { o -> k = if (o.x < size.width / 3) maxOf(0, k - 1) else minOf(slides - 1, k + 1) } }) {
        val bg = when (k) { 2 -> topD.value.first(); 3 -> items.firstOrNull { it.day.substring(5, 7).toInt() - 1 == topM } ?: items.first(); else -> items[(k * 7) % items.size] }
        ThumbImage(bg, Modifier.fillMaxSize().blur(6.dp).graphicsLayer { alpha = .45f; scaleX = 1.1f; scaleY = 1.1f }, size = 360)
        Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            val count = remember(k) { Animatable(0f) }
            LaunchedEffect(k) { count.animateTo(1f, tween(1200)) }
            when (k) {
                0 -> { Text(dev.flondy.snapchronik.i18n.loc("Dein", "Your"), color = Color.White, fontSize = 18.sp); Big(year); Text("Snap Chronik", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold) }
                1 -> { Big("${(items.size * count.value).toInt()}"); Text(dev.flondy.snapchronik.i18n.loc("Erinnerungen gespeichert", "memories saved"), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold); Text("${items.size - vids} ${tr("Fotos")} · $vids Videos", color = Color.White) }
                2 -> { Text(dev.flondy.snapchronik.i18n.loc("Dein aktivster Tag", "Your busiest day"), color = Color.White); Text(fmtDay(topD.key), color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center); Big("${(topD.value.size * count.value).toInt()}"); Collage(pick(topD.value, 6)) }
                3 -> { Text(dev.flondy.snapchronik.i18n.loc("Top-Monat", "Top month"), color = Color.White); Big(monthName(topM + 1)); Text("${byM[topM]} ${tr("Erinnerungen")}", color = Color.White)
                    Row(Modifier.fillMaxWidth(0.8f).height(110.dp).padding(top = 18.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) { byM.forEach { v -> Box(Modifier.weight(1f).fillMaxHeight((v.toFloat() / byM.max()).coerceAtLeast(.03f) * count.value).clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)).background(p.acc)) } } }
                else -> { Text(dev.flondy.snapchronik.i18n.loc("Was für ein Jahr!", "What a year!"), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold); Collage(pick(items, 9)) }
            }
        }
        Row(Modifier.fillMaxWidth().barsPadding(WindowInsetsSides.Top + WindowInsetsSides.Horizontal).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(slides) { i -> Box(Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(2.dp)).background(Color(0x4DFFFFFF))) { Box(Modifier.fillMaxHeight().fillMaxWidth(if (i < k) 1f else if (i == k) prog.value else 0f).background(Color.White)) } }
        }
        Text("✕", color = Color.White, fontSize = 22.sp, modifier = Modifier.align(Alignment.TopEnd).barsPadding(WindowInsetsSides.Top + WindowInsetsSides.Horizontal).padding(top = 24.dp, end = 18.dp).clickable { vm.wrappedYear = null; vm.successMoment() })
    }
}

@Composable private fun Big(s: String) = Text(s, color = LocalPal.current.acc, fontSize = 72.sp, fontWeight = FontWeight.Black)

@Composable
private fun Collage(ms: List<MItem>) {
    Column(Modifier.padding(top = 18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ms.chunked(3).forEach { row -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { ThumbImage(it, Modifier.size(96.dp).clip(RoundedCornerShape(12.dp))) } } }
    }
}
