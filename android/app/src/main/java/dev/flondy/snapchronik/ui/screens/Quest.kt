package dev.flondy.snapchronik.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.flondy.snapchronik.core.Quest
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.LocalActions
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.Motion
import dev.flondy.snapchronik.ui.appInsets
import kotlinx.coroutines.delay

/** Restzeit „2 T 5 Std.“ / „3 Std. 12 Min.“ */
fun leftText(ms: Long): String {
    val m = ms / 60_000; val h = m / 60; val d = h / 24
    return if (d > 0) tr("{0} T {1} Std.", d, h % 24) else tr("{0} Std. {1} Min.", h, m % 60)
}

/** 1.5.0 (§13): Seite „Teilen & Belohnungen“ – Rang, XP, Serie, Premium-Testzeit, Erfolge, Belohnungen, Freunde einladen. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuestScreen(vm: MainViewModel) {
    val p = LocalPal.current; val act = LocalActions.current
    BackHandler { vm.questOpen = false }
    vm.questTick; val q = vm.quest; val now = System.currentTimeMillis()
    LaunchedEffect(Unit) { while (true) { delay(30_000); vm.refreshQuest() } }
    val rank = Quest.rankIndex(q.xp); val rk = Quest.RANKS[rank]
    Box(Modifier.fillMaxSize().background(p.bg).testTag("quest")) {
        Column(Modifier.align(Alignment.TopCenter).widthIn(max = 820.dp).fillMaxWidth().windowInsetsPadding(appInsets()).verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🏆 " + tr("Teilen & Belohnungen"), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 22.sp, modifier = Modifier.weight(1f))
                Text("✕", color = p.muted, fontSize = 22.sp, modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable { vm.questOpen = false }.padding(10.dp).testTag("quest_close"))
            }
            Text(tr("Teile Snap Chronik mit Freunden und sammle XP, Erfolge und Belohnungen. Teilen ist freiwillig, die App funktioniert auch ohne."), color = p.muted, fontSize = 13.sp)
            // Rang-Karte
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.panel).border(1.dp, p.acc, RoundedCornerShape(20.dp)).padding(18.dp).testTag("quest_rank")) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(rk.second, fontSize = 44.sp); Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr(rk.first), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                        Text("${q.xp} XP" + if (rank < Quest.RANKS.lastIndex) " · " + tr("noch {0} XP bis {1}", Quest.RANKS[rank + 1].third - q.xp, tr(Quest.RANKS[rank + 1].first)) else "", color = p.muted, fontSize = 13.sp)
                    }
                }
                val prog by animateFloatAsState(Quest.progress(q.xp), tween(if (Motion.reduced) 0 else 600), label = "xp")
                LinearProgressIndicator(progress = { prog }, color = p.acc, trackColor = p.line, modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(10.dp).clip(RoundedCornerShape(5.dp)))
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text("🔥 " + tr("Serie: {0} Tage", q.streak), color = p.fg, fontSize = 13.sp)
                    Text("📤 " + tr("{0}× geteilt", q.shares), color = p.fg, fontSize = 13.sp)
                    Text("📅 " + tr("Heute {0}/{1}", if (q.day == Quest.dayOf(now)) q.dayCount else 0, Quest.MAX_PER_DAY), color = p.fg, fontSize = 13.sp)
                }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Quest.RANKS.forEachIndexed { i, r -> Text(r.second, fontSize = 20.sp, modifier = Modifier.alpha(if (i <= rank) 1f else 0.3f)) }
                }
            }
            // Premium-Testzeit
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.panel).padding(16.dp).testTag("quest_trial")) {
                Text("👑 " + tr("Premium-Testzeit"), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (Quest.trialActive(q, now)) Text(tr("Premium ist aktiv, noch {0}.", leftText(Quest.trialLeft(q, now))), color = p.acc, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 4.dp).testTag("quest_countdown"))
                else if (q.trialUntil > 0) Text(tr("Deine Testzeit ist abgelaufen. Danke fürs Ausprobieren! Mit Premium bleibt alles freigeschaltet."), color = p.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                Text(tr("Erstes Teilen: 24 Stunden · Rang Botschafter: 3 Tage · Rang Star: 7 Tage. Höchstens 14 Tage pro Jahr, danach läuft sie einfach ab."), color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                if (!Quest.trialActive(q, now) && q.trialUntil > 0 && !vm.ent.premium) TextButton({ vm.questOpen = false; vm.view = dev.flondy.snapchronik.ui.View.SHOP }) { Text(tr("Premium ansehen"), color = p.acc) }
            }
            // Aktionen
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button({ vm.questOpen = false; vm.openShare() }, colors = ButtonDefaults.buttonColors(containerColor = p.acc, contentColor = p.onAcc), modifier = Modifier.testTag("quest_share")) { Text("📤 " + tr("App teilen")) }
                OutlinedButton({
                    val code = vm.inviteCode()
                    act.shareTo("more", tr("Ich lade dich zu Snap Chronik ein: deine Fotos als Zeitreise, lokal und privat. Mit meinem Link bekommst du 3 Tage Premium gratis: {0}", Quest.inviteLink(code)) + if (vm.adTag) " " + tr("#Werbung") else "", emptyList())
                    vm.questAct("invite", "invite")
                }, modifier = Modifier.testTag("quest_invite")) { Text("💌 " + tr("Freunde einladen"), color = p.fg) }
            }
            Text(tr("Mit deinem Einladungslink bekommen Freunde beim ersten Start 3 Tage Premium gratis (Google Play). Es werden keine Kontakte gelesen und nichts automatisch verschickt."), color = p.muted, fontSize = 12.sp)
            // Erfolge
            Text(tr("Erfolge") + " · ${q.ach.size}/${Quest.ACHIEVEMENTS.size}", color = p.fg, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.testTag("quest_achievements")) {
                Quest.ACHIEVEMENTS.forEach { a -> val got = a[0] in q.ach
                    Column(Modifier.width(150.dp).clip(RoundedCornerShape(14.dp)).background(if (got) p.panel2 else p.panel).border(1.dp, if (got) p.acc else p.line, RoundedCornerShape(14.dp)).padding(12.dp).alpha(if (got) 1f else 0.55f)) {
                        Text(if (got) a[1] else "🔒", fontSize = 26.sp)
                        Text(tr(a[2]), color = p.fg, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 2)
                        Text(tr(a[3]), color = p.muted, fontSize = 11.sp, maxLines = 3)
                    }
                }
            }
            // Belohnungen
            Text(tr("Belohnungen"), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Quest.CARD_STYLES.drop(1).forEach { (k, n, r) -> val open = rank >= r
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.panel).clickable(enabled = open) { vm.chooseCardStyle(k) }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (open) "🎨" else "🔒", fontSize = 20.sp); Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(tr("Karten-Stil „{0}“", tr(n)), color = p.fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                            Text(tr("ab Rang {0}", tr(Quest.RANKS[r].first)), color = p.muted, fontSize = 12.sp)
                        }
                        if (vm.cardStyle == k) Text("✓", color = p.acc, fontWeight = FontWeight.Bold)
                    }
                }
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.panel).padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(rk.second, fontSize = 20.sp); Spacer(Modifier.width(10.dp))
                    Text(tr("Rang-Abzeichen auf deinen Teilen-Karten (ab Rang Unterstützer)"), color = p.fg, fontSize = 14.sp)
                }
            }
            Text(tr("Regeln: höchstens 5 gezählte Teilen-Aktionen pro Tag. Teilen 20 XP, Story oder Status 30 XP, Einladung 25 XP, Teilen-Karte 10 XP, Serie +10 XP pro Tag. Es gibt nie Belohnungen für Bewertungen, Likes oder Follows. Beim belohnten Teilen steht #Werbung im Text."), color = p.muted, fontSize = 11.sp)
            Spacer(Modifier.height(20.dp))
        }
    }
}

/** Teilen-Hinweis nach einem Erfolgsmoment (höchstens 1× pro Tag, abschaltbar in den Einstellungen). */
@Composable
fun ShareHintCard(vm: MainViewModel) {
    if (!vm.shareHint) return
    val p = LocalPal.current
    Box(Modifier.fillMaxSize().windowInsetsPadding(appInsets()).padding(16.dp), contentAlignment = Alignment.BottomCenter) {
        Column(Modifier.widthIn(max = 480.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(p.panel).border(1.dp, p.acc, RoundedCornerShape(20.dp)).padding(16.dp).testTag("share_hint")) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🎉", fontSize = 30.sp); Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(tr("Stark! Teil deinen Erfolg"), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(tr("Zeig Freunden Snap Chronik und sammle XP. Für das erste Teilen gibt es 24 Stunden Premium."), color = p.muted, fontSize = 12.sp)
                }
                Text("✕", color = p.muted, fontSize = 18.sp, modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable { vm.shareHintClosed(false) }.padding(8.dp).testTag("share_hint_close"))
            }
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ vm.shareHintClosed(true); vm.openShare() }, colors = ButtonDefaults.buttonColors(containerColor = p.acc, contentColor = p.onAcc), modifier = Modifier.testTag("share_hint_go")) { Text("📤 " + tr("Teilen")) }
                TextButton({ vm.shareHintClosed(true); vm.questOpen = true }) { Text("🏆 " + tr("Belohnungen"), color = p.acc) }
            }
        }
    }
}

/** Eingeladen über einen Einladungslink (Play Install Referrer) – einmalig 3 Tage Premium. */
@Composable
fun WelcomeDialog(vm: MainViewModel) {
    if (!vm.welcomeAsk) return
    val p = LocalPal.current
    AlertDialog(onDismissRequest = { vm.welcomeAsk = false }, containerColor = p.panel, modifier = Modifier.testTag("welcome_ref"),
        title = { Text("🎁 " + tr("Willkommen! Du wurdest eingeladen"), color = p.fg) },
        text = { Text(tr("Als Dankeschön bekommst du 3 Tage Premium gratis. Die Testzeit läuft danach einfach ab, es entstehen keine Kosten."), color = p.muted) },
        confirmButton = { TextButton({ vm.welcomeAsk = false }) { Text(tr("Los geht's"), color = p.acc) } })
}
