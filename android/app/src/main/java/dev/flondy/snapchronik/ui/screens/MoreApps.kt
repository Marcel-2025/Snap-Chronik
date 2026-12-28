package dev.flondy.snapchronik.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.LocalActions
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.appInsets

/**
 * 1.4.4: „Mehr Apps von Flondy Dev.“ – zuerst die PC Versionen (Microsoft Store), dann die Android Apps (Google Play).
 * Liste und Symbole liegen in der App (assets/flondy_apps.json, assets/apps), geprüft am Datum in der Datei.
 */
object FlondyApps {
    data class App(val name: String, val icon: String, val ms: String?, val play: String?, val game: Boolean)
    const val SELF = "dev.flondy.snap"
    fun parse(json: String): List<App> {
        val a = org.json.JSONObject(json).getJSONArray("apps")
        return (0 until a.length()).map { i -> a.getJSONObject(i).let { o ->
            App(o.getString("name"), o.getString("icon"), o.optString("ms").ifEmpty { null }, o.optString("play").ifEmpty { null }, o.optBoolean("game"))
        } }.filter { it.play != SELF }
    }
    fun load(ctx: Context): List<App> = runCatching { parse(ctx.assets.open("flondy_apps.json").bufferedReader().use { it.readText() }) }.getOrDefault(emptyList())
    fun msUrl(id: String) = "https://apps.microsoft.com/detail/$id"
    fun playUrl(pkg: String) = "https://play.google.com/store/apps/details?id=$pkg"
    /** PC Apps zuerst (mit Microsoft Store), danach reine Android Apps; Spiele jeweils hinten. */
    fun pc(l: List<App>) = l.filter { it.ms != null }.sortedBy { it.game }
    fun androidOnly(l: List<App>) = l.filter { it.ms == null && it.play != null }.sortedBy { it.game }
}

@Composable
fun MoreAppsScreen(vm: MainViewModel) {
    val p = LocalPal.current; val act = LocalActions.current; val ctx = LocalContext.current
    val apps = remember { FlondyApps.load(ctx) }
    val pc = remember(apps) { FlondyApps.pc(apps) }; val android = remember(apps) { FlondyApps.androidOnly(apps) }
    BackHandler { vm.moreAppsOpen = false }
    fun sendLink(a: FlondyApps.App) {
        val u = FlondyApps.msUrl(a.ms ?: return)
        runCatching { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, tr("{0} für Windows: {1}", a.name, u)), tr("Link an den PC senden"))) }
    }
    Column(Modifier.fillMaxSize().background(p.bg).clickable(enabled = false) {}.windowInsetsPadding(appInsets()).padding(horizontal = 14.dp).testTag("moreapps_screen")) {
        Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("✨ " + tr("Mehr Apps von Flondy Dev."), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f))
            Text("✕", color = p.muted, fontSize = 22.sp, modifier = Modifier.clip(RoundedCornerShape(22.dp)).clickable { vm.moreAppsOpen = false }
                .padding(12.dp).semantics { contentDescription = tr("Schließen") }.testTag("moreapps_close"))
        }
        LazyVerticalGrid(GridCells.Adaptive(300.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.testTag("moreapps_grid")) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(p.acc, p.acc.copy(alpha = 0.55f)))).padding(16.dp)) {
                    Text("💻 " + tr("Auch für deinen PC"), color = p.onAcc, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(tr("{0} Apps von Flondy Dev. gibt es auch für Windows im Microsoft Store, darunter Snap Chronik selbst. Tippe auf Microsoft Store oder schick dir den Link an den PC.", pc.size + 1), color = p.onAcc, fontSize = 13.sp)
                    Row(Modifier.padding(top = 10.dp)) {
                        Text("Snap Chronik · Microsoft Store", color = p.acc, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.clip(RoundedCornerShape(20.dp)).background(p.onAcc)
                            .clickable { act.openUri(FlondyApps.msUrl("9P41QXND4DGM")) }.padding(horizontal = 14.dp, vertical = 8.dp).testTag("moreapps_self_ms"))
                    }
                }
            }
            items(pc, key = { "pc_" + it.icon }) { a -> AppCard(a, true, { act.openUri(FlondyApps.msUrl(a.ms!!)) }, { sendLink(a) }, a.play?.let { pk -> { act.openUri(FlondyApps.playUrl(pk)) } }) }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text("📱 " + tr("Weitere Android Apps und Spiele"), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.padding(top = 10.dp))
            }
            items(android, key = { "and_" + it.icon }) { a -> AppCard(a, false, { act.openUri(FlondyApps.playUrl(a.play!!)) }, null, null) }
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(tr("Alle Apps bei Google Play"), color = p.acc, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(vertical = 14.dp).clip(RoundedCornerShape(10.dp))
                    .clickable { act.openUri("https://play.google.com/store/apps/dev?id=6892475632884505831") }.padding(8.dp))
            }
        }
    }
}

@Composable
private fun AppCard(a: FlondyApps.App, pc: Boolean, main: () -> Unit, send: (() -> Unit)?, play: (() -> Unit)?) {
    val p = LocalPal.current; val ctx = LocalContext.current
    val bmp = remember(a.icon) { runCatching { ctx.assets.open("apps/" + a.icon).use { BitmapFactory.decodeStream(it) }?.asImageBitmap() }.getOrNull() }
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.panel).border(1.dp, if (pc) p.acc.copy(alpha = 0.6f) else p.line, RoundedCornerShape(16.dp)).padding(12.dp).testTag(if (pc) "moreapps_pc" else "moreapps_android"),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(14.dp)).background(p.panel2)) { bmp?.let { Image(it, a.name, Modifier.fillMaxSize()) } }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(a.name, color = p.fg, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (pc) "Windows · Microsoft Store" + if (a.play != null) " · Android" else "" else (if (a.game) tr("Spiel") else "App") + " · Google Play", color = p.muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
            androidx.compose.foundation.layout.FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(if (pc) "Microsoft Store" else "Google Play", color = p.onAcc, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(p.acc).clickable(onClick = main).padding(horizontal = 10.dp, vertical = 5.dp), maxLines = 1, softWrap = false)
                send?.let { Text("🔗 " + tr("An PC senden"), color = p.fg, fontSize = 12.sp, modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(p.panel2).clickable(onClick = it).padding(horizontal = 10.dp, vertical = 5.dp), maxLines = 1, softWrap = false) }
                play?.let { Text("Android", color = p.fg, fontSize = 12.sp, maxLines = 1, softWrap = false, modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(p.panel2).clickable(onClick = it).padding(horizontal = 10.dp, vertical = 5.dp)) }
            }
        }
    }
}

/** Gut sichtbarer Hinweis (Seitenleiste, Mehr, Einstellungen, Über). */
@Composable
fun MoreAppsBanner(vm: MainViewModel, modifier: Modifier = Modifier, onOpen: () -> Unit = { vm.moreAppsOpen = true }) {
    val p = LocalPal.current
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Brush.linearGradient(listOf(p.acc, p.acc.copy(alpha = 0.6f)))).clickable(onClick = onOpen).padding(14.dp).testTag("moreapps_banner"),
        verticalAlignment = Alignment.CenterVertically) {
        Text("✨", fontSize = 24.sp); Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(tr("Mehr Apps von Flondy Dev."), color = p.onAcc, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(tr("Auch für deinen PC im Microsoft Store"), color = p.onAcc, fontSize = 12.sp)
        }
        Text("›", color = p.onAcc, fontSize = 24.sp, fontWeight = FontWeight.Bold)
    }
}
