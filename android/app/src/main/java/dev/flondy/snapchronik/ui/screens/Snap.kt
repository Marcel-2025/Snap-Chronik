package dev.flondy.snapchronik.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.i18n.en
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.Chip
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** Snapchat-Daten aus dem Export: Konto, Freunde, Chats als Sprechblasen, Werbeprofil. */
@Composable
fun SnapScreen(vm: MainViewModel) {
    val p = LocalPal.current
    var data by remember(vm.libId) { mutableStateOf<Map<String, Any?>?>(null) }
    LaunchedEffect(vm.libId) { data = withContext(Dispatchers.IO) { listOf("account.json", "friends.json", "chat_history.json", "ranking.json", "user_profile.json").associateWith { vm.snapJson(it) } } }
    val d = data ?: run { Text("…", color = p.muted, modifier = Modifier.padding(20.dp)); return }
    val acc = (d["account.json"] as? JSONObject)?.optJSONObject("Basic Information")
    val rank = (d["ranking.json"] as? JSONObject)?.optJSONObject("Statistics")
    val friends = (d["friends.json"] as? JSONObject)?.optJSONArray("Friends") ?: JSONArray()
    val chats = d["chat_history.json"] as? JSONObject
    val conv = chats?.keys()?.asSequence()?.map { it to chats.getJSONArray(it) }?.sortedByDescending { it.second.length() }?.toList() ?: emptyList()
    var sel by remember(vm.libId) { mutableStateOf(conv.firstOrNull()?.first) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(tr("Snapchat-Daten"), color = p.fg, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        Text(dev.flondy.snapchronik.i18n.loc("Alles, was Snapchat über dich gespeichert hat – aus deinem Export.", "Everything Snapchat stored about you, from your export."), color = p.muted)
        FlowRow(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Kpi(rank?.optString("Snapscore")?.substringBefore('.')?.ifEmpty { "–" } ?: "–", "Snapscore"); Kpi("${friends.length()}", tr("Freunde"))
            Kpi("${conv.sumOf { it.second.length() }}", "Chat"); Kpi(acc?.optString("Creation Date")?.take(10) ?: "–", dev.flondy.snapchronik.i18n.loc("Konto erstellt", "Account created"))
        }
        acc?.let { a ->
            SectionTitle(tr("Konto"))
            Card(Modifier.fillMaxWidth()) { Column { a.keys().asSequence().filter { !Regex("IP|Phone", RegexOption.IGNORE_CASE).containsMatchIn(it) }.forEach { k -> Row(Modifier.padding(vertical = 3.dp)) { Text(k, color = p.muted, fontSize = 12.5.sp, modifier = Modifier.weight(1f)); Text(a.optString(k), color = p.fg, fontSize = 12.5.sp, modifier = Modifier.weight(1.4f)) } } } }
        }
        (d["user_profile.json"] as? JSONObject)?.let { pr ->
            val tags = (pr.optJSONArray("Interest Categories")?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()) + (pr.optJSONArray("Content Categories")?.let { a -> (0 until minOf(30, a.length())).map { a.getString(it) } } ?: emptyList())
            if (tags.isNotEmpty()) { SectionTitle(dev.flondy.snapchronik.i18n.loc("Was Snapchat über dich ableitet", "What Snapchat thinks about you")); FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { tags.forEach { Text(it, color = p.fg, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(p.panel2).padding(horizontal = 9.dp, vertical = 3.dp)) } } }
        }
        if (friends.length() > 0) {
            SectionTitle("${tr("Freunde")} (${friends.length()})")
            Card(Modifier.fillMaxWidth()) { Column { (0 until friends.length()).map { friends.getJSONObject(it) }.forEach { f -> Row(Modifier.padding(vertical = 3.dp)) { Text(f.optString("Display Name"), color = p.fg, fontSize = 13.sp, modifier = Modifier.weight(1f)); Text(f.optString("Username"), color = p.muted, fontSize = 12.sp, modifier = Modifier.weight(1f)); Text(f.optString("Creation Timestamp").take(10), color = p.muted, fontSize = 12.sp) } } } }
        }
        if (conv.isNotEmpty()) {
            SectionTitle("Chats")
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { conv.forEach { (u, m) -> Chip("$u · ${m.length()}", sel == u) { sel = u } } }
            Spacer(Modifier.height(10.dp))
            val msgs = conv.firstOrNull { it.first == sel }?.second?.let { a -> (0 until a.length()).map { a.getJSONObject(it) }.sortedBy { it.optString("Created") } } ?: emptyList()
            Card(Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    msgs.forEach { m ->
                        val me = m.optBoolean("IsSender"); val content = m.optString("Content")
                        Column(Modifier.fillMaxWidth(), horizontalAlignment = if (me) Alignment.End else Alignment.Start) {
                            Box(Modifier.widthIn(max = 280.dp).clip(RoundedCornerShape(14.dp)).background(if (me) p.acc else p.panel2).padding(horizontal = 11.dp, vertical = 7.dp)) {
                                if (content.isNotEmpty()) Text(content, color = if (me) p.onAcc else p.fg, fontSize = 13.5.sp) else Text(m.optString("Media Type"), color = if (me) p.onAcc else p.muted, fontStyle = FontStyle.Italic, fontSize = 13.sp)
                            }
                            Text("${if (me) (dev.flondy.snapchronik.i18n.loc("Ich", "Me")) else m.optString("From")} · ${m.optString("Created").take(16)}", color = p.muted, fontSize = 10.5.sp)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(30.dp))
    }
}
