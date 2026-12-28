package dev.flondy.snapchronik.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.i18n.I18n
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.barsPadding
import java.util.Locale

/** Name eines Landes in der gewählten Sprache (z. B. „Deutschland“, „Allemagne“). */
fun countryName(cc: String, lang: String = I18n.lang): String = Locale("", cc).getDisplayCountry(Locale.forLanguageTag(lang)).ifEmpty { cc }
private fun flag(cc: String) = if (cc.length == 2) String(Character.toChars(0x1F1E6 + cc[0].code - 'A'.code)) + String(Character.toChars(0x1F1E6 + cc[1].code - 'A'.code)) else ""

/**
 * 1.4.0: Sprache & Land – beim ersten Start (vorausgewählt nach dem Gerät) und aus den Einstellungen.
 * Die Auswahl wirkt sofort, damit man die Oberfläche in der neuen Sprache sieht; „Weiter“ speichert.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LanguagePicker(vm: MainViewModel, onDone: () -> Unit = {}) {
    val p = LocalPal.current
    val startLang = remember { vm.lang }; val startCountry = remember { vm.country }
    var lang by remember { mutableStateOf(vm.lang) }
    var country by remember { mutableStateOf(vm.country) }
    var menu by remember { mutableStateOf(false) }
    BackHandler { I18n.lang = startLang; I18n.country = startCountry; vm.langAsk = false; onDone() }
    // Vorschau in der gewählten Sprache
    I18n.lang = lang; I18n.country = country
    Box(Modifier.fillMaxSize().background(Color(0xB3000000)).clickable(enabled = false) {}.testTag("language_picker"), contentAlignment = Alignment.Center) {
        Column(Modifier.barsPadding(WindowInsetsSides.Vertical + WindowInsetsSides.Horizontal).widthIn(max = 520.dp).padding(18.dp).clip(RoundedCornerShape(20.dp))
            .background(p.panel).verticalScroll(rememberScrollState()).padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🌍", fontSize = 48.sp)
            Text(tr("Sprache & Land"), color = p.fg, fontSize = 21.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
            Text(tr("Vorausgewählt nach deinem Gerät – später in den Einstellungen änderbar."), color = p.muted, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp, bottom = 14.dp))
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                I18n.LANGS.forEach { (code, name) ->
                    val on = code == lang
                    Text(name, color = if (on) p.onAcc else p.fg, fontWeight = if (on) FontWeight.Bold else FontWeight.Normal, fontSize = 15.sp,
                        modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(if (on) p.acc else p.panel2).border(1.dp, if (on) p.acc else p.line, RoundedCornerShape(18.dp))
                            .clickable { if (code != lang) { lang = code; if (I18n.DEFAULT_COUNTRY[startLang] == country || country == startCountry) country = defaultCountryFor(code, startCountry) } }
                            .padding(horizontal = 16.dp, vertical = 10.dp).testTag("lang_$code"))
                }
            }
            Spacer(Modifier.height(16.dp))
            Text(tr("Land"), color = p.muted, fontSize = 13.sp)
            Box {
                Row(Modifier.padding(top = 6.dp).clip(RoundedCornerShape(14.dp)).background(p.panel2).border(1.dp, p.line, RoundedCornerShape(14.dp)).clickable { menu = true }
                    .padding(horizontal = 16.dp, vertical = 10.dp).testTag("country"), verticalAlignment = Alignment.CenterVertically) {
                    Text("${flag(country)}  ${countryName(country, lang)}  ▾", color = p.fg, fontSize = 15.sp)
                }
                DropdownMenu(menu, { menu = false }, containerColor = p.panel) {
                    (listOf(country) + I18n.COUNTRIES).distinct().sortedBy { countryName(it, lang) }.forEach { cc ->
                        DropdownMenuItem(text = { Text("${flag(cc)}  ${countryName(cc, lang)}", color = if (cc == country) p.acc else p.fg) }, onClick = { country = cc; menu = false })
                    }
                }
            }
            Text(tr("Datum und Zahlen: {0}", dev.flondy.snapchronik.i18n.DateFormats.day(java.time.LocalDate.now().toString(), lang)), color = p.muted, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 10.dp))
            Spacer(Modifier.height(18.dp))
            Btn(tr("Weiter"), primary = true, modifier = Modifier.fillMaxWidth().testTag("lang_ok")) { vm.chooseLangCountry(lang, country); onDone() }
        }
    }
}

/** Behält das Geräteland, wenn es zur Sprache passt (z. B. Englisch + GB), sonst das Standardland der Sprache. */
fun defaultCountryFor(lang: String, deviceCountry: String): String {
    val fits = mapOf("de" to setOf("DE", "AT", "CH", "LU", "BE"), "en" to setOf("US", "GB", "IE", "CA", "AU"), "es" to setOf("ES", "MX", "AR", "CO"),
        "fr" to setOf("FR", "BE", "CH", "LU", "CA"), "it" to setOf("IT", "CH"), "nl" to setOf("NL", "BE"), "pl" to setOf("PL"), "pt" to setOf("PT", "BR"))
    return if (deviceCountry in (fits[lang] ?: emptySet())) deviceCountry else I18n.DEFAULT_COUNTRY[lang] ?: "US"
}
