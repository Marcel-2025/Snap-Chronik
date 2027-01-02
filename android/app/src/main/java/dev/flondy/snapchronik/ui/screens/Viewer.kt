package dev.flondy.snapchronik.ui.screens

import dev.flondy.snapchronik.ui.barsPadding
import androidx.compose.foundation.layout.WindowInsetsSides

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.launch
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import dev.flondy.snapchronik.data.MItem
import dev.flondy.snapchronik.i18n.en
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.i18n.DateFormats
import dev.flondy.snapchronik.i18n.I18n
import dev.flondy.snapchronik.core.Core
import dev.flondy.snapchronik.ui.LocalActions
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.Motion
import dev.flondy.snapchronik.ui.ThumbImage
import dev.flondy.snapchronik.ui.UriImage

/** Großansicht: wischen, zoomen, Video, Sticker, Favorit, Teilen, Info mit Mini-Karte, Diashow mit Ken-Burns. */
@Composable
fun Viewer(vm: MainViewModel, list: List<MItem>, start: Int) {
    if (list.isEmpty()) {
        LaunchedEffect(Unit) { vm.viewer = null; vm.slideshow = false }
        return
    }
    val p = LocalPal.current; val act = LocalActions.current
    val pager = rememberPagerState(initialPage = start.coerceIn(0, (list.size - 1).coerceAtLeast(0))) { list.size }
    var info by vm::viewerInfo
    BackHandler { vm.viewer = null; vm.slideshow = false }
    val prog = remember { Animatable(0f) }
    LaunchedEffect(vm.slideshow, pager.currentPage, list.size) {
        prog.snapTo(0f)
        if (vm.slideshow) {
            prog.animateTo(1f, tween(vm.slideMs, easing = LinearEasing))
            val next = (pager.currentPage + 1) % list.size
            if (vm.transition == "slide" || next == 0) pager.animateScrollToPage(next) else pager.animateScrollToPage(next, animationSpec = tween(if (Motion.reduced) 0 else 1100))
        }
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
    // Tablet/Querformat: Info als Seitenleiste statt als Blatt von unten
    val side = maxWidth >= 840.dp || (maxWidth > maxHeight && maxWidth >= 600.dp)
    Row(Modifier.fillMaxSize()) {
    Box(Modifier.weight(1f).fillMaxSize()) {
        // 1.4.3: Bei Videos spult das Wischen (Touch Menü); Bilder wischen weiter zum nächsten Bild
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        val curVideo = list.getOrNull(pager.currentPage)?.let { it.video && it.demo < 0 } == true
        HorizontalPager(pager, Modifier.fillMaxSize(), userScrollEnabled = !curVideo || vm.slideshow, key = { list.getOrNull(it)?.id ?: "p$it" }) { page ->
            val m = list.getOrNull(page) ?: return@HorizontalPager
            val trans = vm.transition
            Box(Modifier.fillMaxSize().graphicsLayer {
                // Diashow-Übergänge (Premium): Überblenden / Zoom statt Schieben
                if (vm.slideshow && trans != "slide") {
                    val off = (pager.currentPage - page) + pager.currentPageOffsetFraction
                    translationX = off * size.width
                    alpha = (1f - kotlin.math.abs(off)).coerceIn(0f, 1f)
                    if (trans == "zoom") { val s = 1f + 0.18f * kotlin.math.abs(off); scaleX = s; scaleY = s }
                }
            }, contentAlignment = Alignment.Center) {
                if (m.video && m.demo < 0) VideoPlayer(vm, m.uri, page == pager.currentPage, loop = !vm.slideshow, volume = if (vm.muted) 0f else vm.volume / 100f, seekSwipe = !vm.slideshow,
                    touchMenu = !vm.slideshow,
                    onPrev = if (page > 0) ({ scope.launch { pager.animateScrollToPage(page - 1) } }) else null,
                    onNext = if (page < list.size - 1) ({ scope.launch { pager.animateScrollToPage(page + 1) } }) else null)
                else ZoomImage(m, kenBurns = vm.slideshow && page == pager.currentPage && !Motion.reduced)
                if (m.overlay != null && vm.overlays) UriImage(m.overlay, Modifier.fillMaxSize(), 1080, ContentScale.Fit)
            }
        }
        if (vm.slideshow) Box(Modifier.fillMaxWidth(prog.value).height(3.dp).background(p.acc))
        val m = list.getOrNull(pager.currentPage) ?: return@Box
        ViewerHeader(vm, m, pager.currentPage + 1, list.size) { info = !info }
        if (info && !side) InfoSheet(vm, m) { info = false }
    }
    if (info && side) {
        val m = list.getOrNull(pager.currentPage)
        if (m != null) Column(Modifier.width(360.dp).fillMaxHeight().background(p.panel).barsPadding(WindowInsetsSides.Top + WindowInsetsSides.End + WindowInsetsSides.Bottom).verticalScroll(rememberScrollState()).padding(18.dp)) { InfoContent(vm, m) }
    }
    }
    }
}

@Composable
internal fun ViewerHeader(vm: MainViewModel, m: MItem, position: Int, count: Int, toggleInfo: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xC0000000), Color.Transparent)))
        .barsPadding(WindowInsetsSides.Top + WindowInsetsSides.Horizontal).padding(10.dp).testTag("viewer_header")) {
        val compact = maxWidth < 600.dp
        Column {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IB(Icons.AutoMirrored.Filled.ArrowBack, label = tr("Zurück")) { vm.viewer = null; vm.slideshow = false }
                Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    Text(DateFormats.day(m.day, I18n.lang, compact), color = Color.White, fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.testTag("viewer_date"))
                    Text("${m.d.drop(11).take(5)} · $position / $count", color = Color(0xCCFFFFFF), fontSize = 12.sp,
                        maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis)
                }
                val priv = vm.isPriv(m)
                val favorite = m.id in vm.favs
                if (!priv) IB(if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, on = favorite,
                    label = tr(if (favorite) "Aus Favoriten entfernen" else "Zu Favoriten hinzufügen")) { vm.toggleFav(m) }
                if (compact) TrashButton(vm, m)
                if (!compact) ViewerActions(vm, m, compact = false)
                IB(Icons.Filled.Info, on = vm.viewerInfo, label = tr("Info"), onClick = toggleInfo)
            }
            if (compact) Row(Modifier.fillMaxWidth().testTag("viewer_actions"), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End) { ViewerActions(vm, m, compact = true) }
        }
    }
}

@Composable
private fun RowScope.ViewerActions(vm: MainViewModel, m: MItem, compact: Boolean) {
    val act = LocalActions.current
    if (m.overlay != null) IB(Icons.Filled.EmojiEmotions, on = vm.overlays, label = tr("Sticker ein-/ausblenden")) { vm.chooseOverlays(!vm.overlays) }
    IB(if (vm.slideshow) Icons.Filled.Pause else Icons.Filled.PlayArrow, on = vm.slideshow,
        label = tr(if (vm.slideshow) "Diashow pausieren" else "Diashow starten")) { vm.slideshow = !vm.slideshow }
    val priv = vm.isPriv(m)
    if (m.demo < 0 && !priv) IB(Icons.Filled.Share, label = tr("Teilen")) { act.share(m) }
    // 1.4.4: Privater Bereich – hinein (Schloss) bzw. wieder in Fotos zeigen. Die Datei bleibt immer in der Galerie, nichts wird gelöscht.
    if (m.demo < 0 && !priv && !m.uri.startsWith("http")) IB(Icons.Filled.Lock, label = tr("In den privaten Bereich")) { vm.privateAsk = listOf(m) }
    if (priv) IB(Icons.Filled.LockOpen, label = tr("Wieder in Fotos zeigen")) { vm.privateRestore(m) }
    // 1.6.0: Papierkorb (auf kleinen Handys oben neben dem Herz)
    if (!compact) TrashButton(vm, m)
    if (m.video) IB(if (vm.muted || vm.volume == 0) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
        on = !vm.muted, label = tr(if (vm.muted) "Ton einschalten" else "Stummschalten")) { vm.chooseMuted(!vm.muted) }
    if (m.video && !vm.muted) androidx.compose.material3.Slider(vm.volume / 100f, { vm.chooseVolume((it * 100).toInt()) },
        (if (compact) Modifier.weight(1f) else Modifier.width(96.dp)).padding(horizontal = 12.dp).semantics { contentDescription = tr("Lautstärke") })
}

@Composable
private fun TrashButton(vm: MainViewModel, m: MItem) {
    if (m.id in vm.trash) IB(Icons.Filled.Restore, label = tr("Wiederherstellen")) { vm.restoreFromTrash(listOf(m)); vm.viewer = null }
    else if (!dev.flondy.snapchronik.core.Vault.isPrivate(m)) IB(Icons.Filled.Delete, label = tr("Löschen")) { vm.moveToTrash(listOf(m)) }
}

@Composable
private fun IB(icon: ImageVector, on: Boolean = false, label: String, onClick: () -> Unit) {
    val p = LocalPal.current
    Box(Modifier.size(48.dp).clip(CircleShape).background(if (on) p.acc else Color(0x26FFFFFF)).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, label, tint = if (on) p.onAcc else Color.White, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun ZoomImage(m: MItem, kenBurns: Boolean) {
    var scale by remember { mutableFloatStateOf(1f) }; var ox by remember { mutableFloatStateOf(0f) }; var oy by remember { mutableFloatStateOf(0f) }
    val kb = remember(m.id) { Animatable(1f) }
    LaunchedEffect(kenBurns) { if (kenBurns) kb.animateTo(1.12f, tween(7000)) else kb.snapTo(1f) }
    // 1.2.3: Zoomen/Verschieben nur mit zwei Fingern oder wenn schon gezoomt ist –
    // sonst bleibt das Wischen nach links/rechts frei für das nächste/vorige Bild (vorher fing der Zoom jede Bewegung ab)
    Box(Modifier.fillMaxSize().pointerInput(m.id) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            do {
                val ev = awaitPointerEvent()
                val fingers = ev.changes.count { it.pressed }
                if (fingers > 1 || scale > 1.01f) {
                    scale = (scale * ev.calculateZoom()).coerceIn(1f, 5f)
                    if (scale > 1.01f) {
                        val pan = ev.calculatePan(); val mx = (scale - 1f) * size.width / 2f; val my = (scale - 1f) * size.height / 2f
                        val nx = ox + pan.x
                        // Am Bildrand weiterwischen → zum nächsten Bild (Bewegung nicht abfangen)
                        if (fingers == 1 && (nx > mx + 24f || nx < -mx - 24f)) { ox = ox.coerceIn(-mx, mx); continue }
                        ox = nx.coerceIn(-mx, mx); oy = (oy + pan.y).coerceIn(-my, my)
                    } else { scale = 1f; ox = 0f; oy = 0f }
                    ev.changes.forEach { if (it.positionChanged()) it.consume() }
                }
            } while (ev.changes.any { it.pressed })
        }
    }.pointerInput(m.id) { detectTapGestures(onDoubleTap = { scale = if (scale > 1f) 1f else 2.5f; ox = 0f; oy = 0f }) }, contentAlignment = Alignment.Center) {
        val mod = Modifier.fillMaxSize().graphicsLayer { scaleX = scale * kb.value; scaleY = scale * kb.value; translationX = ox; translationY = oy }
        ThumbImage(m, mod, size = 360, scale = ContentScale.Fit)       // sofort sichtbar
        if (m.demo >= 0) ThumbImage(m, mod, size = 1080, scale = ContentScale.Fit) else UriImage(m.uri, mod, 1600, ContentScale.Fit)
    }
}

@Composable
private fun InfoSheet(vm: MainViewModel, m: MItem, close: () -> Unit) {
    val p = LocalPal.current
    val srcTxt = mapOf("snap" to "Snapchat-Export", "insta" to "Instagram-Export", "fb" to "Facebook-Export", "exif" to "EXIF", "video" to dev.flondy.snapchronik.i18n.loc("Video-Metadaten", "Video metadata"), "name" to dev.flondy.snapchronik.i18n.loc("Dateiname", "File name"),
        "folder" to dev.flondy.snapchronik.i18n.loc("Ordnername (geschätzt)", "Folder name (estimated)"), "mtime" to dev.flondy.snapchronik.i18n.loc("Dateidatum (unsicher)", "File date (uncertain)"))[m.src] ?: m.src
    Box(Modifier.fillMaxSize().clickable(onClick = close), contentAlignment = Alignment.BottomCenter) {
        Column(Modifier.fillMaxWidth().widthIn(max = 640.dp).heightIn(max = 520.dp).clip(RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)).background(p.panel).clickable(enabled = false) {}.verticalScroll(rememberScrollState()).barsPadding(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal).padding(18.dp)) {
            InfoContent(vm, m)
        }
    }
}

@Composable
private fun InfoContent(vm: MainViewModel, m: MItem) {
    val p = LocalPal.current
    val srcTxt = mapOf("snap" to "Snapchat-Export", "insta" to "Instagram-Export", "fb" to "Facebook-Export", "exif" to "EXIF", "video" to dev.flondy.snapchronik.i18n.loc("Video-Metadaten", "Video metadata"), "name" to dev.flondy.snapchronik.i18n.loc("Dateiname", "File name"),
        "folder" to dev.flondy.snapchronik.i18n.loc("Ordnername (geschätzt)", "Folder name (estimated)"), "mtime" to dev.flondy.snapchronik.i18n.loc("Dateidatum (unsicher)", "File date (uncertain)"))[m.src] ?: m.src
    run {
            Text(tr("Info"), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(10.dp))
            Text("📅  ${fmtDay(m.day)} · ${m.d.substring(11, 16)}", color = p.fg); Text("      $srcTxt", color = p.muted, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
            Text("🖼  ${if (m.video) "Video" else "Foto"}${if (m.overlay != null) " · Sticker" else ""}", color = p.fg); Text("      ${m.rel}", color = p.muted, fontSize = 12.sp)
            m.album?.let { Text("      $it", color = p.muted, fontSize = 12.sp) }
            // 1.4.1: Ordner dieser Datei direkt in Fotos ausblenden (z. B. Bildschirmfotos)
            val dir = dev.flondy.snapchronik.core.FolderPaths.directoryOf(m.rel)
            val priv = vm.isPriv(m)
            if (priv) Text("🔒  " + tr("Privater Bereich"), color = p.acc, fontSize = 13.sp)
            if (!priv && dir.isNotEmpty() && !vm.isFolderExcluded(dir)) Text("🙈  " + tr("Diesen Ordner in Fotos ausblenden"), color = p.acc, fontSize = 13.sp,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { vm.viewer = null; vm.slideshow = false; vm.toggleFolderExclusion(dir); vm.toast = tr("Ordner ausgeblendet") + ": " + dir }.testTag("hide_folder").padding(vertical = 6.dp))
            m.check?.let { c ->
                Spacer(Modifier.height(8.dp))
                Text("⚠  " + when (c) { "none" -> tr("Kein Datum"); "folder" -> tr("Passt nicht zum Ordner") + (if (m.rangeFrom != null) " (${Core.fmtRange(m.rangeFrom, m.rangeTo!!)})" else ""); else -> tr("Ordner „Datum passt nicht“") }, color = p.acc)
            }
            Spacer(Modifier.height(8.dp))
            if (m.hasLoc) {
                Text("📍  ${tr("Aufnahmeort")}: ${"%.5f".format(m.lat)}, ${"%.5f".format(m.lon)} ${Cities.nearest(LocalContext.current, m.lat!!, m.lon!!)}", color = p.fg)
                MiniMap(vm, m, Modifier.fillMaxWidth().height(150.dp).padding(top = 8.dp).clip(RoundedCornerShape(10.dp)).background(p.panel2))
            } else Text("📍  " + tr("Kein Ort gespeichert"), color = p.muted)
            Spacer(Modifier.height(10.dp))
            if (!priv) Text("📆  " + tr("Kalender") + " ›", color = p.acc, modifier = Modifier.clickable { vm.viewer = null; vm.slideshow = false; vm.calendarJump(m.day) }.padding(vertical = 4.dp))
        }
}

@Composable
fun MiniMap(vm: MainViewModel, m0: MItem, modifier: Modifier) {
    val p = LocalPal.current; val ctx = LocalContext.current
    val geo = remember(vm.index, vm.excludedFolders) { vm.visibleItems.filter { it.hasLoc } }
    val cities = remember { Cities.load(ctx) }
    Canvas(modifier) {
        val z = 12; val (cx, cy) = MapMath.tile(m0.lat!!, m0.lon!!, z)
        geo.forEach { g -> val (x, y) = MapMath.tile(g.lat!!, g.lon!!, z); val px = size.width / 2 + (x - cx).toFloat() * 256; val py = size.height / 2 + (y - cy).toFloat() * 256
            if (px in 0f..size.width && py in 0f..size.height) drawCircle(p.acc.copy(alpha = .45f), 5f, androidx.compose.ui.geometry.Offset(px, py)) }
        cities.forEach { c -> if (c.pop >= 3000) { val (x, y) = MapMath.tile(c.lat, c.lon, z); val px = size.width / 2 + (x - cx).toFloat() * 256; val py = size.height / 2 + (y - cy).toFloat() * 256
            if (px in 20f..size.width - 20 && py in 14f..size.height - 6) drawContext.canvas.nativeCanvas.drawText(c.name, px, py, MapMath.labelPaint(p.fg, 26f)) } }
        drawCircle(Color(0xFFFF4040), 12f, center); drawCircle(Color.White, 12f, center, style = androidx.compose.ui.graphics.drawscope.Stroke(4f))
    }
}
