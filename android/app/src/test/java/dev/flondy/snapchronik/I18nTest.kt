package dev.flondy.snapchronik

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.flondy.snapchronik.billing.BillingState
import dev.flondy.snapchronik.i18n.DateFormats
import dev.flondy.snapchronik.i18n.I18n
import dev.flondy.snapchronik.i18n.enKeys
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.Actions
import dev.flondy.snapchronik.ui.App
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.Motion
import dev.flondy.snapchronik.ui.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 1.4.0: 8 Sprachen – jede Tabelle vollständig, Sprach-/Land-Auswahl beim ersten Start, Datumsformate. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h892dp-port-xxhdpi")
class I18nTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private fun shot(name: String) {
        repeat(4) { Thread.sleep(100); rule.waitForIdle() }
        val out = File("build/screenshots").apply { mkdirs() }
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b)); File(out, "handy_$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }

    @Test fun tabellenVollstaendig() {
        val keys = enKeys().filter { (k, v) -> k != v }.keys
        for (l in listOf("es", "fr", "it", "nl", "pl", "pt")) {
            val t = I18n.table(l)
            val fehlt = keys.filter { it !in t }
            assertTrue("$l: fehlt ${fehlt.take(5)}", fehlt.isEmpty())
            for (k in keys) assertEquals("$l Platzhalter bei $k", Regex("\\{\\d}").findAll(k).map { it.value }.sorted().toList(), Regex("\\{\\d}").findAll(t[k]!!).map { it.value }.sorted().toList())
        }
        I18n.lang = "fr"; assertEquals("Paramètres", tr("Einstellungen")); assertEquals("3 éléments", tr("{0} Elemente", 3))
        I18n.lang = "pl"; assertEquals("Ustawienia", tr("Einstellungen"))
        I18n.lang = "en"; assertEquals("Settings", tr("Einstellungen"))
        I18n.lang = "de"; assertEquals("Einstellungen", tr("Einstellungen"))
    }

    @Test fun datumsformate() {
        I18n.lang = "es"; I18n.country = "ES"; assertEquals("domingo, 14 de julio de 2024", DateFormats.day("2024-07-14", "es"))
        I18n.lang = "fr"; I18n.country = "FR"; assertEquals("dimanche 14 juillet 2024", DateFormats.day("2024-07-14", "fr"))
        I18n.lang = "pl"; I18n.country = "PL"; assertEquals("niedziela, 14 lipca 2024", DateFormats.day("2024-07-14", "pl"))
        I18n.lang = "en"; I18n.country = "GB"; assertEquals("Sunday, 14 July 2024", DateFormats.day("2024-07-14", "en"))
        I18n.country = "US"; assertEquals("Sunday, July 14, 2024", DateFormats.day("2024-07-14", "en"))
        I18n.lang = "it"; I18n.country = "IT"; assertEquals(7, DateFormats.weekdaysShort().size); assertEquals("Lun", DateFormats.weekdaysShort()[0])
        I18n.lang = "de"; I18n.country = "DE"
    }

    @Test fun auswahlBeimErstenStart() {
        I18n.lang = "de"; I18n.country = "DE"; Motion.reduced = true
        val vm = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        vm.onboarding = false
        rule.runOnIdle { } // VM bereit
        assertTrue("Auswahl muss beim ersten Start erscheinen", vm.langAsk)
        rule.setContent { App(vm, BillingState(available = true), Actions()) }
        rule.onNodeWithTag("language_picker").assertExists()
        rule.onNode(androidx.compose.ui.test.hasText("Sprache & Land") and androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag("language_picker")), useUnmergedTree = true).assertExists()
        shot("50_sprache_land_de")
        rule.onNodeWithTag("lang_fr").performClick(); rule.waitForIdle()
        rule.onNode(androidx.compose.ui.test.hasText("Langue et pays") and androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag("language_picker")), useUnmergedTree = true).assertExists()
        rule.onNodeWithText("🇫🇷  France  ▾", useUnmergedTree = true).assertExists()
        shot("51_sprache_land_fr")
        rule.onNodeWithTag("lang_ok").performClick(); rule.waitForIdle()
        rule.runOnIdle { assertEquals("fr", vm.lang); assertEquals("FR", vm.country); assertTrue(!vm.langAsk) }
        rule.runOnIdle { vm.openDemo(); vm.view = View.FEED }; shot("52_fotos_fr")
        for (l in listOf("es", "it", "nl", "pl", "pt", "en")) { rule.runOnIdle { vm.setLanguage(l); vm.view = View.SETTINGS }; shot("53_einstellungen_$l") }
        rule.runOnIdle { vm.chooseLangCountry("de", "DE") }
    }
}
