package dev.flondy.snapchronik.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.data.MItem
import dev.flondy.snapchronik.i18n.I18n
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.i18n.DateFormats
import dev.flondy.snapchronik.ui.LocalActions
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.ThumbImage
import dev.flondy.snapchronik.ui.UriImage
import dev.flondy.snapchronik.ui.barsPadding

/** 1.3.0: Snap-Feed – Vollbild, nach oben/unten wischen wie bei TikTok. Videos starten von selbst, waagerecht wischen spult. */
object ReelsLogic {
    fun build(src: List<MItem>, videosOnly: Boolean, shuffle: Boolean, seed: Long): List<MItem> {
        val l = if (videosOnly) src.filter { it.video } else src
        return if (shuffle) l.shuffled(java.util.Random(seed)) else l
    }
}

@Composable
fun Reels(vm: MainViewModel, source: List<MItem>, startId: String?) {
    val p = LocalPal.current; val act = LocalActions.current
    var videosOnly by rememberSaveable { mutableStateOf(vm.reelsVideosOnly) }
    var shuffle by rememberSaveable { mutableStateOf(false) }
    val seed = remember { System.currentTimeMillis() }
    var curId by rememberSaveable { mutableStateOf<String?>(null) }
    var counter by remember { mutableStateOf("") }
    val list = remember(source, videosOnly, shuffle) { ReelsLogic.build(source, videosOnly, shuffle, seed) }
    BackHandler { vm.reels = null }
    Box(Modifier.fillMaxSize().background(Color.Black).testTag("reels")) {
        if (list.isEmpty()) {
            Column(Modifier.align(Alignment.Center).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Filled.Movie, null, tint = Color.White, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(12.dp))
                Text(tr(if (videosOnly) "Keine Videos in dieser Auswahl." else "Nichts gefunden."), color = Color.White)
            }
        } else {
            androidx.compose.runtime.key(list) {
            // beim Umschalten (nur Videos / mischen) beim aktuellen Element bleiben, wenn es noch dabei ist
            val start = remember(list) { list.indexOfFirst { it.id == (curId ?: startId) }.coerceAtLeast(0) }
            val pager = rememberPagerState(initialPage = start) { list.size }
            LaunchedEffect(pager.currentPage, list) { curId = list.getOrNull(pager.currentPage)?.id; counter = "${pager.currentPage + 1} / ${list.size}" }
            VerticalPager(pager, Modifier.fillMaxSize(), key = { list.getOrNull(it)?.id ?: "r$it" }, beyondViewportPageCount = 1) { page ->
                val m = list.getOrNull(page) ?: return@VerticalPager
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (m.video && m.demo < 0) VideoPlayer(vm, m.uri, active = page == pager.currentPage, loop = true, volume = if (vm.muted) 0f else vm.volume / 100f, seekSwipe = true, vertical = false, bottomPad = 64.dp)
                    else {
                        ThumbImage(m, Modifier.fillMaxSize(), size = 360, scale = ContentScale.Fit)
                        if (m.demo >= 0) ThumbImage(m, Modifier.fillMaxSize(), size = 1080, scale = ContentScale.Fit) else UriImage(m.uri, Modifier.fillMaxSize(), 1600, ContentScale.Fit)
                    }
                    if (m.overlay != null && vm.overlays) UriImage(m.overlay, Modifier.fillMaxSize(), 1080, ContentScale.Fit)
                }
            }
            val m = list.getOrNull(pager.currentPage)
            if (m != null) {
                // unten links: Datum, Uhrzeit, Album
                Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0x99000000))))
                    .barsPadding(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal).padding(start = 16.dp, end = 84.dp, top = 30.dp, bottom = 18.dp)) {
                    Text(DateFormats.day(m.day, I18n.lang, false), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(m.d.drop(11).take(5) + (m.album?.let { " · $it" } ?: ""), color = Color(0xDDFFFFFF), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                // rechts: Knöpfe wie bei TikTok
                // Querformat/wenig Höhe: kleinere Knöpfe ohne Beschriftung, damit nichts unter die Statusleiste rutscht
                val compact = LocalConfiguration.current.screenHeightDp < 560
                Column(Modifier.align(Alignment.BottomEnd).barsPadding(WindowInsetsSides.Bottom + WindowInsetsSides.End).padding(end = 10.dp, bottom = if (compact) 12.dp else 96.dp), verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val fav = m.id in vm.favs
                    Side(if (fav) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder, tr("Favorit"), if (fav) Color(0xFFFF4D6D) else Color.White) { vm.toggleFav(m) }
                    Side(if (vm.muted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp, tr(if (vm.muted) "Ton an" else "Ton aus")) { vm.chooseMuted(!vm.muted) }
                    Side(Icons.Filled.Movie, tr("Nur Videos"), if (videosOnly) p.acc else Color.White) { videosOnly = !videosOnly; vm.chooseReelsVideosOnly(videosOnly) }
                    Side(Icons.Filled.Shuffle, tr("Mischen"), if (shuffle) p.acc else Color.White) { shuffle = !shuffle }
                    Side(Icons.Filled.Share, tr("Teilen")) { act.share(m) }
                    Side(Icons.Filled.OpenInFull, tr("Großansicht")) { val l = vm.list; val i = l.indexOfFirst { it.id == m.id }; vm.reels = null; if (i >= 0) vm.viewer = l to i }
                }
            }
            }
        }
        // oben: schließen + Titel
        Row(Modifier.align(Alignment.TopStart).fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0x99000000), Color.Transparent)))
            .barsPadding(WindowInsetsSides.Top + WindowInsetsSides.Horizontal).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).clip(CircleShape).clickable { vm.reels = null }.semantics { contentDescription = tr("Schließen") }, contentAlignment = Alignment.Center) { Icon(Icons.Filled.Close, null, tint = Color.White) }
            Spacer(Modifier.width(4.dp))
            Text(tr("Snap-Feed"), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.weight(1f))
            Text(if (list.isEmpty()) "" else counter + "  ↕", color = Color(0xCCFFFFFF), fontSize = 13.sp, modifier = Modifier.padding(end = 10.dp))
        }
    }
}

@Composable
private fun Side(icon: ImageVector, label: String, tint: Color = Color.White, onClick: () -> Unit) {
    val compact = LocalConfiguration.current.screenHeightDp < 560
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clickable(onClick = onClick).semantics { contentDescription = label }) {
        Box(Modifier.size(if (compact) 40.dp else 46.dp).clip(CircleShape).background(Color(0x59000000)), contentAlignment = Alignment.Center) { Icon(icon, null, tint = tint, modifier = Modifier.size(26.dp)) }
        if (!compact) Text(label, color = Color.White, fontSize = 10.sp, maxLines = 1, style = androidx.compose.ui.text.TextStyle(shadow = androidx.compose.ui.graphics.Shadow(Color.Black, blurRadius = 6f)))
    }
}
