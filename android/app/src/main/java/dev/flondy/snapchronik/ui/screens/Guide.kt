package dev.flondy.snapchronik.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.core.Guide
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.LocalActions
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.Motion
import dev.flondy.snapchronik.ui.ThumbImage
import dev.flondy.snapchronik.ui.appInsets

/** 1.5.0: „Was kann Snap Chronik?“ – alle Funktionen mit Tipp, Sprung dorthin und Fortschritt „ausprobiert“. */
@Composable
fun GuideScreen(vm: MainViewModel) {
    val p = LocalPal.current; val act = LocalActions.current
    BackHandler { vm.guideOpen = false }
    val seen = vm.guideSeen; val n = Guide.tried(seen)
    Box(Modifier.fillMaxSize().background(p.bg).testTag("guide")) {
        Column(Modifier.align(Alignment.TopCenter).widthIn(max = 820.dp).fillMaxWidth().windowInsetsPadding(appInsets()).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("💡 " + tr("Was kann Snap Chronik?"), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 22.sp, modifier = Modifier.weight(1f))
                Text("✕", color = p.muted, fontSize = 22.sp, modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable { vm.guideOpen = false }.padding(10.dp).testTag("guide_close"))
            }
            Text(tr("Alle Funktionen mit Tipps und Tricks. Tippe auf „Ausprobieren“, um direkt hinzukommen."), color = p.muted, fontSize = 13.sp)
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.panel).padding(14.dp)) {
                Text(tr("{0} von {1} ausprobiert", n, Guide.ENTRIES.size), color = p.fg, fontWeight = FontWeight.SemiBold)
                val prog by animateFloatAsState(n.toFloat() / Guide.ENTRIES.size, tween(if (Motion.reduced) 0 else 600), label = "guide")
                LinearProgressIndicator(progress = { prog }, color = p.acc, trackColor = p.line, modifier = Modifier.fillMaxWidth().padding(top = 8.dp).height(8.dp).clip(RoundedCornerShape(4.dp)))
            }
            Guide.ENTRIES.forEach { e ->
                val done = "used_${e.target}" in seen || "used_${e.key}" in seen
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.panel).border(1.dp, if (done) p.acc else p.line, RoundedCornerShape(16.dp)).padding(14.dp).testTag("guide_${e.key}"), verticalAlignment = Alignment.Top) {
                    Text(e.icon, fontSize = 28.sp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(tr(e.title), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f, fill = false))
                            if (done) Text("  ✓ " + tr("ausprobiert"), color = p.acc, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Text(tr(e.text), color = p.fg, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
                        Text("💡 " + tr(e.tip), color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                        Text(tr("Ausprobieren") + " →", color = p.onAcc, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp).clip(RoundedCornerShape(14.dp)).background(p.acc).clickable { vm.goGuide(e.target, act) }.padding(horizontal = 12.dp, vertical = 6.dp).testTag("guide_go_${e.key}"))
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Btn("💡 " + tr("Tipps wieder zeigen")) { vm.resetTips() }
                Btn(tr("Einführung zeigen")) { vm.guideOpen = false; vm.onboarding = true }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
}

/** Interaktiver Tipp beim ersten Besuch eines Bereichs (unten eingeblendet, einmal je Bereich, abschaltbar). */
@Composable
fun TipBubble(vm: MainViewModel) {
    val e = vm.currentTip ?: return
    val p = LocalPal.current; val view = vm.view.name.lowercase()
    var shown by remember(view) { mutableStateOf(false) }
    LaunchedEffect(view) { kotlinx.coroutines.delay(700); shown = true }
    val a by animateFloatAsState(if (shown) 1f else 0f, tween(if (Motion.reduced) 0 else 320), label = "tip")
    if (a == 0f) return
    Box(Modifier.fillMaxSize().windowInsetsPadding(appInsets()).padding(start = 12.dp, end = 12.dp, bottom = 92.dp), contentAlignment = Alignment.BottomCenter) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().graphicsLayer { alpha = a; translationY = (1f - a) * 40f }.clip(RoundedCornerShape(18.dp)).background(p.panel).border(1.dp, p.acc, RoundedCornerShape(18.dp)).padding(14.dp).testTag("tip_bubble")) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(e.icon, fontSize = 24.sp); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr(e.title), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(tr(e.tip), color = p.muted, fontSize = 12.5.sp)
                }
            }
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("Verstanden"), color = p.onAcc, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(p.acc).clickable { vm.tipDone(view) }.padding(horizontal = 12.dp, vertical = 6.dp).testTag("tip_ok"))
                Text(tr("Alle Funktionen"), color = p.acc, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { vm.tipDone(view); vm.guideOpen = true }.padding(horizontal = 10.dp, vertical = 6.dp))
                Text(tr("Keine Tipps mehr"), color = p.muted, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(14.dp)).clickable { vm.tipDone(view); vm.chooseTipsOn(false) }.padding(horizontal = 10.dp, vertical = 6.dp).testTag("tip_off"))
            }
        }
    }
}

/** Karte „An diesem Tag“ oben im Feed (einmal am Tag ausblendbar). */
@Composable
fun OnThisDayCard(vm: MainViewModel) {
    if (vm.onThisDayHidden || vm.filter != dev.flondy.snapchronik.ui.Filter()) return
    val l = remember(vm.visibleItems) { vm.onThisDay }
    if (l.isEmpty()) return
    val p = LocalPal.current
    val years = l.map { it.d.take(4) }.distinct()
    val now = java.time.LocalDate.now().year
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp).clip(RoundedCornerShape(16.dp)).background(p.panel2).border(1.dp, p.acc, RoundedCornerShape(16.dp)).clickable { vm.markUsed("onthisday"); vm.slideshow = true; vm.viewer = l to 0 }.padding(12.dp).testTag("on_this_day")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🎂", fontSize = 22.sp); Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(tr("An diesem Tag"), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(years.joinToString(" · ") { y -> val d = now - y.toInt(); if (d == 1) tr("vor 1 Jahr") else tr("vor {0} Jahren", d) } + " · " + tr("{0} Elemente", l.size), color = p.muted, fontSize = 12.sp, maxLines = 1)
            }
            Text("✕", color = p.muted, modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { vm.hideOnThisDay() }.padding(8.dp).testTag("on_this_day_close"))
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
            items(l.take(12), key = { it.id }) { m -> Box(Modifier.size(72.dp).clip(RoundedCornerShape(10.dp)).background(Color.Black)) { ThumbImage(m, Modifier.fillMaxSize(), 200) } }
        }
        Text("▶ " + tr("Als Diashow ansehen"), color = p.acc, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 6.dp))
    }
}

/** 1.5.0: Speicherplatz – Gesamtgröße, Fotos/Videos, je Jahr und die größten Dateien. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StorageScreen(vm: MainViewModel) {
    val p = LocalPal.current
    BackHandler { vm.storageOpen = false }
    LaunchedEffect(Unit) { vm.markUsed("storage") }
    val st = remember(vm.visibleItems) { Guide.storage(vm.visibleItems) }
    var only by remember { mutableStateOf<String?>(null) }
    val largest = st.largest.filter { only == null || (only == "v") == it.video }
    Box(Modifier.fillMaxSize().background(p.bg).testTag("storage")) {
        Column(Modifier.align(Alignment.TopCenter).widthIn(max = 900.dp).fillMaxWidth().windowInsetsPadding(appInsets()).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("💾 " + tr("Speicherplatz"), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 22.sp, modifier = Modifier.weight(1f))
                Text("✕", color = p.muted, fontSize = 22.sp, modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable { vm.storageOpen = false }.padding(10.dp).testTag("storage_close"))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf(Triple("💾", tr("Gesamt"), Guide.fmtSize(st.total) + " · " + tr("{0} Elemente", st.nPhotos + st.nVideos)),
                    Triple("🖼️", tr("Fotos"), Guide.fmtSize(st.photos) + " · ${st.nPhotos}"), Triple("🎬", tr("Videos"), Guide.fmtSize(st.videos) + " · ${st.nVideos}")).forEach { (ic, t, v) ->
                    Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(p.panel).padding(12.dp)) {
                        Text(ic + " " + t, color = p.muted, fontSize = 12.sp); Text(v, color = p.fg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
            if (st.total > 0) {
                Text(tr("Pro Jahr"), color = p.fg, fontWeight = FontWeight.SemiBold)
                val max = st.byYear.maxOfOrNull { it.second }?.coerceAtLeast(1) ?: 1
                st.byYear.forEach { (y, b) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(y, color = p.fg, fontSize = 13.sp, modifier = Modifier.width(52.dp))
                        Box(Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(7.dp)).background(p.line)) { Box(Modifier.fillMaxWidth(b.toFloat() / max).height(14.dp).clip(RoundedCornerShape(7.dp)).background(p.acc)) }
                        Text(Guide.fmtSize(b), color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp).width(70.dp))
                    }
                }
            }
            Text(tr("Größte Dateien"), color = p.fg, fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(null to tr("Alle"), "p" to tr("Fotos"), "v" to tr("Videos")).forEach { (k, n) -> dev.flondy.snapchronik.ui.Chip(n, only == k) { only = k } }
            }
            if (largest.isEmpty()) Text(tr("Keine Größenangaben vorhanden. Lies die Bibliothek neu ein, dann erscheinen sie hier."), color = p.muted, fontSize = 12.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("storage_largest")) {
                largest.forEachIndexed { i, m ->
                    Box(Modifier.size(104.dp).clip(RoundedCornerShape(12.dp)).background(Color.Black).clickable { vm.viewer = largest to i }) {
                        ThumbImage(m, Modifier.fillMaxSize(), 240)
                        Text((if (m.video) "▶ " else "") + Guide.fmtSize(m.size), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.align(Alignment.BottomStart).padding(4.dp).clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha = .65f)).padding(horizontal = 5.dp, vertical = 1.dp))
                    }
                }
            }
            Text(tr("Tipp: Tippe eine Datei an und lösche sie über 🗑. Sie liegt dann im Papierkorb, bis du ihn leerst."), color = p.muted, fontSize = 12.sp)
            if (vm.trashCount > 0) Text("🗑 " + tr("Papierkorb") + ": " + tr("{0} Dateien", vm.trashCount) + " · " + Guide.fmtSize(vm.trashItems.sumOf { it.size }) + "  ›", color = p.acc, fontWeight = FontWeight.SemiBold, fontSize = 13.sp,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { vm.storageOpen = false; vm.openTrash() }.padding(vertical = 6.dp).testTag("storage_trash"))
            Spacer(Modifier.height(20.dp))
        }
    }
}
