package dev.flondy.snapchronik.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.core.Core
import dev.flondy.snapchronik.data.Demo
import dev.flondy.snapchronik.data.Social
import dev.flondy.snapchronik.i18n.en
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.Chip
import dev.flondy.snapchronik.ui.LocalActions
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.View
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** 1.2.0: Instagram-, Facebook- und Snapchat-Daten (wie die Windows-Ansicht „Social-Daten“). */
private data class Brand(val name: String, val c1: Color, val c2: Color, val c3: Color, val fg: Color, val ico: String)
private val BRANDS = mapOf(
    "insta" to Brand("Instagram", Color(0xFF833AB4), Color(0xFFE1306C), Color(0xFFF77737), Color.White, "📸"),
    "fb" to Brand("Facebook", Color(0xFF1877F2), Color(0xFF1466D8), Color(0xFF0A4FB5), Color.White, "👥"),
    "snap" to Brand("Snapchat", Color(0xFFFFFC00), Color(0xFFFFE600), Color(0xFFFFD400), Color(0xFF111111), "👻"),
)
private val LISTS = mapOf(
    "followers" to ("Follower" to "Followers"), "following" to ("Gefolgt" to "Following"), "notBack" to ("Folgen dir nicht zurück" to "Don't follow you back"), "fans" to ("Du folgst nicht zurück" to "You don't follow back"),
    "friends" to ("Freunde" to "Friends"), "removedFriends" to ("Entfernte Freunde" to "Removed friends"), "closeFriends" to ("Enge Freunde" to "Close friends"), "unfollowedByMe" to ("Kürzlich entfolgt (von dir)" to "Recently unfollowed (by you)"),
    "blocked" to ("Blockiert" to "Blocked"), "pending" to ("Offene Anfragen" to "Pending requests"), "requests" to ("Anfragen" to "Requests"), "sentRequests" to ("Gesendete Anfragen" to "Sent requests"), "receivedRequests" to ("Erhaltene Anfragen" to "Received requests"), "rejectedRequests" to ("Abgelehnte Anfragen" to "Rejected requests"),
    "newFollowers" to ("Neue Follower" to "New followers"), "lostFollowers" to ("Entfolgt (seit letztem Export)" to "Unfollowed you (since last export)"), "newFriends" to ("Neue Freunde" to "New friends"), "lostFriends" to ("Nicht mehr befreundet" to "No longer friends"),
)
private fun ln(k: String) = LISTS[k]?.let { dev.flondy.snapchronik.i18n.loc(it.first, it.second) } ?: k
private fun fmtD(d: String?) = d?.takeIf { it.length >= 10 }?.let { "${it.substring(8, 10)}.${it.substring(5, 7)}.${it.take(4)}" } ?: ""
private fun nf(n: Int) = dev.flondy.snapchronik.i18n.I18n.num(n)

@Composable
fun SocialScreen(vm: MainViewModel) {
    val p = LocalPal.current; val act = LocalActions.current
    val exps = vm.social
    var ei by remember(vm.libId) { mutableIntStateOf(0) }
    var tab by remember(vm.libId, ei) { mutableStateOf("overview") }
    var list by remember(vm.libId, ei) { mutableStateOf<String?>(null) }
    var q by remember(tab, list) { mutableStateOf("") }
    var sec by remember(vm.libId, ei) { mutableStateOf<Social.Section?>(null) }
    var thread by remember(vm.libId, ei) { mutableStateOf<Social.Thread?>(null) }
    if (exps.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text(tr("Social-Daten"), color = p.fg, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            Text(tr("Instagram, Facebook und Snapchat – alles, was in deinem Export steckt."), color = p.muted, modifier = Modifier.padding(vertical = 8.dp))
            Card(fillW()) { Column {
                Text(tr("In dieser Bibliothek ist noch kein Export."), color = p.fg, fontWeight = FontWeight.SemiBold)
                Text("1. Instagram: " + tr("Kontenübersicht → Deine Informationen und Berechtigungen → Deine Informationen herunterladen (HTML oder JSON, „Gesamter Zeitraum“)."), color = p.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
                Text("2. Facebook: " + tr("Einstellungen → Kontenübersicht → Deine Informationen herunterladen."), color = p.muted, fontSize = 13.sp)
                Text("3. Snapchat: " + tr("Einstellungen → Meine Daten → Export anfordern."), color = p.muted, fontSize = 13.sp)
                Text(tr("ZIP entpacken und den Ordner mit „Ordner hinzufügen“ öffnen. Fotos und Videos landen in der Chronik, alles andere hier."), color = p.muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
                Btn(tr("Ordner wählen"), primary = true) { act.pickFolder() }
            } }
        }
        return
    }
    val x = exps[ei.coerceIn(0, exps.size - 1)]; val b = BRANDS[x.platform] ?: BRANDS["insta"]!!
    val cmp = remember(x) { if (vm.libId == Demo.ID) null else vm.socialCompare(x) }
    val P = remember(x, cmp) {
        val m = linkedMapOf<String, List<Core.Person>>(); m.putAll(x.people)
        val fo = x.people["followers"]; val fg = x.people["following"]
        if (fo != null && fg != null) { val fs = fo.map { it.n.lowercase() }.toSet(); val gs = fg.map { it.n.lowercase() }.toSet(); m["notBack"] = fg.filter { it.n.lowercase() !in fs }; m["fans"] = fo.filter { it.n.lowercase() !in gs } }
        cmp?.second?.let { d -> d["followers"]?.let { m["newFollowers"] = it.added.map { n -> Core.Person(n, null) }; m["lostFollowers"] = it.removed.map { n -> Core.Person(n, null) } }; d["friends"]?.takeIf { it.added.isNotEmpty() || it.removed.isNotEmpty() }?.let { m["newFriends"] = it.added.map { n -> Core.Person(n, null) }; m["lostFriends"] = it.removed.map { n -> Core.Person(n, null) } } }
        m.filterValues { it.isNotEmpty() }
    }
    val curList = list ?: P.keys.firstOrNull() ?: "followers"
    val locked = !vm.ent.allowed("social")
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp)) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) { exps.forEachIndexed { i, e -> Chip("${BRANDS[e.platform]?.ico ?: ""} ${BRANDS[e.platform]?.name ?: e.platform}" + if (e.owner.isNotEmpty()) " · ${e.owner}" else "", i == ei) { ei = i } } }
            if (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp >= 520) Box(Modifier.fillMaxWidth().padding(vertical = 10.dp).clip(RoundedCornerShape(18.dp)).background(Brush.linearGradient(listOf(b.c1, b.c2, b.c3))).padding(16.dp)) {
                Column {
                    Text("${b.ico} ${b.name}" + (x.exportedAt?.let { " · " + tr("Export vom {0}", fmtD(it)) } ?: ""), color = b.fg.copy(alpha = .85f), fontSize = 12.sp)
                    Text(x.owner.ifEmpty { b.name }, color = b.fg, fontSize = 24.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(x.dir, color = b.fg.copy(alpha = .8f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            x.error?.let { Text(it, color = Color(0xFFE55555)) }
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("overview" to tr("Überblick"), "people" to tr("Personen"), "chats" to "Chats", "all" to tr("Alle Daten")).forEach { (k, l) -> Chip(l, tab == k) { tab = k; sec = null; thread = null } }
            }
        }
        val body: @Composable () -> Unit = {
            when (tab) {
                "overview" -> Column(Modifier.fillMaxSize().verticalScroll2().padding(14.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("followers", "following", "friends", "notBack").forEach { k -> P[k]?.let { Kpi(nf(it.size), ln(k)) } }
                        val c = x.counts
                        listOf("chats" to "Chats", "messages" to tr("Nachrichten"), "comments" to tr("Kommentare"), "likes" to tr("Gefällt mir"), "posts" to tr("Beiträge"), "advertisers" to tr("Werbetreibende")).forEach { (k, l) -> c[k]?.takeIf { it > 0 }?.let { Kpi(nf(it), l) } }
                    }
                    val byY = (P["followers"] ?: P["friends"] ?: emptyList()).mapNotNull { it.d?.take(4) }.groupingBy { it }.eachCount().toSortedMap()
                    if (byY.isNotEmpty()) { SectionTitle(if (P.containsKey("followers")) tr("Neue Follower pro Jahr") else tr("Neue Freunde pro Jahr"))
                        val mx = byY.values.maxOrNull() ?: 1
                        Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
                            byY.forEach { (y, n) -> Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.Bottom, horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$n", color = p.muted, fontSize = 9.sp); Box(Modifier.fillMaxWidth().fillMaxHeight(n.toFloat() / mx * 0.8f).clip(RoundedCornerShape(topStart = 5.dp, topEnd = 5.dp)).background(b.c2)); Text("'" + y.takeLast(2), color = p.muted, fontSize = 9.sp) } }
                        } }
                    SectionTitle(if (cmp != null) tr("Seit dem letzten Export ({0})", fmtD(cmp.first)) else tr("Wer hat dir entfolgt?"))
                    if (cmp == null) Text(tr("Snap Chronik merkt sich die Listen jedes Exports (nur auf deinem Gerät). Lade in ein paar Wochen einen neuen Export herunter – dann siehst du hier, wer neu ist und wer dir entfolgt ist."), color = p.muted, fontSize = 13.sp)
                    SectionTitle(tr("Listen"))
                    P.forEach { (k, l) -> Row(Modifier.fillMaxWidth().clickable { tab = "people"; list = k }.padding(vertical = 8.dp)) { Text(ln(k), color = p.fg, modifier = Modifier.weight(1f)); Text(nf(l.size), color = p.acc, fontWeight = FontWeight.Bold) } }
                }
                "people" -> Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { P.forEach { (k, l) -> Chip("${ln(k)} · ${nf(l.size)}", k == curList) { list = k } } }
                    val L = (P[curList] ?: emptyList()).filter { q.isEmpty() || it.n.contains(q, true) }
                    Row(verticalAlignment = Alignment.CenterVertically) { OutlinedTextField(q, { q = it }, Modifier.weight(1f), placeholder = { Text(tr("Name suchen …")) }, singleLine = true); Btn("CSV") { act.saveCsv("${b.name} ${ln(curList)}", listOf(listOf("Name", tr("Seit"))) + L.map { listOf(it.n, it.d?.take(10)) }) } }
                    LazyColumn(Modifier.fillMaxSize()) { itemsIndexed(L, key = { i, it -> "$i${it.n}" }) { i, it -> Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) { Text("${i + 1}", color = p.muted, fontSize = 12.sp, modifier = Modifier.width(40.dp)); Text(it.n, color = p.fg, modifier = Modifier.weight(1f)); Text(fmtD(it.d), color = p.muted, fontSize = 12.sp) } } }
                }
                "chats" -> ChatsPane(vm, x, thread) { thread = it }
                else -> AllPane(vm, x, sec, b.name) { sec = it }
            }
        }
        if (locked && tab != "overview") Box(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().blur(8.dp)) { body() }
            Card(Modifier.align(Alignment.TopCenter).padding(24.dp).widthIn(max = 420.dp)) { Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("🔓 " + tr("Alle Listen, Chats und Daten mit Premium"), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(tr("Wer folgt dir nicht zurück, wer hat dir entfolgt, alle Nachrichten und jede Datenseite – mit Suche und CSV-Export."), color = p.muted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
                Btn(tr("Premium freischalten"), primary = true) { vm.view = View.SHOP }
            } }
        } else body()
    }
}

@Composable
private fun Modifier.verticalScroll2() = this.verticalScroll(rememberScrollState())

@Composable
private fun ChatsPane(vm: MainViewModel, x: Social.Export, sel: Social.Thread?, pick: (Social.Thread?) -> Unit) {
    val p = LocalPal.current
    if (x.threads.isEmpty()) { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(tr("Keine Chats im Export."), color = p.muted) }; return }
    var msgs by remember(sel) { mutableStateOf<List<Social.Msg>?>(null) }
    LaunchedEffect(sel) { msgs = null; if (sel != null && vm.ent.allowed("social")) msgs = withContext(Dispatchers.IO) { if (vm.libId == Demo.ID) Demo.demoThread(x, sel) else Social.thread(sel, x.me, x.owner) { vm.readUri(it) } } }
    BoxWithConstraints(Modifier.fillMaxSize().padding(14.dp)) {
        val two = maxWidth >= 600.dp
        val listPane: @Composable (Modifier) -> Unit = { m -> LazyColumn(m, verticalArrangement = Arrangement.spacedBy(4.dp)) { items(x.threads, key = { it.id }) { t ->
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(if (t == sel) p.panel2 else p.panel).clickable { pick(t) }.padding(10.dp)) { Text(t.title, color = p.fg, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis); Text("${nf(t.n)} · ${fmtD(t.last)}", color = p.muted, fontSize = 11.5.sp) } } } }
        val msgPane: @Composable (Modifier) -> Unit = { m ->
            val st = rememberLazyListState(); LaunchedEffect(msgs) { msgs?.let { if (it.isNotEmpty()) st.scrollToItem(it.size - 1) } }
            Column(m.clip(RoundedCornerShape(14.dp)).background(p.panel).padding(10.dp)) {
                if (!two) Text("← " + (sel?.title ?: ""), color = p.acc, modifier = Modifier.clickable { pick(null) }.padding(bottom = 6.dp))
                LazyColumn(state = st, verticalArrangement = Arrangement.spacedBy(4.dp)) { items(msgs ?: emptyList()) { m2 ->
                    val me = m2.me || (x.me.isNotEmpty() && m2.from == x.me)
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (me) Alignment.End else Alignment.Start) {
                        Text(m2.text.ifEmpty { m2.media.joinToString { "📎 " + it.substringAfterLast('/') } }, color = if (me) p.onAcc else p.fg, modifier = Modifier.widthIn(max = 300.dp).clip(RoundedCornerShape(14.dp)).background(if (me) p.acc else p.panel2).padding(horizontal = 11.dp, vertical = 7.dp))
                        Text((if (me) tr("Ich") else m2.from) + " · " + fmtD(m2.d) + " " + (m2.d?.drop(11)?.take(5) ?: ""), color = p.muted, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp))
                    } } }
            }
        }
        if (two) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) { listPane(Modifier.width(260.dp).fillMaxHeight()); if (sel != null) msgPane(Modifier.weight(1f).fillMaxHeight()) else Text(tr("Chat links auswählen."), color = p.muted) }
        else if (sel == null) listPane(Modifier.fillMaxSize()) else msgPane(Modifier.fillMaxSize())
    }
}

@Composable
private fun AllPane(vm: MainViewModel, x: Social.Export, sel: Social.Section?, brand: String, pick: (Social.Section?) -> Unit) {
    val p = LocalPal.current; val act = LocalActions.current
    if (sel == null) {
        Column(Modifier.fillMaxSize().verticalScroll2().padding(14.dp)) {
            x.sections.groupBy { it.cat }.toSortedMap().forEach { (cat, l) ->
                SectionTitle(cat.replace('_', ' ').replaceFirstChar { it.uppercase() })
                l.sortedByDescending { it.n }.forEach { s -> Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(12.dp)).background(p.panel).clickable { pick(s) }.padding(12.dp)) { Text(s.title, color = p.fg, fontSize = 13.5.sp, modifier = Modifier.weight(1f)); Text(nf(s.n), color = p.muted, fontSize = 12.sp) } }
            }
        }
        return
    }
    var data by remember(sel) { mutableStateOf<Pair<Int, List<Social.Row>>?>(null) }
    var q by remember(sel) { mutableStateOf("") }
    LaunchedEffect(sel) { if (vm.ent.allowed("social")) data = withContext(Dispatchers.IO) { if (vm.libId == Demo.ID) Demo.demoSection(x, sel) else vm.readUri(sel.uri)?.let { Social.section(it, sel.rel) } ?: (0 to emptyList()) } }
    Column(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) { Btn("← " + tr("Zurück")) { pick(null) }; Text(sel.title, color = p.fg, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), maxLines = 2) }
        Row(verticalAlignment = Alignment.CenterVertically) { OutlinedTextField(q, { q = it }, Modifier.weight(1f), placeholder = { Text(tr("Suchen …")) }, singleLine = true)
            Btn("CSV") { data?.let { d -> act.saveCsv("$brand ${sel.title}", listOf(listOf(tr("Eintrag"), tr("Details"), tr("Datum"))) + d.second.map { listOf(it.title, it.texts.joinToString(" | "), it.date) }) } } }
        val rows = data?.second?.filter { q.isEmpty() || (it.title + " " + it.texts.joinToString(" ")).contains(q, true) } ?: emptyList()
        Text(if (data == null) "…" else tr("{0} Einträge", nf(data!!.first)), color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(vertical = 6.dp))
        LazyColumn(Modifier.fillMaxSize()) { items(rows.take(1500)) { r -> Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
            Row { Text(r.title.ifEmpty { r.texts.firstOrNull() ?: "" }, color = p.fg, fontSize = 13.5.sp, modifier = Modifier.weight(1f)); Text(fmtD(r.date), color = p.muted, fontSize = 11.sp) }
            val rest = if (r.title.isEmpty()) r.texts.drop(1) else r.texts; if (rest.isNotEmpty()) Text(rest.joinToString(" · "), color = p.muted, fontSize = 12.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
        } } }
    }
}
