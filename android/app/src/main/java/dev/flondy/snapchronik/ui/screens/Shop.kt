package dev.flondy.snapchronik.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.billing.BillingState
import dev.flondy.snapchronik.core.Entitlements
import dev.flondy.snapchronik.core.Skin
import dev.flondy.snapchronik.i18n.en
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.Badge
import dev.flondy.snapchronik.ui.LocalActions
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.Motion
import dev.flondy.snapchronik.ui.View

/** Premium-Funktionen (gleiche Liste wie Windows FEATS). */
val FEATS = listOf(
    listOf("libraries", "🗂️", "Mehrere Bibliotheken", "Galerie, Snapchat-Export, Google Fotos … nebeneinander, mit einem Tipp wechseln", "Multiple libraries", "Gallery, Snapchat export, Google Photos … side by side, switch with one tap"),
    listOf("wrapped", "🎬", "Jahresrückblick „Wrapped“", "Animierte Story pro Jahr mit Top-Tag, Top-Monat und Orten", "Year “Wrapped”", "Animated story per year with top day, top month and places"),
    listOf("repair", "🛠️", "Datum reparieren", "Aufnahmedatum aus Export oder Ordnername in die Fotos schreiben", "Repair dates", "Write the capture date from export or folder name into photos"),
    listOf("sortcopy", "📂", "Sortiert kopieren", "Alles nach Jahr und Monat in einen neuen Ordner kopieren", "Copy sorted", "Copy everything into year/month folders"),
    listOf("duplicates", "🧬", "Duplikate finden", "Gleiche Fotos aufspüren", "Find duplicates", "Track down identical photos"),
    listOf("statsCharts", "📊", "Alle Diagramme", "Jahre, Wochentage, Tageszeit, Datumsquellen", "All charts", "Years, weekdays, time of day, date sources"),
    listOf("accent", "🎨", "10 Premium-Designs + Neon Nacht", "Mitternacht, Ozean, Aurora, Neon, Kirschblüte … und eigene Akzentfarbe", "10 premium designs + Neon Night", "Midnight, Ocean, Aurora, Neon, Cherry Blossom … and your own accent color"),
    listOf("slideshowPro", "⏱️", "Diashow nach Wunsch", "Tempo 3, 5 oder 8 Sekunden, Übergänge Schieben, Überblenden, Zoom", "Custom slideshow", "Speed 3, 5 or 8 seconds, slide, fade or zoom transitions"),
    listOf("frame", "🖼️", "Bilderrahmen-Modus", "Tablet oder Handy als digitaler Bilderrahmen mit Uhr – ideal im Querformat", "Photo frame mode", "Turn a tablet or phone into a digital photo frame with clock – great in landscape"),
    listOf("seasonal", "🍂", "Saison-Designs", "Das Design wechselt automatisch mit der Jahreszeit", "Seasonal designs", "The design changes automatically with the season"),
    listOf("compare", "🕰️", "Damals & heute", "Dieselbe Woche aus allen Jahren nebeneinander im Kalender", "Then & now", "The same week from every year side by side in the calendar"),
)
/** Neu in 1.1.0 – bekommt im Shop das Abzeichen „NEU“. */
val NEW_FEATS = setOf("frame", "seasonal", "compare")

@Composable
fun ShopScreen(vm: MainViewModel, bs: BillingState) {
    val p = LocalPal.current; val act = LocalActions.current; val owned = bs.owned
    val inf = rememberInfiniteTransition(label = "shine"); val shine by inf.animateFloat(-1f, 2f, infiniteRepeatable(tween(4500)), label = "x")
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Brush.linearGradient(listOf(p.acc.copy(alpha = .35f), p.panel, p.acc2.copy(alpha = .3f)))).padding(22.dp)) {
            if (!Motion.reduced) Box(Modifier.matchParentSize().graphicsLayer { translationX = shine * size.width }.background(Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = .12f), Color.Transparent))))
            Column {
                Badge(if (vm.ent.premium) "✓ " + tr("Aktiv") else "PREMIUM")
                Text("Snap Chronik Premium", color = p.fg, fontSize = 26.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
                Text(dev.flondy.snapchronik.i18n.loc("Alle Bibliotheken, Jahres-Storys, Datum reparieren, Duplikate und alle Designs. Die Grundfunktionen bleiben für immer kostenlos.", "All your libraries, year stories, date repair, duplicates and every design. The basics stay free forever."), color = p.fg.copy(alpha = .85f))
            }
        }
        if (!bs.available) Text(dev.flondy.snapchronik.i18n.loc("Google Play ist auf diesem Gerät nicht verfügbar – die Gratisversion bleibt voll nutzbar.", "Google Play is not available on this device – the free version keeps working."), color = p.muted, fontSize = 12.5.sp, modifier = Modifier.padding(top = 10.dp))
        FlowRow(Modifier.padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val sub = Entitlements.PREMIUM_SUB in owned; val life = Entitlements.PREMIUM_UNLOCK in owned
            Plan(tr("Monatlich"), tr("jederzeit kündbar"), bs.prices[Entitlements.SUB_MONTHLY], sub || life, false) { act.buy(Entitlements.SUB_MONTHLY) }
            Plan(tr("Jährlich"), if (bs.trialYearly) tr("7 Tage gratis testen") else dev.flondy.snapchronik.i18n.loc("über 50 % sparen", "save over 50 %"), bs.prices[Entitlements.SUB_YEARLY], sub || life, true) { act.buy(Entitlements.SUB_YEARLY) }
            Plan(tr("Für immer"), tr("einmal zahlen"), bs.prices[Entitlements.PREMIUM_UNLOCK], life, false) { act.buy(Entitlements.PREMIUM_UNLOCK) }
        }
        SectionTitle(tr("Alles in Premium"))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            FEATS.forEachIndexed { i, f -> Feature(f[1], dev.flondy.snapchronik.i18n.loc(f[2], f[4]), dev.flondy.snapchronik.i18n.loc(f[3], f[5]), i, f[0] in NEW_FEATS) }
        }
        SectionTitle(tr("Design-Pakete"))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Plan("📼 Retro Film", "Polaroid · Kodak Gold · Super 8", bs.prices[Entitlements.PACK_RETRO], "retro" in vm.ent.packs, false) { act.buy(Entitlements.PACK_RETRO) }
            Plan("🌃 Neon Nacht", "Cyber · Vaporwave · Club" + dev.flondy.snapchronik.i18n.loc(" – in Premium enthalten", " – in Premium"), bs.prices[Entitlements.PACK_NEON], "neon" in vm.ent.packs, false) { act.buy(Entitlements.PACK_NEON) }
            Plan("🌲 Natur", (dev.flondy.snapchronik.i18n.loc("Wald · Herbst · Bergsee", "Forest · Autumn · Alpine Lake")) + " · " + tr("NEU"), bs.prices[Entitlements.PACK_NATUR], "natur" in vm.ent.packs, false) { act.buy(Entitlements.PACK_NATUR) }
            val all3 = listOf("retro", "neon", "natur").all { it in vm.ent.packs }
            Plan("🎁 " + (dev.flondy.snapchronik.i18n.loc("Alle Pakete", "All packs")), dev.flondy.snapchronik.i18n.loc("Retro + Neon + Natur, 9 Designs", "Retro + Neon + Nature, 9 designs"), bs.prices[Entitlements.PACK_ALLE], all3, true) { act.buy(Entitlements.PACK_ALLE) }
        }
        SectionTitle(dev.flondy.snapchronik.i18n.loc("Designs – jedes 30 Sekunden ausprobieren", "Designs – try any for 30 seconds"))
        SkinGrid(vm)
        SectionTitle(tr("Gratis und Premium"))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.panel).padding(12.dp)) {
            val rows = listOf((dev.flondy.snapchronik.i18n.loc("Snapchat / Google Fotos / Galerie einlesen", "Read Snapchat / Google Photos / gallery")) to "✓", (dev.flondy.snapchronik.i18n.loc("Feed, Chronik, Rückblick, Karte, Alben", "Feed, timeline, memories, map, albums")) to "✓",
                (dev.flondy.snapchronik.i18n.loc("Diashow, Favoriten, Sticker", "Slideshow, favorites, stickers")) to "✓", (dev.flondy.snapchronik.i18n.loc("Datum-Prüfer (anzeigen)", "Date checker (view)")) to "✓", tr("Bibliotheken") to "1", (dev.flondy.snapchronik.i18n.loc("Kalender mit Wärmekarte", "Calendar with heat map")) to "✓", (dev.flondy.snapchronik.i18n.loc("Tablet- & Querformat-Layout", "Tablet & landscape layout")) to "✓") + FEATS.map { (if (en) it[4] else it[2]) to "–" }
            Row { Text("", Modifier.weight(1f)); Text(tr("Gratis"), color = p.muted, modifier = Modifier.width(64.dp), textAlign = TextAlign.Center, fontSize = 12.sp); Text("Premium", color = p.muted, modifier = Modifier.width(70.dp), textAlign = TextAlign.Center, fontSize = 12.sp) }
            rows.forEach { (l, f) -> Row(Modifier.padding(vertical = 5.dp)) { Text(l, color = p.fg, fontSize = 13.sp, modifier = Modifier.weight(1f)); Text(f, color = p.fg, modifier = Modifier.width(64.dp), textAlign = TextAlign.Center); Text(if (f == "1") "∞" else "✓", color = p.acc, modifier = Modifier.width(70.dp), textAlign = TextAlign.Center) } }
        }
        Row(Modifier.padding(vertical = 14.dp)) { Btn(tr("Käufe wiederherstellen")) { act.restore() }; Btn(tr("Abo verwalten")) { act.manageSubs() } }
        Text(dev.flondy.snapchronik.i18n.loc("Preise kommen von Google Play. Abos verlängern sich automatisch und sind jederzeit in Google Play kündbar.", "Prices come from Google Play. Subscriptions renew automatically and can be cancelled anytime in Google Play."), color = p.muted, fontSize = 11.5.sp)
        Spacer(Modifier.height(16.dp)); TipsSection(vm, bs)  // 1.4.0: Danke-Kaffee
        Spacer(Modifier.height(30.dp))
    }
}

@Composable
private fun Plan(title: String, sub: String, price: String?, owned: Boolean, best: Boolean, onBuy: () -> Unit) {
    val p = LocalPal.current
    Column(Modifier.widthIn(min = 150.dp, max = 260.dp).clip(RoundedCornerShape(16.dp)).background(p.panel).border(1.5.dp, if (best) p.acc else p.line, RoundedCornerShape(16.dp)).padding(16.dp)) {
        if (best) Badge(if (title.startsWith("🎁")) tr("Spar-Paket") else tr("Bester Preis"))
        Text(title, color = p.fg, fontWeight = FontWeight.SemiBold, fontSize = 16.sp); Text(sub, color = p.muted, fontSize = 12.sp)
        Text(price ?: "—", color = p.fg, fontWeight = FontWeight.Bold, fontSize = 22.sp, modifier = Modifier.padding(vertical = 8.dp))
        if (owned) Btn("✓ " + tr("Gekauft"), enabled = false) {} else Btn(if (title == tr("Monatlich") || title == tr("Jährlich")) tr("Abonnieren") else tr("Kaufen"), primary = true, enabled = price != null, onClick = onBuy)
    }
}

@Composable
private fun Feature(icon: String, title: String, text: String, i: Int, isNew: Boolean = false) {
    val p = LocalPal.current
    val inf = rememberInfiniteTransition(label = "f"); val y by inf.animateFloat(0f, if (Motion.reduced) 0f else -6f, infiniteRepeatable(tween(1600 + i * 170), RepeatMode.Reverse), label = "y")
    Row(Modifier.widthIn(min = 260.dp, max = 360.dp).clip(RoundedCornerShape(14.dp)).background(p.panel).padding(12.dp)) {
        Box(Modifier.size(44.dp).graphicsLayer { translationY = y }.clip(RoundedCornerShape(12.dp)).background(p.acc.copy(alpha = .18f)), contentAlignment = Alignment.Center) { Text(icon, fontSize = 22.sp) }
        Spacer(Modifier.width(12.dp))
        Column { Row(verticalAlignment = Alignment.CenterVertically) { Text(title, color = p.fg, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp); if (isNew) { Spacer(Modifier.width(6.dp)); Badge(tr("NEU")) } }; Text(text, color = p.muted, fontSize = 12.sp) }
    }
}

@Composable
fun SkinGrid(vm: MainViewModel) {
    val p = LocalPal.current; val ent = vm.ent
    val active = vm.skins.effective(vm.chosenSkinId(), ent, !p.light, vm.previewSkin).id
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        vm.skins.skins.forEach { s -> SkinCard(s, s.id == active, ent.canUse(s)) { vm.chooseSkin(s.id) } }
    }
}

@Composable
private fun SkinCard(s: Skin, on: Boolean, can: Boolean, onClick: () -> Unit) {
    val p = LocalPal.current; val c = { v: Long -> Color(0xFF000000 or v) }
    Column(Modifier.width(132.dp).clip(RoundedCornerShape(14.dp)).border(2.dp, if (on) p.acc else p.line, RoundedCornerShape(14.dp)).clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth().height(72.dp).background(c(s.bg))) {
            Box(Modifier.width(34.dp).height(72.dp).background(c(s.panel)))
            Column(Modifier.padding(7.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(2) { r -> Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) { repeat(3) { k -> Box(Modifier.size(22.dp).clip(RoundedCornerShape(3.dp)).background(when (r * 3 + k) { 1 -> c(s.acc); 4 -> c(s.acc2); else -> c(s.panel2) })) } } }
            }
        }
        Row(Modifier.fillMaxWidth().background(p.panel).padding(horizontal = 8.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(dev.flondy.snapchronik.i18n.loc(s.name, s.nameEn), color = p.fg, fontSize = 12.sp, modifier = Modifier.weight(1f), maxLines = 1)
            if (s.new) { Badge(tr("NEU")); Spacer(Modifier.width(3.dp)) }
            Badge(when { s.pack == "free" -> tr("Gratis"); can -> "✓"; s.pack == "retro" -> "Retro"; s.pack == "neon" -> "Neon"; s.pack == "natur" -> "Natur"; else -> "PRO" }, ghost = !can)
        }
    }
}

@Composable
fun PremiumAskDialog(vm: MainViewModel, feature: String) {
    val p = LocalPal.current
    val f = FEATS.firstOrNull { it[0] == feature } ?: FEATS[0]
    AlertDialog(onDismissRequest = { vm.premiumAsk = null }, containerColor = p.panel,
        icon = { Text(f[1], fontSize = 44.sp) },
        title = { Text(dev.flondy.snapchronik.i18n.loc(f[2], f[4]), color = p.fg, textAlign = TextAlign.Center) },
        text = { Text(dev.flondy.snapchronik.i18n.loc(f[3], f[5]), color = p.muted, textAlign = TextAlign.Center) },
        confirmButton = { TextButton({ vm.premiumAsk = null; vm.view = View.SHOP }) { Text(tr("Premium freischalten"), color = p.acc, fontWeight = FontWeight.SemiBold) } },
        dismissButton = { TextButton({ vm.premiumAsk = null }) { Text(tr("Schließen"), color = p.muted) } })
}
