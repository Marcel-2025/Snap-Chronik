package dev.flondy.snapchronik.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import dev.flondy.snapchronik.core.Guide
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.ThumbImage
import dev.flondy.snapchronik.ui.appInsets

/**
 * 1.6.0: Papierkorb. Gelöschte Dateien sind hier, bis der Papierkorb geleert wird.
 * Erst beim Leeren werden die Dateien wirklich gelöscht (Ordner direkt, Galerie nach Bestätigung durch Android,
 * PC Bibliotheken nur aus Snap Chronik entfernt).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TrashScreen(vm: MainViewModel) {
    val p = LocalPal.current
    DisposableEffect(Unit) { onDispose { vm.trashSel = emptySet() } }
    BackHandler { if (vm.trashSel.isNotEmpty()) vm.trashSel = emptySet() else vm.trashOpen = false }
    val items = vm.trashItems
    val sel = vm.trashSel
    Box(Modifier.fillMaxSize().background(p.bg).clickable(enabled = false) {}.testTag("trash_screen")) {
        Column(Modifier.align(Alignment.TopCenter).widthIn(max = 1100.dp).fillMaxSize().windowInsetsPadding(appInsets()).padding(14.dp)) {
            LazyVerticalGrid(GridCells.Adaptive(110.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.fillMaxSize().testTag("trash_grid")) {
                // Kopf scrollt mit (Tablet: kein fester oberer Bereich)
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(Modifier.padding(bottom = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("🗑 " + tr("Papierkorb"), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f))
                            Text("✕", color = p.muted, fontSize = 22.sp, modifier = Modifier.clip(RoundedCornerShape(22.dp)).clickable { vm.trashOpen = false }
                                .padding(12.dp).semantics { contentDescription = tr("Schließen") }.testTag("trash_close"))
                        }
                        Text(if (vm.trashCanDelete) tr("Gelöschte Dateien bleiben hier, bis du den Papierkorb leerst. Erst dann werden sie wirklich von deinem Gerät gelöscht.")
                            else tr("Gelöschte Dateien bleiben hier, bis du den Papierkorb leerst. Dateien am PC oder in der Demo werden dabei nur aus Snap Chronik entfernt."),
                            color = p.muted, fontSize = 13.sp)
                        Spacer(Modifier.height(8.dp))
                        if (sel.isEmpty()) {
                            val size = items.sumOf { it.size }
                            Text(tr("{0} Dateien", items.size) + (if (size > 0) " · " + Guide.fmtSize(size) else "") + if (items.isNotEmpty()) " · " + tr("Lange drücken wählt mehrere aus") else "",
                                color = p.muted, fontSize = 12.sp, modifier = Modifier.testTag("trash_count"))
                            if (items.isNotEmpty()) Row(Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Pill("↩ " + tr("Alle wiederherstellen"), Modifier.testTag("trash_restore_all")) { vm.restoreAllTrash() }
                                Pill("🗑 " + tr("Papierkorb leeren"), Modifier.testTag("trash_empty"), danger = true) { vm.trashAsk = "all" }
                            }
                        } else Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.panel2).padding(horizontal = 10.dp, vertical = 6.dp).testTag("trash_selbar")) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("✕", color = p.fg, fontSize = 18.sp, modifier = Modifier.clip(RoundedCornerShape(18.dp)).clickable { vm.trashSel = emptySet() }.padding(10.dp).semantics { contentDescription = tr("Auswahl beenden") })
                                Text(tr("{0} ausgewählt", sel.size), color = p.fg, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                                TextButton({ vm.trashSelAll() }) { Text(tr("Alle"), color = p.acc, fontWeight = FontWeight.SemiBold) }
                            }
                            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Pill("↩ " + tr("Wiederherstellen"), Modifier.testTag("trash_sel_restore")) { vm.restoreTrashSel() }
                                Pill("🗑 " + tr("Endgültig löschen"), Modifier.testTag("trash_sel_delete"), danger = true) { vm.trashAsk = "sel" }
                            }
                        }
                        if (items.isEmpty()) Column(Modifier.fillMaxWidth().padding(top = 10.dp).clip(RoundedCornerShape(14.dp)).background(p.panel).border(1.dp, p.line, RoundedCornerShape(14.dp)).padding(16.dp).testTag("trash_empty_hint")) {
                            Text(tr("Der Papierkorb ist leer."), color = p.fg, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(4.dp))
                            Text(tr("Bilder oder Videos lange drücken, auswählen und „Löschen“ tippen. In der Großansicht geht es über 🗑 oben."), color = p.muted, fontSize = 13.sp)
                        }
                    }
                }
                itemsIndexed(items, key = { _, m -> m.id }) { i, m ->
                    val on = m.id in sel
                    Box(Modifier.aspectRatio(1f).clip(RoundedCornerShape(6.dp)).background(p.panel2)
                        .then(if (on) Modifier.border(3.dp, p.acc, RoundedCornerShape(6.dp)) else Modifier)
                        .combinedClickable(onLongClick = { vm.toggleTrashSel(m) }) { if (sel.isNotEmpty()) vm.toggleTrashSel(m) else vm.viewer = items to i }.testTag("trash_item")) {
                        ThumbImage(m, Modifier.fillMaxSize().padding(if (on) 6.dp else 0.dp), 320)
                        if (m.video) Text("▶", color = Color.White, fontSize = 20.sp, modifier = Modifier.align(Alignment.Center))
                        val d = vm.trashDays(m)
                        Text(if (d == 0) tr("heute") else tr("vor {0} Tagen", d), color = Color.White, fontSize = 10.sp,
                            modifier = Modifier.align(Alignment.BottomStart).padding(4.dp).clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha = .6f)).padding(horizontal = 5.dp, vertical = 1.dp))
                        if (on) Text("✓", color = p.onAcc, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).clip(RoundedCornerShape(10.dp)).background(p.acc).padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }
        }
        if (vm.trashBusy) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .35f)), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = p.acc) }
    }
}

@Composable
private fun Pill(label: String, modifier: Modifier = Modifier, danger: Boolean = false, onClick: () -> Unit) {
    val p = LocalPal.current
    Text(label, color = if (danger) Color.White else p.fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
        modifier = modifier.clip(RoundedCornerShape(18.dp)).background(if (danger) Color(0xFFC62828) else p.panel).border(1.dp, if (danger) Color(0xFFC62828) else p.line, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 9.dp))
}

/** Sicherheitsabfrage vor dem endgültigen Löschen. */
@Composable
fun TrashAskDialog(vm: MainViewModel) {
    val what = vm.trashAsk ?: return
    val p = LocalPal.current
    val n = if (what == "all") vm.trashItems.size else vm.trashSel.size
    AlertDialog(onDismissRequest = { vm.trashAsk = null }, containerColor = p.panel,
        title = { Text(if (what == "all") tr("Papierkorb leeren?") else tr("Endgültig löschen?"), color = p.fg) },
        text = { Text(tr("{0} Dateien werden endgültig gelöscht. Das kann nicht rückgängig gemacht werden.", n) +
            if (!vm.trashCanDelete) "\n\n" + tr("Dateien am PC oder in der Demo werden nur aus Snap Chronik entfernt.") else "", color = p.fg) },
        confirmButton = { TextButton({ if (what == "all") vm.emptyTrash() else vm.deleteTrashSel() }, Modifier.testTag("trash_ask_ok")) {
            Text(tr("Endgültig löschen"), color = Color(0xFFE53935), fontWeight = FontWeight.Bold) } },
        dismissButton = { TextButton({ vm.trashAsk = null }) { Text(tr("Abbrechen"), color = p.fg) } })
}

/** Android 11+: Das System fragt selbst nach, bevor Galerie Dateien gelöscht werden. */
@Composable
fun GalleryDeleteLauncher(vm: MainViewModel) {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r -> vm.galleryDeleteDone(r.resultCode == android.app.Activity.RESULT_OK) }
    val s = vm.galleryDelete
    LaunchedEffect(s) { if (s != null) runCatching { launcher.launch(IntentSenderRequest.Builder(s).build()) }.onFailure { vm.galleryDeleteDone(false) } }
}
