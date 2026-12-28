package dev.flondy.snapchronik.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.core.FolderPaths
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel

@Composable
fun FolderBrowserDialog(vm: MainViewModel) {
    val p = LocalPal.current
    val tree = remember(vm.index) { FolderPaths.tree(vm.index?.items.orEmpty()) }
    val selectedFolder = vm.filter.folder
    val initiallyExpanded = remember(vm.libId, vm.filter.folder) {
        selectedFolder?.split('/')?.let { parts ->
            parts.dropLast(1).indices.map { i -> parts.take(i + 1).joinToString("/") }.toSet()
        }.orEmpty()
    }
    var expanded by remember(vm.libId, vm.filter.folder) { mutableStateOf(initiallyExpanded) }
    val rows = remember(tree, expanded) { FolderPaths.visible(tree, expanded) }

    AlertDialog(
        onDismissRequest = vm::closeFolderBrowser,
        containerColor = p.panel,
        title = { Text(tr("Ordner durchsuchen"), color = p.fg) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    tr("Ordner antippen, um nur seine Bilder (mit Unterordnern) zu sehen. Mit ◉ blendest du einen Ordner (z. B. Bildschirmfotos) überall in der App aus – die Dateien bleiben unberührt."),
                    color = p.muted, fontSize = 12.sp,
                )
                if (vm.excludedFolders.isNotEmpty()) {
                    TextButton(onClick = vm::clearFolderExclusions) {
                        Text(tr("Ausgeblendete Ordner wieder einblenden"), color = p.acc)
                    }
                }
                if (tree.isEmpty()) {
                    Text(tr("Keine Ordner gefunden."), color = p.muted, modifier = Modifier.padding(vertical = 20.dp))
                } else {
                    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 440.dp).testTag("folder_tree")) {
                        items(rows, key = { it.node.path }) { entry ->
                            val node = entry.node
                            val explicit = vm.isFolderExplicitlyExcluded(node.path)
                            val hidden = vm.isFolderExcluded(node.path)
                            val inherited = hidden && !explicit
                            Row(
                                Modifier.fillMaxWidth().padding(start = (entry.depth * 14).dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    Modifier.size(36.dp).clip(CircleShape)
                                        .clickable(enabled = node.children.isNotEmpty()) {
                                            expanded = if (node.path in expanded) expanded - node.path else expanded + node.path
                                        }.semantics { contentDescription = tr(if (node.path in expanded) "Zuklappen" else "Aufklappen") },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (node.children.isNotEmpty()) Text(if (node.path in expanded) "▾" else "▸", color = p.fg, fontSize = 20.sp)
                                }
                                Column(
                                    Modifier.weight(1f).clip(CircleShape).clickable { vm.browseFolder(node.path) }
                                        .testTag("browse_folder_${node.path}").padding(horizontal = 8.dp, vertical = 6.dp),
                                ) {
                                    Text(
                                        node.name, color = if (node.path == vm.filter.folder) p.acc else p.fg,
                                        fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        tr("{0} Elemente", node.itemCount) +
                                            if (inherited) " · " + tr("Ausgeblendet durch übergeordneten Ordner") else "",
                                        color = p.muted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                Box(
                                    Modifier.size(40.dp).clip(CircleShape)
                                        .semantics {
                                            contentDescription = tr(
                                                when {
                                                    explicit -> "Ordner einblenden"
                                                    inherited -> "Ausgeblendet durch übergeordneten Ordner"
                                                    else -> "Ordner ausblenden"
                                                }
                                            )
                                        }
                                        .clickable(enabled = !inherited) { vm.toggleFolderExclusion(node.path) }
                                        .testTag("folder_visibility_${node.path}"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(if (hidden) "⊘" else "◉", color = if (hidden) p.muted else p.acc, fontSize = 18.sp)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = vm::closeFolderBrowser) { Text(tr("Fertig"), color = p.acc) }
        },
    )
}
