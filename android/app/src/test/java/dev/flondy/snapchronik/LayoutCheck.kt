package dev.flondy.snapchronik

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.flondy.snapchronik.billing.BillingState
import dev.flondy.snapchronik.core.Entitlements
import dev.flondy.snapchronik.i18n.I18n
import dev.flondy.snapchronik.ui.Actions
import dev.flondy.snapchronik.ui.App
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.Motion
import dev.flondy.snapchronik.ui.View
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Layout-Check: jeder Bildschirm mit simulierten Systemleisten (Status oben, Navigation unten/seitlich).
 * Kein Text und kein antippbares Element darf unter einer Leiste liegen (Treffer ≥ 2×2 dp = Fundstelle).
 * Die Leisten werden als echte Fenster-Insets an die App gegeben – so wie auf dem Gerät mit enableEdgeToEdge().
 * Ergebnis: build/layoutcheck/<gerät>.md + markierte Screenshots. Läuft vor jedem Release-Build (Gradle: layoutCheck).
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class LayoutCheckBase(private val device: String, private val l: Int, private val t: Int, private val r: Int, private val b: Int) {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val out = File("build/layoutcheck").apply { mkdirs() }

    data class Hit(val screen: String, val what: String, val zone: String, val rect: Rect)

    private fun applyBars() = rule.runOnUiThread {
        val a = rule.activity; WindowCompat.setDecorFitsSystemWindows(a.window, false)
        val d = a.resources.displayMetrics.density
        val ins = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, (t * d).toInt(), 0, 0))
            .setInsets(WindowInsetsCompat.Type.navigationBars(), Insets.of((l * d).toInt(), 0, (r * d).toInt(), (b * d).toInt()))
            .setVisible(WindowInsetsCompat.Type.statusBars(), true).setVisible(WindowInsetsCompat.Type.navigationBars(), true).build()
        val content = a.findViewById<android.view.ViewGroup>(android.R.id.content)
        for (i in 0 until content.childCount) ViewCompat.dispatchApplyWindowInsets(content.getChildAt(i), ins)
    }

    private fun settle() { repeat(8) { Thread.sleep(120); rule.waitForIdle() } }

    private fun check(screen: String, hits: MutableList<Hit>) {
        applyBars(); settle(); applyBars(); settle()
        val d = rule.activity.resources.displayMetrics.density
        val roots = rule.onAllNodes(isRoot(), useUnmergedTree = true).fetchSemanticsNodes()
        val root = roots.first(); val w = root.size.width.toFloat(); val h = root.size.height.toFloat()
        val zones = listOfNotNull(
            if (t > 0) "Statusleiste oben" to Rect(0f, 0f, w, t * d) else null,
            if (b > 0) "Navigationsleiste unten" to Rect(0f, h - b * d, w, h) else null,
            if (l > 0) "Navigationsleiste links" to Rect(0f, 0f, l * d, h) else null,
            if (r > 0) "Navigationsleiste rechts" to Rect(w - r * d, 0f, w, h) else null)
        val found = mutableListOf<Hit>()
        fun walk(n: SemanticsNode) {
            val c = n.config
            val text = c.getOrNull(SemanticsProperties.Text)?.joinToString { it.text } ?: c.getOrNull(SemanticsProperties.EditableText)?.text
            // Deaktivierte Klickflächen (z. B. Blatt-Hintergrund, der nur Klicks abfängt) zählen nicht als Knopf
            val click = c.getOrNull(SemanticsActions.OnClick) != null && c.getOrNull(SemanticsProperties.Disabled) == null
            if ((!text.isNullOrBlank() || click) && c.getOrNull(SemanticsProperties.InvisibleToUser) == null) {
                val bx = n.boundsInRoot
                // Vollflächige Hintergründe zum Schließen (Scrim ohne Text) sind keine Fundstelle
                val scrim = text.isNullOrBlank() && bx.width >= w * 0.9f && bx.height >= h * 0.8f
                if (!scrim && bx.width > 0 && bx.height > 0) for ((zn, z) in zones) { val i = bx.intersect(z); if (i.width >= 2 * d && i.height >= 2 * d) found += Hit(screen, text?.take(40) ?: (c.getOrNull(SemanticsProperties.ContentDescription)?.firstOrNull() ?: "Knopf"), zn, bx) }
            }
            n.children.forEach { walk(it) }
        }
        walk(root)
        hits += found.distinctBy { it.what + it.zone + it.rect.top.toInt() }
        // Screenshot: Leisten rot schraffiert, Fundstellen rot umrandet
        rule.runOnUiThread {
            val v = rule.activity.window.decorView; val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); val cv = Canvas(bmp); v.draw(cv)
            val hatch = Paint().apply { color = 0x66FF0000; strokeWidth = 2f }
            for ((_, z) in zones) { cv.drawRect(RectF(z.left, z.top, z.right, z.bottom), Paint().apply { color = 0x33FF0000 }); cv.save(); cv.clipRect(RectF(z.left, z.top, z.right, z.bottom)); var x = z.left - z.height; while (x < z.right + z.height) { cv.drawLine(x, z.bottom, x + z.height, z.top, hatch); x += 14f }; cv.restore() }
            val red = Paint().apply { color = 0xFFFF0000.toInt(); style = Paint.Style.STROKE; strokeWidth = 4f }
            for (f in found) cv.drawRect(RectF(f.rect.left, f.rect.top, f.rect.right, f.rect.bottom), red)
            File(out, "${device}_$screen.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 90, it) }
        }
    }

    @Test fun layout() {
        I18n.lang = "de"; Motion.reduced = true
        val vm = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        vm.onboarding = false; vm.langAsk = false
        val bs = BillingState(available = true, prices = mapOf("monatlich" to "1,99 €", "jaehrlich" to "9,99 €", "premium_unlock" to "14,99 €"))
        rule.setContent { App(vm, bs, Actions()) }
        val hits = mutableListOf<Hit>(); val screens = mutableListOf<String>()
        fun s(name: String, set: () -> Unit) { rule.runOnIdle(set); screens += name; check(name, hits) }
        s("einfuehrung") { vm.onboarding = true }
        rule.runOnIdle { vm.openDemo() }
        for (v in listOf(View.FEED, View.CAL, View.BACK, View.CHRON, View.MAP, View.ALBUMS, View.CHECK, View.STATS, View.SOCIAL, View.SHOP, View.SETTINGS, View.MORE)) s(v.name.lowercase()) { vm.view = v }
        s("favoriten_leer") { vm.view = View.FAVS }
        s("favoriten") { vm.index!!.items.filterIndexed { i, _ -> i % 9 == 0 }.take(14).forEach { vm.toggleFav(it) }; vm.view = View.FAVS }
        s("social_personen_premium") { vm.ownedChanged(setOf(Entitlements.PREMIUM_UNLOCK)); vm.view = View.SOCIAL }
        s("grossansicht") { vm.view = View.FEED; vm.viewer = vm.list to 3 }
        s("grossansicht_video") { vm.viewer = vm.list.filter { it.video }.let { it to 0 } }
        s("grossansicht_info") { vm.viewerInfo = true; vm.viewer = vm.list to 2 }
        s("jahresrueckblick") { vm.viewerInfo = false; vm.viewer = null; vm.wrappedYear = vm.index!!.items.first().day.take(4) }
        s("kalender_tag") { vm.wrappedYear = null; vm.calendarJump(vm.index!!.items.first().day) }
        s("skin_vorschau") { vm.ownedChanged(emptySet()); vm.chooseSkin("aurora"); vm.view = View.FEED }
        rule.runOnIdle { vm.stopPreview() }
        // 1.4.0: Sprach-Auswahl, Snap-Feed und die längsten Bildschirme in allen 8 Sprachen
        s("seitenleiste") { vm.drawerOpen = true }
        rule.runOnIdle { vm.drawerOpen = false }
        s("sprache_land") { vm.langAsk = true }
        rule.runOnIdle { vm.langAsk = false }
        s("snap_feed") { vm.openReels() }
        rule.runOnIdle { vm.reels = null }
        // 1.4.4: privater Bereich und Mehr Apps von Flondy Dev.
        s("privater_bereich") { vm.privateHide(vm.list.take(4)); vm.privateOpen = true }
        rule.runOnIdle { vm.privateOpen = false }
        s("mehr_apps") { vm.moreAppsOpen = true }
        rule.runOnIdle { vm.moreAppsOpen = false }
        // 1.5.0: Teilen-Quest, Teilen-Ansicht, Was kann Snap Chronik?, Speicherplatz, Teilen-Hinweis
        s("teilen") { vm.openShare() }
        rule.runOnIdle { vm.shareOpen = false }
        s("belohnungen") { vm.questOpen = true }
        rule.runOnIdle { vm.questOpen = false }
        s("funktionen") { vm.guideOpen = true }
        rule.runOnIdle { vm.guideOpen = false }
        s("speicherplatz") { vm.storageOpen = true }
        rule.runOnIdle { vm.storageOpen = false }
        s("teilen_hinweis") { vm.shareHint = true }
        rule.runOnIdle { vm.shareHint = false }
        // 1.6.0: Papierkorb und Sicherheitsabfrage
        s("papierkorb") { vm.moveToTrash(vm.list.take(6)); vm.openTrash() }
        s("papierkorb_leeren") { vm.trashAsk = "all" }
        rule.runOnIdle { vm.trashAsk = null; vm.trashOpen = false; vm.restoreAllTrash() }
        for (lg in listOf("en", "es", "fr", "it", "nl", "pl", "pt")) {
            s("${lg}_fotos") { vm.setLanguage(lg); vm.view = View.FEED }
            s("${lg}_einstellungen") { vm.view = View.SETTINGS }
            s("${lg}_shop") { vm.view = View.SHOP }
            s("${lg}_social") { vm.view = View.SOCIAL }
            s("${lg}_mehr_apps") { vm.moreAppsOpen = true }
            rule.runOnIdle { vm.moreAppsOpen = false }
            if (lg == "pl" || lg == "fr") {
                s("${lg}_belohnungen") { vm.questOpen = true }
                rule.runOnIdle { vm.questOpen = false }
                s("${lg}_funktionen") { vm.guideOpen = true }
                rule.runOnIdle { vm.guideOpen = false }
            }
        }
        rule.runOnIdle { vm.setLanguage("de") }
        // Bericht
        val sb = StringBuilder("## $device (Leisten L/O/R/U: $l/$t/$r/$b dp)\n\n| Bildschirm | Ergebnis |\n|---|---|\n")
        for (n in screens) { val f = hits.filter { it.screen == n }; sb.append("| $n | ${if (f.isEmpty()) "✅" else "❌ " + f.joinToString("; ") { "„${it.what}“ unter ${it.zone}" }} |\n") }
        sb.append("\n**Fundstellen: ${hits.size}**\n\n")
        File(out, "$device.md").writeText(sb.toString())
        assertEquals("Fundstellen auf $device: " + hits.joinToString { "${it.screen}: ${it.what} (${it.zone})" }, 0, hits.size)
    }
}

@Config(sdk = [35], qualifiers = "w412dp-h915dp-port-xxhdpi") class LayoutCheck1HandyHoch3Tasten : LayoutCheckBase("1_handy_hoch_3tasten", 0, 24, 0, 48)
@Config(sdk = [35], qualifiers = "w412dp-h915dp-port-xxhdpi") class LayoutCheck2HandyHochGesten : LayoutCheckBase("2_handy_hoch_gesten", 0, 24, 0, 16)
@Config(sdk = [35], qualifiers = "w915dp-h412dp-land-xxhdpi") class LayoutCheck3HandyQuer : LayoutCheckBase("3_handy_quer", 0, 24, 48, 0)
@Config(sdk = [35], qualifiers = "w800dp-h1280dp-port-xhdpi") class LayoutCheck4TabletHoch : LayoutCheckBase("4_tablet_hoch", 0, 24, 0, 48)
@Config(sdk = [35], qualifiers = "w1280dp-h800dp-land-xhdpi") class LayoutCheck5TabletQuer : LayoutCheckBase("5_tablet_quer", 0, 24, 0, 48)
@Config(sdk = [35], qualifiers = "w960dp-h600dp-land-mdpi") class LayoutCheck6KleinesTabletQuer : LayoutCheckBase("6_kleines_tablet_quer", 0, 24, 0, 48)
@Config(sdk = [35], qualifiers = "w1280dp-h800dp-land-xhdpi") class LayoutCheck7TabletGestenQuer : LayoutCheckBase("7_tablet_gesten_quer", 0, 24, 0, 20)
