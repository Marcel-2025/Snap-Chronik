package dev.flondy.snapchronik.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.core.Core
import dev.flondy.snapchronik.data.Demo
import dev.flondy.snapchronik.i18n.en
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.Chip
import dev.flondy.snapchronik.ui.LocalActions
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.Motion
import dev.flondy.snapchronik.ui.View

@Composable
fun Kpi(v: String, l: String, modifier: Modifier = Modifier) {
    val p = LocalPal.current
    Column(modifier.widthIn(min = 120.dp).clip(RoundedCornerShape(14.dp)).background(p.panel).padding(horizontal = 14.dp, vertical = 12.dp)) {
        Text(v, color = p.fg, fontSize = 24.sp, fontWeight = FontWeight.Bold); Text(l, color = p.muted, fontSize = 12.sp)
    }
}

@Composable
fun CheckScreen(vm: MainViewModel) {
    val p = LocalPal.current; val act = LocalActions.current; val items = vm.index?.items ?: emptyList()
    var tab by remember { mutableStateOf("none") }
    var askRepair by remember { mutableStateOf(false) }
    val groups = remember(items) { items.filter { it.check != null }.groupBy { it.check!! } }
    val props = remember(items) { items.mapNotNull { m -> vm.tools.proposal(m)?.let { m.id to it } }.toMap() }
    val folderLib = vm.libraries.firstOrNull { it.id == vm.libId }?.kind == "folder"
    val list = groups[tab] ?: emptyList()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        item {
            Text(tr("Prüfen"), color = p.fg, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text(dev.flondy.snapchronik.i18n.loc("Fotos, deren Datum fehlt oder nicht zum Ordnernamen passt. Ohne dich wird nichts verändert.", "Photos whose date is missing or doesn’t match the folder name. Nothing is changed without you."), color = p.muted)
            FlowRow(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Kpi("${groups["none"]?.size ?: 0}", tr("Kein Datum")); Kpi("${groups["folder"]?.size ?: 0}", tr("Passt nicht zum Ordner")); Kpi("${groups["flagged"]?.size ?: 0}", tr("Ordner „Datum passt nicht“")); Kpi("${props.size}", tr("reparierbar (JPG)"))
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Btn("🛠 ${tr("Reparieren")} (${props.size})" + if (vm.ent.premium) "" else " · PRO", primary = true, enabled = props.isNotEmpty()) {
                    if (!vm.requirePremium("repair")) return@Btn
                    if (!folderLib) vm.toast = dev.flondy.snapchronik.i18n.loc("Reparieren geht bei Ordner-Bibliotheken (mit Schreibrecht).", "Repairing works for folder libraries (write access).") else askRepair = true
                }
                Btn("📂 ${tr("Sortiert kopieren")}" + if (vm.ent.premium) "" else " · PRO") { if (vm.libId == Demo.ID) vm.toast = "Demo" else act.pickTarget() }
                Btn("🧬 ${tr("Duplikate finden")}" + if (vm.ent.premium) "" else " · PRO") { if (vm.libId != Demo.ID) vm.findDuplicates() else vm.toast = "Demo" }
            }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("none" to tr("Kein Datum"), "folder" to tr("Passt nicht zum Ordner"), "flagged" to tr("Ordner „Datum passt nicht“")).forEach { (k, l) -> Chip("$l (${groups[k]?.size ?: 0})", tab == k) { tab = k } }
            }
            if (list.isEmpty()) Text("✓ " + tr("Hier ist alles in Ordnung."), color = p.muted, modifier = Modifier.padding(30.dp))
        }
        items(list.take(500), key = { it.id }) { m ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(p.panel).padding(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Tile(vm, m, list, Modifier.size(62.dp)); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(m.name, color = p.fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(m.rel.substringBeforeLast('/', ""), color = p.muted, fontSize = 11.5.sp, maxLines = 1)
                    Text(fmtDay(m.day) + (m.rangeFrom?.let { " · " + (dev.flondy.snapchronik.i18n.loc("Ordner: ", "folder: ")) + Core.fmtRange(it, m.rangeTo!!) } ?: ""), color = p.muted, fontSize = 11.5.sp)
                    props[m.id]?.let { Text("→ ${fmtDay(it.date.take(10))} (${it.why})", color = p.acc, fontSize = 11.5.sp) }
                }
            }
        }
    }
    if (askRepair) AlertDialog(onDismissRequest = { askRepair = false }, containerColor = p.panel,
        title = { Text(tr("Reparieren"), color = p.fg) },
        text = { Text(tr("Schreibt das Aufnahmedatum in {0} JPG-Dateien. Die Bilder selbst bleiben unverändert.", props.size), color = p.fg) },
        confirmButton = { TextButton({ askRepair = false; vm.repair() }) { Text(tr("Reparieren"), color = p.acc) } }, dismissButton = { TextButton({ askRepair = false }) { Text(tr("Abbrechen"), color = p.muted) } })
    vm.dupGroups?.let { g ->
        AlertDialog(onDismissRequest = { vm.dupGroups = null }, containerColor = p.panel,
            title = { Text("🧬 ${g.size} " + dev.flondy.snapchronik.i18n.loc("Gruppen mit Duplikaten", "groups of duplicates"), color = p.fg) },
            text = { Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(dev.flondy.snapchronik.i18n.loc("Snap Chronik löscht nichts – öffne ein Foto und räume es in deiner Galerie-App auf.", "Snap Chronik deletes nothing – open a photo and share/delete it in your gallery app."), color = p.muted, fontSize = 12.sp)
                g.take(100).forEach { grp -> Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { grp.take(4).forEach { Tile(vm, it, grp, Modifier.size(56.dp)) } } }
            } },
            confirmButton = { TextButton({ vm.dupGroups = null }) { Text("OK", color = p.acc) } })
    }
}

@Composable
fun StatsScreen(vm: MainViewModel) {
    val p = LocalPal.current; val items = vm.index?.items ?: emptyList()
    if (items.isEmpty()) { Empty(vm); return }
    val days = remember(items) { items.map { it.day }.toSet().size }; val v = items.count { it.video }
    val grow = remember { Animatable(if (Motion.reduced) 1f else 0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(800)) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(tr("Statistik"), color = p.fg, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        FlowRow(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Kpi("${(items.size * grow.value).toInt()}", tr("Erinnerungen")); Kpi("${items.size - v}", tr("Fotos")); Kpi("$v", "Videos"); Kpi("$days", tr("Tage mit Fotos")); Kpi("${items.count { it.hasLoc }}", tr("mit Ort")); Kpi("%.1f".format(items.size.toFloat() / days), tr("pro aktivem Tag"))
        }
        val charts: @Composable () -> Unit = {
            Bars(tr("Pro Jahr"), items.groupingBy { it.day.take(4) }.eachCount().toSortedMap().toList(), grow.value)
            val wd = dev.flondy.snapchronik.i18n.DateFormats.weekdaysShort()
            val byWd = IntArray(7).also { a -> items.forEach { a[java.time.LocalDate.parse(it.day).dayOfWeek.value - 1]++ } }
            Bars(tr("Wochentag"), wd.zip(byWd.toList()), grow.value)
            val byH = IntArray(24).also { a -> items.forEach { a[it.d.substring(11, 13).toInt()]++ } }
            Bars(tr("Tageszeit"), byH.mapIndexed { i, n -> (if (i % 3 == 0) "${i}h" else "") to n }, grow.value)
            Bars(tr("Datumsquelle"), items.groupingBy { it.src }.eachCount().toList(), grow.value)
        }
        if (vm.ent.premium) charts() else Box {
            Column(Modifier.blur(8.dp).graphicsLayer { alpha = if (android.os.Build.VERSION.SDK_INT >= 31) 1f else 0.12f }) { charts() }
            Column(Modifier.align(Alignment.TopCenter).padding(top = 60.dp).clip(RoundedCornerShape(14.dp)).background(p.panel).padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📊 " + tr("Alle Diagramme mit Premium"), color = p.fg, fontWeight = FontWeight.SemiBold); Btn(tr("Premium freischalten"), primary = true) { vm.view = View.SHOP }
            }
        }
    }
}

@Composable
private fun Bars(title: String, data: List<Pair<String, Int>>, grow: Float) {
    val p = LocalPal.current; val max = (data.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
    Column(Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(14.dp)).background(p.panel).padding(14.dp)) {
        Text(title, color = p.fg, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
        Row(Modifier.fillMaxWidth().height(150.dp).padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.Bottom) {
            data.forEach { (l, n) ->
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    if (data.size <= 14) Text("$n", color = p.muted, fontSize = 9.sp, maxLines = 1)
                    Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.BottomCenter) {
                        Box(Modifier.fillMaxWidth().fillMaxHeight((n.toFloat() / max * grow).coerceAtLeast(0.01f)).clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp)).background(p.acc))
                    }
                    Text(l, color = p.muted, fontSize = 9.sp, maxLines = 1)
                }
            }
        }
    }
}
