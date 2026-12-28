package dev.flondy.snapchronik.ui.screens

import dev.flondy.snapchronik.ui.Motion
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.layout.height
import dev.flondy.snapchronik.ui.Ratios
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.core.Core
import dev.flondy.snapchronik.data.MItem
import dev.flondy.snapchronik.i18n.en
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.i18n.DateFormats
import dev.flondy.snapchronik.i18n.I18n
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.ThumbImage
import dev.flondy.snapchronik.ui.UriImage
import kotlinx.coroutines.launch
import java.time.LocalDate
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.LaunchedEffect

fun fmtDay(day: String): String {
    return DateFormats.day(day, I18n.lang)
}
fun monthName(m: Int) = DateFormats.month(m, I18n.lang)
fun shortMonthName(m: Int) = DateFormats.month(m, I18n.lang, short = true)
/** 1.3.0 */
fun sortLabel(v: String) = when (v) { "old" -> tr("Älteste zuerst"); "name" -> tr("Name (A–Z)"); "size" -> tr("Größte zuerst"); else -> tr("Neueste zuerst") }

/** 1.4.0: Positionen der sichtbaren Kacheln (für „gedrückt halten und ziehen“). */
class TileBounds { val map = HashMap<String, androidx.compose.ui.geometry.Rect>(); fun hit(p: androidx.compose.ui.geometry.Offset) = map.entries.firstOrNull { it.value.contains(p) }?.key }
val LocalTileBounds = androidx.compose.runtime.staticCompositionLocalOf<TileBounds?> { null }

@Composable
fun Tile(vm: MainViewModel, m: MItem, list: List<MItem>, modifier: Modifier = Modifier, sized: Boolean = false) {
    val bounds = LocalTileBounds.current
    if (bounds != null) androidx.compose.runtime.DisposableEffect(m.id) { onDispose { bounds.map.remove(m.id) } }
    val p = LocalPal.current
    val frame = p.fx == "frame"
    val src = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val isSel = m.id in vm.selected
    val sc by androidx.compose.animation.core.animateFloatAsState(if ((pressed || isSel) && !Motion.reduced) (if (isSel) 0.9f else 0.94f) else 1f, label = "press")
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    Box(modifier.then(if (sized) Modifier else Modifier.aspectRatio(1f))
        .then(if (bounds != null) Modifier.onGloballyPositioned { bounds.map[m.id] = it.boundsInRoot() } else Modifier).graphicsLayer { scaleX = sc; scaleY = sc }.then(if (frame) Modifier.shadow(2.dp).background(Color.White).padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 11.dp) else Modifier)
        .clip(RoundedCornerShape(if (vm.square || frame) 0.dp else 6.dp)).background(p.panel2).testTag("media_tile")
        // 1.3.0: gedrückt halten = Auswahl starten; im Auswahlmodus antippen = (ab)wählen
        .combinedClickable(interactionSource = src, indication = androidx.compose.material3.ripple(),
            // im Feed/Favoriten übernimmt das Raster das Gedrückthalten (auch mit Ziehen), sonst die Kachel selbst
            onLongClick = if (bounds != null) null else ({ if (!vm.selecting) haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); if (vm.selecting) vm.toggleSel(m) else vm.startSelect(m, list) }),
            onClickLabel = tr("Öffnen"), onLongClickLabel = tr("Auswählen")) { if (vm.dragSelecting) return@combinedClickable; if (vm.selecting) vm.toggleSel(m) else vm.viewer = list to list.indexOf(m).coerceAtLeast(0) }) {
        // Standard: das ganze Bild (Fit; im Fotoformat-Raster passt die Kachel genau zum Bild), auf Wunsch füllend (Crop)
        val sc = if (vm.fillTiles) androidx.compose.ui.layout.ContentScale.Crop else androidx.compose.ui.layout.ContentScale.Fit
        ThumbImage(m, Modifier.fillMaxSize(), scale = sc)
        if (m.overlay != null && vm.overlays) UriImage(m.overlay, Modifier.fillMaxSize(), 320, sc)
        if (m.id in vm.favs) Text("♥", color = Color(0xFFFF4D6D), fontSize = 15.sp, modifier = Modifier.align(Alignment.TopStart).padding(5.dp))
        if (m.video) Text("▶", color = Color.White, fontSize = 12.sp, modifier = Modifier.align(Alignment.BottomStart).padding(6.dp))
        Row(Modifier.align(Alignment.TopEnd).padding(5.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            if (m.overlay != null) Dot("✎"); if (m.hasLoc) Dot("⌖")
        }
        // 1.3.0: neu im Ordner aufgetaucht
        if (m.id in vm.fresh && !vm.selecting) Text(dev.flondy.snapchronik.i18n.loc("NEU", "NEW"), color = p.onAcc, fontSize = 9.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp).clip(RoundedCornerShape(6.dp)).background(p.acc).padding(horizontal = 5.dp, vertical = 1.dp))
        if (vm.selecting) {
            if (isSel) Box(Modifier.fillMaxSize().border(3.dp, p.acc, RoundedCornerShape(if (vm.square || frame) 0.dp else 6.dp)).background(Color(0x33000000)))
            Box(Modifier.align(Alignment.TopStart).padding(6.dp).size(24.dp).clip(CircleShape).background(if (isSel) p.acc else Color(0x66000000)).border(2.dp, Color.White, CircleShape), contentAlignment = Alignment.Center) {
                if (isSel) Text("✓", color = p.onAcc, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** 1.2.2: Liste mit Kopfzeilen und Foto-Zeilen im echten Seitenverhältnis (Feed, Favoriten). */
@Composable
fun PhotoRows(vm: MainViewModel, layout: List<Pair<String, List<Ratios.TileRow>>>, viewerList: List<MItem>, state: LazyListState, modifier: Modifier = Modifier,
              top: (@Composable () -> Unit)? = null, header: @Composable (String, Int) -> Unit) {
    // 1.4.0: gedrückt halten startet die Auswahl, weiterziehen markiert alle Bilder dazwischen; am Rand scrollt die Liste mit
    val bounds = remember { TileBounds() }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var origin by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var finger by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
    var edge by remember { mutableStateOf(0f) }
    val byId = remember(viewerList) { viewerList.associateBy { it.id } }
    fun hitAt(local: androidx.compose.ui.geometry.Offset) = bounds.hit(local + origin)?.let { byId[it] }
    LaunchedEffect(edge != 0f) { while (edge != 0f) { state.scrollBy(edge); finger?.let { f -> hitAt(f)?.let { vm.dragTo(it) } }; kotlinx.coroutines.delay(16) } }
    androidx.compose.runtime.CompositionLocalProvider(LocalTileBounds provides bounds) {
    LazyColumn(modifier.onGloballyPositioned { origin = it.boundsInRoot().topLeft }.testTag("photo_rows")
        .pointerInput(viewerList) {
            val edgePx = 64.dp.toPx(); val speed = 14.dp.toPx()
            detectDragGesturesAfterLongPress(
                onDragStart = { o -> hitAt(o)?.let { m -> haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); vm.dragStart(m, viewerList); finger = o } },
                onDrag = { ch, _ -> if (!vm.dragSelecting) return@detectDragGesturesAfterLongPress
                    ch.consume(); val f = ch.position; finger = f; hitAt(f)?.let { vm.dragTo(it) }
                    edge = when { f.y < edgePx -> -speed * (1f - f.y / edgePx).coerceIn(0.2f, 1f); f.y > size.height - edgePx -> speed * (1f - (size.height - f.y) / edgePx).coerceIn(0.2f, 1f); else -> 0f } },
                onDragEnd = { edge = 0f; finger = null; vm.dragEnd() }, onDragCancel = { edge = 0f; finger = null; vm.dragEnd() })
        }, state = state, userScrollEnabled = !vm.dragSelecting, contentPadding = PaddingValues(start = 8.dp, end = 4.dp, bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        if (top != null) item(key = "top") { top() }
        layout.forEach { (key, rows) ->
            item(key = "h$key") { header(key, rows.sumOf { it.items.size }) }
            rows.forEachIndexed { ri, row -> item(key = "r$key/$ri") { TileRowView(vm, row, viewerList) } }
        }
    }
    }
}

@Composable
fun TileRowView(vm: MainViewModel, row: Ratios.TileRow, viewerList: List<MItem>) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        row.items.forEach { m ->
            val r = if (vm.fillTiles) 1f else Ratios.of(m)
            Tile(vm, m, viewerList, if (row.full) Modifier.weight(r).height(row.height.dp) else Modifier.width((r * row.height).dp).height(row.height.dp), sized = true)
        }
    }
}

/** Fotoformat-Raster ohne Lazy-Liste (für scrollbare Spalten, z. B. Kalender-Tag). */
@Composable
fun PhotoGrid(vm: MainViewModel, list: List<MItem>, target: androidx.compose.ui.unit.Dp) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val w = maxWidth.value
        val rows by remember(list, w, target, vm.fillTiles) { derivedStateOf { Ratios.rows(list, w, target.value, 3f, vm.fillTiles) } }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) { rows.forEach { TileRowView(vm, it, list) } }
    }
}

@Composable private fun Dot(s: String) = Box(Modifier.size(20.dp).clip(CircleShape).background(Color(0x8C000000)), contentAlignment = Alignment.Center) { Text(s, color = Color.White, fontSize = 10.sp) }

@Composable
fun FeedScreen(vm: MainViewModel, wide: Boolean) {
    val p = LocalPal.current
    if (vm.index == null || vm.index!!.items.isEmpty()) { Empty(vm); return }
    if (vm.days.isEmpty()) { Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
        Text(if (vm.filter.ualbum != null) tr("Das Album ist noch leer. Halte in „Fotos“ ein Bild gedrückt, wähle weitere aus und tippe auf „Zum Album“.") else tr("Nichts gefunden."), color = p.muted, textAlign = androidx.compose.ui.text.style.TextAlign.Center) }; return }
    val state = rememberLazyListState(); val scope = rememberCoroutineScope()
    val target = if (vm.compact) (if (wide) 84 else 64).dp else (if (wide) listOf(110, 150, 190, 250) else listOf(96, 124, 160, 210))[vm.tile.coerceIn(0, 3)].dp
    // 1.4.6: Hoch/Quer braucht die echten Seitenverhältnisse; neue Werte aus den Vorschaubildern nachziehen
    LaunchedEffect(vm.filter.orient) { if (vm.filter.orient != null) androidx.compose.runtime.snapshotFlow { Ratios.map.size }.collect { kotlinx.coroutines.delay(600); vm.refilter() } }
    var widthDp by remember { mutableStateOf(0f) }
    // 1.2.2: ganze Bilder – Zeilen im echten Seitenverhältnis (wie Google Fotos)
    val layout by remember(vm.days, widthDp, target, vm.fillTiles) { derivedStateOf { vm.days.map { (d, ms) -> d to Ratios.rows(ms, widthDp, target.value, 3f, vm.fillTiles) } } }
    // Positionen der Tagesköpfe für die Jahresleiste
    val headerIndex = remember(layout) { var i = 0; layout.map { (d, rows) -> val at = i; i += 1 + rows.size; d to at } }
    Box(Modifier.fillMaxSize()) {
    Row(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.weight(1f).fillMaxHeight()) {
            val w = (maxWidth - 12.dp).value; if (w != widthDp) widthDp = w
            PhotoRows(vm, layout, vm.list, state, Modifier.fillMaxSize(), top = if (vm.view == dev.flondy.snapchronik.ui.View.FEED && vm.onThisDay.isNotEmpty() && !vm.onThisDayHidden) ({ OnThisDayCard(vm) }) else null) { day, n ->
                Row(Modifier.fillMaxWidth().padding(top = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text(if (day == "*") (if (vm.timeline) sortLabel(vm.sort) else tr("Alle ohne Zeitleiste") + " · " + sortLabel(vm.sort)) else fmtDay(day), color = p.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                        Text(if (n == 1) tr("{0} Element", 1) else tr("{0} Elemente", n), color = p.muted, fontSize = 12.sp)
                    }
                    if (vm.selecting && day != "*") {
                        val ids = vm.days.firstOrNull { it.first == day }?.second.orEmpty()
                        val allSelected = ids.isNotEmpty() && ids.all { it.id in vm.selected }
                        Text(
                            tr(if (allSelected) "Tag abwählen" else "Tag auswählen"),
                            color = p.acc, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { vm.toggleDaySelection(day) }
                                .testTag("select_day_$day").padding(horizontal = 8.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
        // 1.2.0: Leiste rechts mit Jahren und den Monaten des aktuellen Jahres – antippen oder ziehen zum Springen
        if (headerIndex.firstOrNull()?.first != "*") {
        val years = remember(headerIndex) { headerIndex.groupBy { it.first.take(4) }.map { (y, l) -> y to l.first().second } }
        val months = remember(headerIndex) { Core.monthMarks(headerIndex.map { it.first }).map { (ym, i) -> ym to headerIndex[i].second } }
        val cur by remember { derivedStateOf { headerIndex.lastOrNull { it.second <= state.firstVisibleItemIndex }?.first } }
        val curY = cur?.take(4); val curYm = cur?.take(7)
        var dragging by remember { mutableStateOf(false) }
        BoxWithConstraints(Modifier.width(if (wide) 50.dp else 40.dp).fillMaxHeight().background(if (dragging) p.panel else Color.Transparent)
            .pointerInput(months) {
                detectVerticalDragGestures(onDragStart = { dragging = true }, onDragEnd = { dragging = false }, onDragCancel = { dragging = false }) { ch, _ ->
                    val f = (ch.position.y / size.height).coerceIn(0f, 1f); val k = (f * (months.size - 1)).toInt().coerceIn(0, months.size - 1)
                    scope.launch { state.scrollToItem(months[k].second) }
                }
            }) {
            val curMonths = months.filter { it.first.take(4) == curY }
            val crowded = maxHeight < ((years.size + curMonths.size) * 20).dp
            Column(Modifier.fillMaxSize().then(if (crowded) Modifier.verticalScroll(rememberScrollState()) else Modifier).padding(vertical = 8.dp), verticalArrangement = if (crowded) Arrangement.spacedBy(2.dp) else Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
                years.forEach { (y, idx) ->
                    Text(if (wide) y else "'" + y.takeLast(2), color = if (y == curY) p.acc else p.muted, fontSize = 11.sp, fontWeight = if (y == curY) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.clickable { scope.launch { state.scrollToItem(idx) } }.padding(2.dp))
                    if (y == curY) curMonths.forEach { (ym, mi) -> Text(shortMonthName(ym.substring(5, 7).toInt()), color = if (ym == curYm) p.fg else p.muted, fontSize = 9.5.sp, fontWeight = if (ym == curYm) FontWeight.Bold else FontWeight.Normal, modifier = Modifier.clickable { scope.launch { state.scrollToItem(mi) } }.padding(horizontal = 2.dp, vertical = 1.dp)) }
                }
            }
            val scrollInfo by remember(state) {
                derivedStateOf {
                    val info = state.layoutInfo
                    Triple(info.totalItemsCount, info.visibleItemsInfo.size, state.firstVisibleItemIndex)
                }
            }
            val (total, visible, first) = scrollInfo
            if (total > visible && visible > 0) {
                val trackHeight = (maxHeight - 16.dp).coerceAtLeast(1.dp)
                val thumbHeight = (trackHeight * (visible.toFloat() / total)).coerceAtLeast(28.dp).coerceAtMost(trackHeight)
                val progress = (first.toFloat() / (total - visible).coerceAtLeast(1)).coerceIn(0f, 1f)
                Box(
                    Modifier.align(Alignment.CenterEnd).fillMaxHeight().padding(vertical = 8.dp).width(6.dp)
                        .clip(CircleShape).background(p.line).testTag("feed_scrollbar")
                        .semantics { contentDescription = tr("Scrollposition") }
                ) {
                    Box(Modifier.fillMaxWidth().height(thumbHeight).offset(y = (trackHeight - thumbHeight) * progress)
                        .clip(CircleShape).background(p.acc))
                }
            }
            if (dragging && curYm != null && curYm.length >= 7) Text(monthName(curYm.substring(5, 7).toInt()) + " " + curYm.take(4), color = p.onAcc, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.align(Alignment.Center).offset(x = (-70).dp).clip(RoundedCornerShape(10.dp)).background(p.acc).padding(horizontal = 10.dp, vertical = 6.dp).width(110.dp))
        }
    }
    }
    // 1.2.0: Vorschaubilder werden im Hintergrund erzeugt und behalten
    vm.thumbProg?.let { (a, b) -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) { Text(tr("Vorschaubilder") + " $a / $b", color = p.muted, fontSize = 11.sp, modifier = Modifier.padding(8.dp).clip(RoundedCornerShape(12.dp)).background(p.panel).padding(horizontal = 10.dp, vertical = 4.dp)) } }
    }
}

@Composable
fun Empty(vm: MainViewModel) {
    val p = LocalPal.current; val act = dev.flondy.snapchronik.ui.LocalActions.current
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("📷", fontSize = 54.sp)
        Text(tr("Willkommen bei Snap Chronik"), color = p.fg, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        Text(tr("Deine Fotos und Snaps als Chronik – lokal, ohne Cloud, ohne Konto."), color = p.muted, modifier = Modifier.padding(vertical = 10.dp))
        Btn(tr("Handy-Galerie"), primary = true) { act.addGallery() }
        Btn(tr("Ordner wählen")) { act.pickFolder() }
        Btn("✨ " + tr("Demo ansehen")) { vm.openDemo() }
    }
}

@Composable
fun Btn(text: String, primary: Boolean = false, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val p = LocalPal.current
    Text(text, color = if (primary) p.onAcc else p.fg, fontWeight = if (primary) FontWeight.SemiBold else FontWeight.Normal, fontSize = 14.sp,
        modifier = modifier.padding(4.dp).clip(RoundedCornerShape(22.dp)).background(if (primary) p.acc else p.panel2).then(if (enabled) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = 18.dp, vertical = 10.dp))
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, color = LocalPal.current.fg, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, modifier = modifier.padding(top = 18.dp, bottom = 8.dp))
}

@Composable
fun Card(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val p = LocalPal.current
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(p.panel).padding(14.dp)) { content() }
}

fun fillW() = Modifier.fillMaxWidth()
