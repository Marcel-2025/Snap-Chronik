package dev.flondy.snapchronik.ui.screens

import dev.flondy.snapchronik.ui.barsPadding
import androidx.compose.foundation.layout.WindowInsetsSides

import androidx.compose.foundation.horizontalScroll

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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.BuildConfig
import dev.flondy.snapchronik.i18n.en
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.Badge
import dev.flondy.snapchronik.ui.Chip
import dev.flondy.snapchronik.ui.LocalActions
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.Motion
import dev.flondy.snapchronik.ui.View
import dev.flondy.snapchronik.ui.viewIcon

@Composable
fun MoreScreen(vm: MainViewModel) {
    val p = LocalPal.current; val items = vm.index?.items ?: emptyList()
    val entries = listOfNotNull(View.CHRON, View.MAP, View.ALBUMS, View.CHECK, View.STATS, if (vm.index?.snapData?.isNotEmpty() == true) View.SNAP else null, View.SOCIAL, View.SHOP, View.SETTINGS)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(tr("Mehr"), color = p.fg, fontSize = 23.sp, fontWeight = FontWeight.Bold)
        MoreAppsBanner(vm)
        entries.forEach { v ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.panel).clickable { vm.view = v }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(viewIcon(v), null, tint = p.acc); Spacer(Modifier.width(14.dp)); Text(tr(v.title), color = p.fg, fontSize = 15.sp, modifier = Modifier.weight(1f))
                if ((v == View.STATS || v == View.SOCIAL) && !vm.ent.premium) Badge("PRO", ghost = true)
                if (v == View.CHECK) items.count { it.check != null }.takeIf { it > 0 }?.let { Badge("$it") }
            }
        }
        Row(Modifier.padding(top = 6.dp)) {
            Btn("▶ " + tr("Diashow"), primary = true) { if (vm.list.isNotEmpty()) { vm.slideshow = true; vm.viewer = vm.list to 0 } }
            Btn("🔀 " + tr("Zufällige Erinnerung")) { if (items.isNotEmpty()) vm.viewer = items to items.indices.random() }
        }
        Btn("🖼️ " + tr("Bilderrahmen starten") + if (!vm.ent.premium) "  PRO" else "") { vm.startFrame() }
        val act = LocalActions.current
        Btn("🔒 " + tr("Privater Bereich")) { act.openPrivate() }
    }
}

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val p = LocalPal.current; val act = LocalActions.current
    var rename by remember { mutableStateOf<String?>(null) }; var remove by remember { mutableStateOf<String?>(null) }
    val left: @Composable () -> Unit = {
        SectionTitle(tr("Design")); SkinGrid(vm)
        SetRow(tr("Saison-Design") + " · " + tr("Wechselt mit der Jahreszeit"), pro = !vm.ent.premium) { Sw(vm.seasonal) { vm.chooseSeasonal(it) } }
        SectionTitle(dev.flondy.snapchronik.i18n.loc("Darstellung & Verhalten", "Look & behaviour"))
        SetRow(tr("Sprache & Land")) { Chip("🌍 " + (dev.flondy.snapchronik.i18n.I18n.LANGS.firstOrNull { it.first == vm.lang }?.second ?: vm.lang) + " · " + countryName(vm.country), false) { vm.langAsk = true } }
        SetRow(tr("Akzentfarbe"), pro = !vm.ent.premium) {
            listOf(null, "#FFFC00", "#FF4D6D", "#38BDF8", "#34D399", "#A78BFA", "#FB923C", "#F472D0").forEach { c ->
                Box(Modifier.size(28.dp).clip(CircleShape).background(c?.let { Color(android.graphics.Color.parseColor(it)) } ?: p.panel2).border(2.dp, if (vm.accent == c) p.fg else p.line, CircleShape).clickable { vm.chooseAccent(c) }, contentAlignment = Alignment.Center) { if (c == null) Text("✕", color = p.muted, fontSize = 11.sp) }
            }
        }
        SetRow(tr("Kachelgröße")) { listOf("S", "M", "L", "XL").forEachIndexed { i, l -> Chip(l, vm.tile == i) { vm.chooseTile(i) } } }
        SetRow(tr("Ecken")) { Chip(tr("Rund"), !vm.square) { vm.chooseSquare(false) }; Chip(tr("Eckig"), vm.square) { vm.chooseSquare(true) } }
        // 1.4.6: „Kacheln füllen“ entfällt, es wird immer das ganze Bild gezeigt
        SetRow(tr("Zeitleiste") + " · " + tr("Tage als Überschriften")) { Sw(vm.timeline) { vm.chooseTimeline(it) } }
        SetRow(tr("Kompakt") + " · " + tr("Kleine Kacheln")) { Sw(vm.compact) { vm.chooseCompact(it) } }
        // 1.3.0
        SetRow(tr("Ordner automatisch aktuell halten") + " · " + tr("Neue oder gelöschte Bilder und Videos erscheinen von selbst – ohne neu einzulesen.")) { Sw(vm.autoSync) { vm.chooseAutoSync(it) } }
        SetRow(tr("Sticker anzeigen")) { Sw(vm.overlays) { vm.chooseOverlays(it) } }
        SetRow(tr("Bewegung reduzieren")) { Sw(vm.reduce) { vm.chooseReduce(it) } }
    }
    val right: @Composable () -> Unit = {
        SectionTitle(tr("Diashow & Rahmen"))
        SetRow(tr("Diashow-Tempo"), pro = !vm.ent.premium) { listOf(3000, 5000, 8000).forEach { ms -> Chip("${ms / 1000}s", vm.slideMs == ms) { vm.chooseSlideMs(ms) } } }
        SetRow(tr("Übergang"), pro = !vm.ent.premium) { listOf("slide" to "Schieben", "fade" to "Überblenden", "zoom" to "Zoom").forEach { (k, l) -> Chip(tr(l), vm.transition == k) { vm.chooseTransition(k) } } }
        SetRow(tr("Bilderrahmen"), pro = !vm.ent.premium) {
            Chip("♥ " + tr("Nur Favoriten"), vm.frameFavs) { vm.chooseFrameFavs(!vm.frameFavs) }
            Chip("🕐 " + tr("Uhr anzeigen"), vm.frameClock) { vm.chooseFrameClock(!vm.frameClock) }
            Chip("▶ " + tr("Bilderrahmen starten"), false) { vm.startFrame() }
        }
        SectionTitle(tr("Bibliotheken"))
        vm.libraries.forEach { l ->
            Row(Modifier.fillMaxWidth().padding(bottom = 6.dp).clip(RoundedCornerShape(12.dp)).background(p.panel).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(l.name, color = p.fg, fontWeight = FontWeight.SemiBold); Text((when (l.kind) { "gallery" -> tr("Handy-Galerie"); "pc" -> tr("Vom PC (WLAN)"); else -> tr("Ordner") }) + if (l.count >= 0) " · ${tr("{0} Elemente", l.count)}" else "", color = p.muted, fontSize = 12.sp) }
                Text("✎", color = p.fg, modifier = Modifier.clickable { rename = l.id }.padding(8.dp)); Text("⟳", color = p.fg, modifier = Modifier.clickable { vm.scan(l.id) }.padding(8.dp)); Text("✕", color = p.fg, modifier = Modifier.clickable { remove = l.id }.padding(8.dp))
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState())) { Btn("＋ " + tr("Handy-Galerie")) { act.addGallery() }; Btn("＋ " + tr("Ordner wählen")) { act.pickFolder() }; Btn("💻 " + tr("Vom PC laden")) { vm.pcDialog = true } }
        if (vm.isTestBuild) {
            SectionTitle("🧪 " + tr("Test-Version"))
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).border(1.dp, Color(0xFFE5484D), RoundedCornerShape(12.dp)).clickable { vm.setDevPremiumForTesting(!vm.devPremium) }.testTag("dev_pro_switch").padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(tr("Pro zum Testen freischalten"), color = p.fg, fontWeight = FontWeight.SemiBold)
                    Text(tr("Nur in der Test-Version zum Ausprobieren aller Pro-Funktionen und Designs. Die Store-Version enthält diesen Schalter nicht."), color = p.muted, fontSize = 12.sp)
                }
                Switch(vm.devPremium, { vm.setDevPremiumForTesting(it) }, colors = SwitchDefaults.colors(checkedTrackColor = p.acc, checkedThumbColor = p.onAcc, uncheckedTrackColor = p.line))
            }
        }
        // 1.5.0: Teilen-Quest
        SectionTitle("🏆 " + tr("Teilen & Belohnungen"))
        SetRow(tr("Hinweis zum Teilen nach Erfolgen") + " · " + tr("Höchstens einmal am Tag")) { Sw(vm.shareHints) { vm.chooseShareHints(it) } }
        SetRow(tr("#Werbung beim Teilen anhängen")) { Sw(vm.adTag) { vm.chooseAdTag(it) } }
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            Btn("🏆 " + tr("Teilen & Belohnungen"), modifier = Modifier.testTag("settings_quest")) { vm.questOpen = true }
            if (vm.isTestBuild) Btn("🧪 " + tr("Erfolgsmoment simulieren"), modifier = Modifier.testTag("simulate_success")) { vm.simulateSuccess() }
        }
        SectionTitle(tr("Hilfe"))
        SetRow(tr("Tipps beim Benutzen anzeigen")) { Sw(vm.tipsOn) { vm.chooseTipsOn(it) } }
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            Btn("💡 " + tr("Was kann Snap Chronik?"), modifier = Modifier.testTag("settings_guide")) { vm.guideOpen = true }
            Btn(tr("Tipps wieder zeigen")) { vm.resetTips() }
            Btn("💾 " + tr("Speicherplatz")) { vm.storageOpen = true }
        }
        Btn(tr("Einführung zeigen")) { vm.onboarding = true }
        Text(dev.flondy.snapchronik.i18n.loc("Snap Chronik arbeitet offline. Deine Fotos verlassen nie dein Gerät (außer du lädst sie selbst im eigenen WLAN vom PC oder teilst sie). Kein Konto, keine Werbung, kein Tracking. Nur der Reiter „Fertige Werbung“ lädt Werbegrafiken von flondy.github.io. Ortsnamen: GeoNames (CC BY 4.0).", "Snap Chronik works offline. Your photos never leave your device (unless you load them from your own PC over Wi-Fi or share them). No account, no ads, no tracking. Only the „Ready made ads“ tab loads promo graphics from flondy.github.io. Place names: GeoNames (CC BY 4.0)."), color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 18.dp))
        SectionTitle(tr("Feedback & Ideen"))
        SupportRows(vm)
        Text("© 2019–2026 Flondy Dev. · flondy.dev@gmail.com", color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp))
    }
    // Tablet/Querformat: zwei Spalten, sonst untereinander
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val two = maxWidth >= 840.dp
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Text(tr("Einstellungen"), color = p.fg, fontSize = 23.sp, fontWeight = FontWeight.Bold)
            MoreAppsBanner(vm, Modifier.padding(vertical = 10.dp))
            Text("Snap Chronik ${BuildConfig.VERSION_NAME}", color = p.muted)
            if (two) Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) { Column(Modifier.weight(1.15f)) { left() }; Column(Modifier.weight(1f)) { right() } }
            else { left(); right() }
            Spacer(Modifier.height(30.dp))
        }
    }
    rename?.let { id ->
        var name by remember(id) { mutableStateOf(vm.libraries.firstOrNull { it.id == id }?.name ?: "") }
        AlertDialog(onDismissRequest = { rename = null }, containerColor = p.panel, title = { Text(tr("Umbenennen"), color = p.fg) }, text = { OutlinedTextField(name, { name = it }, singleLine = true) },
            confirmButton = { TextButton({ if (name.isNotBlank()) vm.renameLibrary(id, name.trim()); rename = null }) { Text("OK", color = p.acc) } }, dismissButton = { TextButton({ rename = null }) { Text(tr("Abbrechen"), color = p.muted) } })
    }
    remove?.let { id ->
        AlertDialog(onDismissRequest = { remove = null }, containerColor = p.panel, title = { Text(tr("Entfernen"), color = p.fg) },
            text = { Text(dev.flondy.snapchronik.i18n.loc("Bibliothek aus Snap Chronik entfernen? Deine Fotos bleiben unberührt.", "Remove this library from Snap Chronik? Your photos stay untouched."), color = p.fg) },
            confirmButton = { TextButton({ vm.removeLibrary(id); remove = null }) { Text(tr("Entfernen"), color = p.acc) } }, dismissButton = { TextButton({ remove = null }) { Text(tr("Abbrechen"), color = p.muted) } })
    }
}

@Composable
private fun SetRow(label: String, pro: Boolean = false, content: @Composable () -> Unit) {
    val p = LocalPal.current
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) { Text(label, color = p.muted, fontSize = 13.sp); if (pro) { Spacer(Modifier.width(6.dp)); Badge("PRO", ghost = true) } }
        FlowRow(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { content() }
    }
}

@Composable
private fun Sw(on: Boolean, set: (Boolean) -> Unit) {
    val p = LocalPal.current
    Switch(on, set, colors = SwitchDefaults.colors(checkedTrackColor = p.acc, checkedThumbColor = p.onAcc, uncheckedTrackColor = p.line))
}

@Composable
fun Onboarding(vm: MainViewModel) {
    val p = LocalPal.current; val act = LocalActions.current
    var k by remember { mutableIntStateOf(0) }
    val steps = listOf(
        Triple("📷", tr("Willkommen bei Snap Chronik"), tr("Deine Fotos und Snaps als Chronik – lokal, ohne Cloud, ohne Konto.")),
        Triple("🗂️", dev.flondy.snapchronik.i18n.loc("Jeder Ordner", "Any folder"), tr("Snapchat-Export, Google-Fotos-Export oder Kamera-Ordner")),
        Triple("✨", dev.flondy.snapchronik.i18n.loc("Wieder erleben", "Relive it"), dev.flondy.snapchronik.i18n.loc("Chronik, „An diesem Tag“, Karte, Diashow und ein Datum-Prüfer für falsch einsortierte Bilder.", "Timeline, on this day, map, slideshow and a date checker for wrong dates.")),
        Triple("🔒", tr("Privater Bereich"), tr("Oben auf „🔒 Privat“ tippen. Hinein kommen Bilder, wenn du sie lange drückst und „Privat“ wählst. Sie verschwinden dann aus Fotos und allen Ansichten, bleiben aber unverändert in deiner Galerie.")),
    )
    val inf = rememberInfiniteTransition(label = "o"); val y by inf.animateFloat(0f, if (Motion.reduced) 0f else -10f, infiniteRepeatable(tween(1500), RepeatMode.Reverse), label = "y")
    Box(Modifier.fillMaxSize().background(Color(0x99000000)).clickable(enabled = false) {}, contentAlignment = Alignment.Center) {
        Column(Modifier.barsPadding(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal).widthIn(max = 460.dp).padding(20.dp).clip(RoundedCornerShape(20.dp)).background(p.panel).verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val (ic, h, t) = steps[k]
            Text(ic, fontSize = 64.sp, modifier = Modifier.graphicsLayer { translationY = y })
            Text(h, color = p.fg, fontSize = 22.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(t, color = p.muted, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 10.dp))
            Row(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { steps.indices.forEach { i -> Box(Modifier.height(8.dp).width(if (i == k) 22.dp else 8.dp).clip(RoundedCornerShape(4.dp)).background(if (i == k) p.acc else p.line)) } }
            if (k < steps.size - 1) Row { Btn("✨ " + tr("Demo ansehen")) { vm.openDemo() }; Btn(tr("Weiter"), primary = true) { k++ } }
            else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Btn(tr("Handy-Galerie"), primary = true) { act.addGallery() }
                Row { Btn(tr("Ordner wählen")) { act.pickFolder() }; Btn("✨ " + tr("Demo ansehen")) { vm.openDemo() } }
            }
        }
    }
}
