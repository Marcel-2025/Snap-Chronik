package dev.flondy.snapchronik.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.LocalActions
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.ThumbImage
import dev.flondy.snapchronik.ui.appInsets

/** 1.4.3/1.4.4: Privater Bereich (nur in Snap Chronik ausgeblendet, die Dateien bleiben in der Galerie). Liegt im App Fenster (nicht als Dialog), damit die Großansicht darüber öffnen kann. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PrivateScreen(vm: MainViewModel) {
    val p = LocalPal.current
    LaunchedEffect(Unit) { vm.reloadPrivate() }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { vm.privSel = emptySet() } }
    BackHandler { if (vm.privSel.isNotEmpty()) vm.privSel = emptySet() else vm.privateOpen = false }
    val sel = vm.privSel
    Column(Modifier.fillMaxSize().background(p.bg).clickable(enabled = false) {}.windowInsetsPadding(appInsets()).padding(14.dp).testTag("private_screen")) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("🔒 " + tr("Privater Bereich"), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f))
            Text("✕", color = p.muted, fontSize = 22.sp, modifier = Modifier.clip(RoundedCornerShape(22.dp)).clickable { vm.privateOpen = false }
                .padding(12.dp).semantics { contentDescription = tr("Schließen") }.testTag("private_close"))
        }
        Text(tr("In Snap Chronik nur hier sichtbar: nicht in Fotos, Favoriten, Kalender, Karte oder Rückblick. Die Dateien selbst bleiben unverändert in deiner Galerie, es wird nichts gelöscht."),
            color = p.muted, fontSize = 13.sp)
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Mit Displaysperre schützen"), color = p.fg, fontSize = 14.sp, modifier = Modifier.weight(1f))
            Switch(vm.privateLock, { vm.choosePrivateLock(it) }, Modifier.testTag("private_lock"),
                colors = SwitchDefaults.colors(checkedTrackColor = p.acc, checkedThumbColor = p.onAcc))
        }
        // 1.4.3: Mehrfachauswahl – lange drücken startet, Tippen wählt an/ab
        if (sel.isEmpty()) Text(tr("{0} Dateien", vm.privateItems.size) + if (vm.privateItems.isNotEmpty()) " · " + tr("Lange drücken wählt mehrere aus") else "", color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp))
        else Column(Modifier.fillMaxWidth().padding(bottom = 8.dp).clip(RoundedCornerShape(14.dp)).background(p.panel2).padding(horizontal = 10.dp, vertical = 6.dp).testTag("private_selbar")) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("✕", color = p.fg, fontSize = 18.sp, modifier = Modifier.clip(RoundedCornerShape(18.dp)).clickable { vm.privSel = emptySet() }.padding(10.dp).semantics { contentDescription = tr("Auswahl beenden") })
                Text(tr("{0} ausgewählt", sel.size), color = p.fg, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                TextButton({ vm.privSelAll() }) { Text(tr("Alle"), color = p.acc, fontWeight = FontWeight.SemiBold) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val chosen = { vm.privateItems.filter { it.id in vm.privSel } }
                TextButton({ vm.privateRestore(chosen()) }, Modifier.testTag("private_sel_restore")) { Text("🔓 " + tr("Wieder in Fotos zeigen"), color = p.fg) }
                TextButton({ vm.moveToTrash(chosen()); vm.privSel = emptySet() }, Modifier.testTag("private_sel_trash")) { Text("🗑 " + tr("Löschen"), color = p.fg) }
            }
        }
        if (vm.privateItems.isEmpty()) Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.panel).border(1.dp, p.line, RoundedCornerShape(14.dp)).padding(16.dp)) {
            Text(tr("Noch leer."), color = p.fg, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(4.dp))
            Text(tr("Bilder oder Videos lange drücken, auswählen und „Privat“ tippen. In der Großansicht geht es über das Schloss oben."), color = p.muted, fontSize = 13.sp)
        }
        LazyVerticalGrid(GridCells.Adaptive(110.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.testTag("private_grid")) {
            itemsIndexed(vm.privateItems, key = { _, m -> m.id }) { i, m ->
                val on = m.id in sel
                Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(6.dp)).background(p.panel2)
                    .then(if (on) Modifier.border(3.dp, p.acc, RoundedCornerShape(6.dp)) else Modifier)
                    .combinedClickable(onLongClick = { vm.togglePrivSel(m) }) { if (sel.isNotEmpty()) vm.togglePrivSel(m) else vm.viewer = vm.privateItems to i }.testTag("private_item")) {
                    ThumbImage(m, Modifier.fillMaxSize().padding(if (on) 6.dp else 0.dp), 320)
                    if (m.video) Text("▶", color = Color.White, fontSize = 20.sp, modifier = Modifier.align(Alignment.Center))
                    if (on) Text("✓", color = p.onAcc, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).clip(RoundedCornerShape(10.dp)).background(p.acc).padding(horizontal = 6.dp, vertical = 1.dp))
                }
            }
        }
    }
}

/** Nachfrage vor dem Verschieben in den privaten Bereich. */
@Composable
fun PrivateAskDialog(vm: MainViewModel) {
    val p = LocalPal.current; val act = LocalActions.current; val items = vm.privateAsk ?: return
    AlertDialog(onDismissRequest = { vm.privateAsk = null }, containerColor = p.panel, modifier = Modifier.widthIn(max = 520.dp).testTag("private_ask"),
        title = { Text("🔒 " + tr("In den privaten Bereich verschieben?"), color = p.fg) },
        text = { Text(tr("{0} Dateien werden in Snap Chronik aus Fotos, Favoriten, Kalender, Karte und Rückblick ausgeblendet und sind nur noch im privaten Bereich zu sehen. In deiner Galerie bleiben sie unverändert, es wird nichts gelöscht.", items.size), color = p.muted) },
        confirmButton = { TextButton({ vm.privateAsk = null; act.movePrivate(items) }, Modifier.testTag("private_ask_ok")) { Text(tr("Verschieben"), color = p.acc, fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton({ vm.privateAsk = null }) { Text(tr("Abbrechen"), color = p.muted) } })
}
