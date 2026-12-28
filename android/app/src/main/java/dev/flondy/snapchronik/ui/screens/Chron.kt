package dev.flondy.snapchronik.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.testTag
import dev.flondy.snapchronik.core.Core
import dev.flondy.snapchronik.i18n.en
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.Motion
import dev.flondy.snapchronik.ui.View

@Composable
fun ChronScreen(vm: MainViewModel) {
    val p = LocalPal.current; val items = vm.visibleItems
    if (items.isEmpty()) { Empty(vm); return }
    val years = remember(items) { items.groupBy { it.day.take(4) }.toSortedMap(reverseOrder()) }
    val grow = remember { Animatable(if (Motion.reduced) 1f else 0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(700)) }
    LazyVerticalGrid(GridCells.Adaptive(280.dp), contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
        item(span = { GridItemSpan(maxLineSpan) }) { Column { Text(tr("Chronik"), color = p.fg, fontSize = 23.sp, fontWeight = FontWeight.Bold); Text("${tr("{0} Erinnerungen", items.size)} · ${years.lastKey()} – ${years.firstKey()}", color = p.muted) } }
        years.forEach { (y, ms) ->
            item(key = y) {
                val mo = IntArray(12).also { a -> ms.forEach { a[it.day.substring(5, 7).toInt() - 1]++ } }; val max = mo.max().coerceAtLeast(1); val v = ms.count { it.video }
                Column(Modifier.clip(RoundedCornerShape(14.dp)).background(p.panel).clickable { vm.filterBy(vm.filter.copy(q = y)); vm.view = View.FEED }.padding(16.dp)) {
                    Text(y, color = p.fg, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text("${tr("{0} Erinnerungen", ms.size)} · $v ${if (v == 1) "Video" else "Videos"}", color = p.muted, fontSize = 12.5.sp)
                    Row(Modifier.fillMaxWidth().height(64.dp).padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
                        mo.forEachIndexed { i, n -> Box(Modifier.weight(1f).fillMaxHeight(((n.toFloat() / max).coerceAtLeast(.03f)) * grow.value).clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)).background(p.acc)
                            .clickable { vm.filterBy(vm.filter.copy(q = "%02d.%s".format(i + 1, y))); vm.view = View.FEED }) }
                    }
                    Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                        val step = maxOf(1, ms.size / 4); (0 until 4).mapNotNull { ms.getOrNull(it * step) }.forEach { Tile(vm, it, ms, Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
fun AlbumsScreen(vm: MainViewModel) {
    val p = LocalPal.current; val items = vm.visibleItems
    val byId = remember(items) { items.associateBy { it.id } }
    val albums = remember(items) { items.filter { it.album != null }.groupBy { it.album!! }.map { (n, ms) -> Triple(n, ms, ms.last().day to ms.first().day) }.sortedByDescending { it.third.second } }
    var newAsk by remember { mutableStateOf(false) }
    var edit by remember { mutableStateOf<dev.flondy.snapchronik.data.UAlbum?>(null) }
    LazyVerticalGrid(GridCells.Adaptive(160.dp), contentPadding = PaddingValues(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxSize().testTag("albums_grid")) {
        // 1.3.0: eigene Alben
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column { Text(tr("Meine Alben"), color = p.fg, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text(tr("Eigene Alben anlegen: in „Fotos“ ein Bild gedrückt halten, weitere antippen, dann „Zum Album“."), color = p.muted) }
        }
        item(key = "new") {
            Column(Modifier.clickable { newAsk = true }) {
                Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(p.panel2).border(2.dp, p.line, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) { Text("+", color = p.acc, fontSize = 48.sp) }
                Text(tr("Neues Album"), color = p.fg, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }
        items(vm.albums.sortedByDescending { it.created }, key = { "u" + it.id }) { a ->
            val ms = a.items.mapNotNull { byId[it] }
            Column(Modifier.clickable { vm.openAlbum(a.id) }) {
                Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(14.dp)).background(p.panel2), contentAlignment = Alignment.Center) {
                    if (ms.isNotEmpty()) dev.flondy.snapchronik.ui.ThumbImage(ms.first(), Modifier.fillMaxSize(), scale = androidx.compose.ui.layout.ContentScale.Fit) else Text("▣", color = p.muted, fontSize = 40.sp)
                    Text("⋮", color = androidx.compose.ui.graphics.Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).clip(RoundedCornerShape(10.dp)).background(androidx.compose.ui.graphics.Color(0x66000000)).clickable { edit = a }.padding(horizontal = 10.dp, vertical = 2.dp))
                }
                Text(a.name, color = p.fg, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                Text("${ms.size} · " + (if (ms.isEmpty()) tr("leer") else Core.fmtRange(ms.minOf { it.day }, ms.maxOf { it.day })), color = p.muted, fontSize = 12.sp)
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.padding(top = 10.dp)) { Text(tr("Aus deinen Ordnern"), color = p.fg, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text(if (albums.isEmpty()) (dev.flondy.snapchronik.i18n.loc("Alben entstehen aus Ordnernamen wie „Urlaub am Gardasee (Juli 2019)“.", "Albums come from folder names like “Holiday (July 2019)”.")) else "${albums.size} · " + (dev.flondy.snapchronik.i18n.loc("aus deinen Ordnernamen", "from your folder names")), color = p.muted) }
        }
        items(albums, key = { it.first }) { (n, ms, r) ->
            Column(Modifier.testTag("folder_album_$n").clickable { vm.filterBy(vm.filter.copy(album = n)); vm.view = View.FEED }) {
                Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(14.dp))) {
                    dev.flondy.snapchronik.ui.ThumbImage(ms.first(), Modifier.fillMaxSize(), scale = androidx.compose.ui.layout.ContentScale.Fit)
                    if (ms.first().video) Text("▶", color = androidx.compose.ui.graphics.Color.White, fontSize = 16.sp,
                        modifier = Modifier.align(Alignment.BottomStart).padding(8.dp).clip(RoundedCornerShape(8.dp)).background(androidx.compose.ui.graphics.Color(0x66000000)).padding(horizontal = 7.dp, vertical = 3.dp))
                }
                Text(n, color = p.fg, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 6.dp))
                Text("${ms.size} · ${Core.fmtRange(r.first, r.second)}", color = p.muted, fontSize = 12.sp)
            }
        }
    }
    if (newAsk) NameDialog(tr("Neues Album"), "", { newAsk = false }) { n -> newAsk = false; val id = vm.createAlbum(n); vm.openAlbum(id) }
    edit?.let { a ->
        var del by remember(a.id) { mutableStateOf(false) }
        if (!del) NameDialog(tr("Album umbenennen"), a.name, { edit = null }, extra = { TextButton({ del = true }) { Text(tr("Album löschen"), color = androidx.compose.ui.graphics.Color(0xFFFF6B6B)) } }) { n -> vm.renameAlbum(a.id, n); edit = null }
        else AlertDialog(onDismissRequest = { edit = null }, containerColor = p.panel, title = { Text(tr("Album löschen") + "?", color = p.fg) },
            text = { Text(tr("Nur das Album wird gelöscht – deine Fotos und Videos bleiben erhalten."), color = p.muted) },
            confirmButton = { TextButton({ vm.deleteAlbum(a.id); edit = null }) { Text(tr("Löschen"), color = androidx.compose.ui.graphics.Color(0xFFFF6B6B)) } },
            dismissButton = { TextButton({ edit = null }) { Text(tr("Abbrechen"), color = p.acc) } })
    }
}

@Composable
fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, extra: (@Composable () -> Unit)? = null, onOk: (String) -> Unit) {
    val p = LocalPal.current; var name by remember { mutableStateOf(initial) }
    AlertDialog(onDismissRequest = onDismiss, containerColor = p.panel, title = { Text(title, color = p.fg) },
        text = { Column { OutlinedTextField(name, { name = it }, singleLine = true, placeholder = { Text(tr("Name, z. B. Urlaub 2024"), color = p.muted) },
            colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.fg, unfocusedTextColor = p.fg, focusedBorderColor = p.acc, unfocusedBorderColor = p.line, cursorColor = p.acc)); extra?.invoke() } },
        confirmButton = { TextButton({ if (name.isNotBlank()) onOk(name) }, enabled = name.isNotBlank()) { Text("OK", color = p.acc) } },
        dismissButton = { TextButton(onDismiss) { Text(tr("Abbrechen"), color = p.acc) } })
}
