package dev.flondy.snapchronik.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.BuildConfig
import dev.flondy.snapchronik.billing.BillingManager
import dev.flondy.snapchronik.billing.BillingState
import dev.flondy.snapchronik.core.Core
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.LocalActions
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel

/** 1.4.0: Einträge „Feedback & Ideen“, „App bewerten“, „App teilen“, „Entwickler unterstützen“, „Über“ (Einstellungen + Seitenleiste). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SupportRows(vm: MainViewModel) {
    val act = LocalActions.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Btn("💬 " + tr("Feedback & Ideen"), modifier = Modifier.testTag("feedback")) { vm.feedbackAsk = true }
        Btn("⭐ " + tr("App bewerten")) { act.rateApp() }
        Btn("📤 " + tr("App teilen")) { act.shareApp() }
        Btn("☕ " + tr("Entwickler unterstützen")) { vm.tipsAsk = true }
        Btn("ℹ️ " + tr("Über Snap Chronik"), modifier = Modifier.testTag("about")) { vm.aboutAsk = true }
    }
    Text(tr("Gefällt dir Snap Chronik? Eine ehrliche Bewertung im Store hilft mir sehr, damit mehr Leute die App finden."), color = LocalPal.current.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
}

/** Arten für den Betreff „[App Version] Art“. */
val FEEDBACK_KINDS = listOf("Verbesserungsvorschlag", "Fehler", "Lob", "Frage")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FeedbackDialog(vm: MainViewModel) {
    val p = LocalPal.current; val act = LocalActions.current
    var kind by remember { mutableStateOf(FEEDBACK_KINDS[0]) }
    var text by remember { mutableStateOf("") }
    var mail by remember { mutableStateOf("") }
    var device by remember { mutableStateOf(true) }
    val colors = OutlinedTextFieldDefaults.colors(focusedTextColor = p.fg, unfocusedTextColor = p.fg, focusedBorderColor = p.acc, unfocusedBorderColor = p.line, cursorColor = p.acc, focusedLabelColor = p.acc, unfocusedLabelColor = p.muted)
    AlertDialog(onDismissRequest = { vm.feedbackAsk = false }, containerColor = p.panel, modifier = Modifier.testTag("feedback_dialog"),
        title = { Text("💬 " + tr("Feedback & Ideen"), color = p.fg) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(tr("Verbesserungsvorschläge, Fehler oder Fragen? Schreib mir – die Nachricht geht per E-Mail an {0}.", Core.FEEDBACK_MAIL), color = p.muted, fontSize = 13.sp)
                FlowRow(Modifier.padding(vertical = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    FEEDBACK_KINDS.forEach { k -> dev.flondy.snapchronik.ui.Chip(tr(k), kind == k) { kind = k } }
                }
                OutlinedTextField(text, { text = it }, label = { Text(tr("Deine Nachricht")) }, colors = colors, modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp))
                OutlinedTextField(mail, { mail = it }, label = { Text(tr("E-Mail für eine Antwort (optional)")) }, singleLine = true, colors = colors, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp).clickable { device = !device }) {
                    Checkbox(device, { device = it }, colors = CheckboxDefaults.colors(checkedColor = p.acc, checkmarkColor = p.onAcc))
                    Text(tr("Geräte-Infos anhängen (App-Version, Android-Version, Gerät – keine persönlichen Daten)"), color = p.fg, fontSize = 13.sp)
                }
            }
        },
        confirmButton = { TextButton({
            val (sub, body) = Core.feedbackMail("Snap Chronik", BuildConfig.VERSION_NAME, tr(kind), text, mail, if (device) deviceInfo() else null)
            act.sendMail(sub, body); vm.feedbackAsk = false
        }, enabled = text.isNotBlank()) { Text(tr("Senden"), color = if (text.isNotBlank()) p.acc else p.muted) } },
        dismissButton = { TextButton({ vm.feedbackAsk = false }) { Text(tr("Abbrechen"), color = p.muted) } })
}

fun deviceInfo() = "Snap Chronik ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${Build.MANUFACTURER} ${Build.MODEL}"

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AboutDialog(vm: MainViewModel) {
    val p = LocalPal.current; val act = LocalActions.current
    AlertDialog(onDismissRequest = { vm.aboutAsk = false }, containerColor = p.panel, modifier = Modifier.testTag("about_dialog"),
        title = { Text("Snap Chronik ${BuildConfig.VERSION_NAME}", color = p.fg) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(tr("Deine Fotos und Snaps als Chronik – lokal, ohne Cloud, ohne Konto."), color = p.muted, fontSize = 13.sp)
                Spacer(Modifier.height(12.dp))
                MoreAppsBanner(vm, Modifier.padding(bottom = 12.dp)) { vm.aboutAsk = false; vm.moreAppsOpen = true }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    // Android: keine PayPal-/Patreon-/Wix-Links (Google erlaubt nur die eigene Bezahlung) – dafür der Danke-Kaffee
                    Core.ABOUT_LINKS.forEach { (n, u) -> dev.flondy.snapchronik.ui.Chip(tr(n), false) { act.openUri(u) } }
                }
                Spacer(Modifier.height(14.dp))
                Text("© 2019–2026 Flondy Dev. · ${Core.FEEDBACK_MAIL}", color = p.muted, fontSize = 12.sp, modifier = Modifier.clickable { vm.aboutAsk = false; vm.feedbackAsk = true })
            }
        },
        confirmButton = { TextButton({ vm.aboutAsk = false }) { Text(tr("Schließen"), color = p.acc) } })
}

/** „Entwickler unterstützen“ – Danke-Kaffee, verbrauchbar, schaltet nichts frei. Preise kommen aus Google Play. */
@Composable
fun TipsSection(vm: MainViewModel, bs: BillingState) {
    val p = LocalPal.current; val act = LocalActions.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(p.panel).border(1.dp, p.line, RoundedCornerShape(18.dp)).padding(16.dp).testTag("tips")) {
        Text("☕ " + tr("Entwickler unterstützen"), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        Text(tr("Snap Chronik wird von einer Person entwickelt. Wenn dir die App gefällt, kannst du mir einen Kaffee ausgeben – es wird nichts freigeschaltet, es ist einfach ein Danke."), color = p.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(Triple(BillingManager.TIPS[0], "☕", "Kleiner Kaffee"), Triple(BillingManager.TIPS[1], "🍰", "Kaffee und Kuchen"), Triple(BillingManager.TIPS[2], "🎁", "Großes Dankeschön")).forEach { (id, ic, name) ->
                val price = bs.prices[id]
                Column(Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(p.panel2).clickable(enabled = price != null) { act.buy(id) }.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(ic, fontSize = 26.sp); Text(tr(name), color = p.fg, fontSize = 12.sp, maxLines = 2)
                    Text(price ?: "–", color = p.acc, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                }
            }
        }
        if (bs.prices[BillingManager.TIPS[0]] == null) Text(tr("Preise werden von Google Play geladen …"), color = p.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
    }
}

@Composable
fun TipsDialog(vm: MainViewModel, bs: BillingState) {
    val p = LocalPal.current
    AlertDialog(onDismissRequest = { vm.tipsAsk = false }, containerColor = p.bg, text = { TipsSection(vm, bs) },
        confirmButton = { TextButton({ vm.tipsAsk = false }) { Text(tr("Schließen"), color = p.acc) } })
}

@Composable private fun Spacer8() = Spacer(Modifier.width(8.dp))
