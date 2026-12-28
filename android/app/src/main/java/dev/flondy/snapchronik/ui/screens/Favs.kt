package dev.flondy.snapchronik.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.i18n.en
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.Ratios

/** 1.2.2: Eigene Abteilung für markierte Favoriten – nach Monaten, ganze Bilder, Diashow und Bilderrahmen. */
@Composable
fun FavsScreen(vm: MainViewModel, wide: Boolean) {
    val p = LocalPal.current
    val list = remember(vm.index, vm.favs, vm.excludedFolders) { vm.visibleItems.filter { it.id in vm.favs } }
    if (list.isEmpty()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text("♡", color = Color(0xFFFF4D6D), fontSize = 64.sp)
            Text(dev.flondy.snapchronik.i18n.loc("Noch keine Favoriten", "No favorites yet"), color = p.fg, fontSize = 19.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
            Text(dev.flondy.snapchronik.i18n.loc("Öffne ein Foto und tippe auf das Herz. Hier sammeln sich deine Lieblingsbilder.", "Open a photo and tap the heart. Your favorites are collected here."),
                color = p.muted, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
        }
        return
    }
    val groups = remember(list) { list.groupBy { it.d.take(7) }.toList() }
    val target = (if (wide) listOf(110, 150, 190, 250) else listOf(96, 124, 160, 210))[vm.tile.coerceIn(0, 3)].dp
    val videos = list.count { it.video }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = (maxWidth - 12.dp).value
        val layout by remember(groups, w, target, vm.fillTiles) { derivedStateOf { groups.map { (ym, ms) -> ym to Ratios.rows(ms, w, target.value, 3f, vm.fillTiles) } } }
        PhotoRows(vm, layout, list, rememberLazyListState(), Modifier.fillMaxSize(), top = {
            Column(Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 4.dp)) {
                Text("♥ " + tr("Favoriten"), color = p.fg, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                Text(tr("{0} Elemente", list.size) + " · $videos " + (dev.flondy.snapchronik.i18n.loc("Videos", "videos")) + " · ${list.size - videos} " + tr("Fotos"), color = p.muted, fontSize = 13.sp)
                Row(Modifier.padding(top = 8.dp)) {
                    Btn("▶ " + tr("Diashow"), primary = true) { vm.slideshow = true; vm.viewer = list to 0 }
                    Btn("🖼 " + tr("Bilderrahmen") + if (vm.ent.premium) "" else " · PRO") { vm.chooseFrameFavs(true); vm.startFrame() }
                }
            }
        }) { ym, n ->
            Row(Modifier.padding(top = 14.dp, bottom = 4.dp), verticalAlignment = Alignment.Bottom) {
                Text(monthName(ym.substring(5, 7).toInt()) + " " + ym.take(4), color = p.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                Text("  " + if (n == 1) tr("{0} Element", 1) else tr("{0} Elemente", n), color = p.muted, fontSize = 12.sp)
            }
        }
    }
}
