package dev.flondy.snapchronik

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.app.Application
import dev.flondy.snapchronik.billing.BillingState
import dev.flondy.snapchronik.core.Entitlements
import dev.flondy.snapchronik.i18n.I18n
import dev.flondy.snapchronik.ui.Actions
import dev.flondy.snapchronik.ui.App
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.Motion
import dev.flondy.snapchronik.ui.View
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Klick-Durchlauf ohne Emulator: jede Ansicht mit der Demo-Bibliothek als PNG (app/build/screenshots). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35])
abstract class ScreenshotBase(private val tag: String) {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val out = File("build/screenshots").apply { mkdirs() }
    private val bs = BillingState(available = true, prices = mapOf("monatlich" to "1,99 €", "jaehrlich" to "9,99 €", "premium_unlock" to "14,99 €", "pack_retro" to "1,99 €", "pack_neon" to "1,99 €", "pack_natur" to "1,99 €", "pack_alle" to "3,99 €"), trialYearly = true)

    private fun shot(name: String) { repeat(6) { Thread.sleep(150); rule.waitForIdle() }; rawShot(name) }
    private fun rawShot(name: String) {
        val view = rule.activity.window.decorView
        val b = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        view.draw(android.graphics.Canvas(b))
        File(out, "${tag}_$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun clickThrough() {
        I18n.lang = "de"; Motion.reduced = true
        val vm = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        vm.onboarding = true; vm.langAsk = false
        rule.setContent { App(vm, bs.copy(owned = vm.owned), Actions()) }
        shot("00_einfuehrung")
        rule.runOnIdle { vm.openDemo() }; shot("01_fotos")
        for ((v, n) in listOf(View.BACK to "02_rueckblick", View.CHRON to "03_chronik", View.MAP to "04_karte", View.ALBUMS to "05_alben", View.CHECK to "06_pruefen", View.STATS to "07_statistik_gratis", View.SHOP to "08_shop", View.SETTINGS to "09_einstellungen", View.MORE to "10_mehr")) { rule.runOnIdle { vm.view = v }; shot(n) }
        rule.runOnIdle { vm.view = View.FEED; vm.viewer = vm.list to 3 }; shot("11_grossansicht")
        rule.runOnIdle { vm.viewer = null; vm.chooseSkin("aurora") }; rule.runOnIdle { vm.view = View.CHRON }; shot("12_skin_vorschau")
        rule.runOnIdle { vm.stopPreview(); vm.ownedChanged(setOf(Entitlements.PREMIUM_UNLOCK)); vm.view = View.STATS }; shot("13_statistik_premium")
        rule.runOnIdle { vm.chooseSkin("neon"); vm.view = View.FEED }; shot("14_skin_neon")
        rule.runOnIdle { vm.chooseSkin("kirschbluete"); vm.view = View.CHRON }; shot("15_skin_kirschbluete")
        rule.runOnIdle { vm.wrappedYear = vm.index!!.items.first().day.take(4) }; Thread.sleep(1500); shot("16_wrapped")
        rule.runOnIdle { vm.wrappedYear = null; vm.chooseSkin("sonne") }
        // 1.1.0
        rule.runOnIdle { vm.calendarJump(vm.index!!.items.first().day) }; shot("17_kalender_damals_heute")
        rule.runOnIdle { vm.viewerInfo = true; vm.viewer = vm.list to 2 }; shot("18_grossansicht_info")
        // Bilderrahmen läuft endlos (Uhr, Bildwechsel) → Testuhr anhalten und gezielt vorspulen
        rule.runOnIdle { vm.viewerInfo = false; vm.viewer = null }
        rule.mainClock.autoAdvance = false
        rule.runOnUiThread { vm.startFrame() }
        repeat(30) { rule.mainClock.advanceTimeByFrame(); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle() }
        rule.mainClock.advanceTimeBy(2000); org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; v.measure(android.view.View.MeasureSpec.makeMeasureSpec(v.width, android.view.View.MeasureSpec.EXACTLY), android.view.View.MeasureSpec.makeMeasureSpec(v.height, android.view.View.MeasureSpec.EXACTLY)); v.layout(0, 0, v.width, v.height) }
        rawShot("19_bilderrahmen")
        rule.runOnUiThread { vm.frameMode = false }; rule.mainClock.advanceTimeBy(500); rule.mainClock.autoAdvance = true
        rule.runOnIdle { vm.ownedChanged(setOf(Entitlements.PREMIUM_UNLOCK, Entitlements.PACK_NATUR)); vm.chooseSkin("herbst"); vm.view = View.CAL }; shot("20_skin_herbst_kalender")
        rule.runOnIdle { vm.chooseSkin("bergsee"); vm.view = View.SETTINGS }; shot("21_einstellungen_bergsee")
        rule.runOnIdle { vm.chooseSkin("amoled"); vm.ownedChanged(emptySet()); vm.view = View.SHOP }; shot("22_shop_amoled")
        rule.runOnIdle { vm.view = View.CAL; vm.calDay = null }; shot("23_kalender_gratis")
        rule.runOnIdle { vm.ownedChanged(emptySet()); vm.chooseSkin("sonne") }
        // 1.2.0
        rule.runOnIdle { vm.view = View.SOCIAL }; shot("24_social_gratis")
        rule.runOnIdle { vm.view = View.FEED }; shot("25_fotos_ganz_monate")
        rule.runOnIdle { vm.myLoc = 47.99 to 9.11; vm.view = View.MAP }; shot("26_karte_pins_standort")
        rule.runOnIdle { vm.ownedChanged(setOf(Entitlements.PREMIUM_UNLOCK)); vm.chooseSkin("insta"); vm.view = View.SOCIAL }; shot("27_social_instagram_premium")
        rule.runOnIdle { vm.chooseSkin("fbhell"); vm.view = View.FEED }; rule.runOnIdle { vm.view = View.SOCIAL }; shot("28_skin_facebook_hell")
        // 1.2.2: ganze Bilder im Fotoformat und eigene Abteilung Favoriten
        rule.runOnIdle { vm.chooseSkin("sonne"); vm.view = View.FEED }; shot("29_ganze_bilder")
        rule.runOnIdle { vm.view = View.FAVS }; shot("30_favoriten_leer")
        rule.runOnIdle { vm.index!!.items.filterIndexed { i, _ -> i % 9 == 0 }.take(14).forEach { vm.toggleFav(it) }; vm.view = View.FAVS }; shot("31_favoriten")
        rule.runOnIdle { vm.ownedChanged(emptySet()); vm.chooseSkin("sonne"); vm.myLoc = null }
        assertTrue(File(out, "${tag}_01_fotos.png").length() > 10_000)
    }
}

@Config(sdk = [35], qualifiers = "w411dp-h891dp-port-xxhdpi")
class PhoneScreenshots : ScreenshotBase("handy")

@Config(sdk = [35], qualifiers = "w891dp-h411dp-land-xxhdpi")
class PhoneLandscapeScreenshots : ScreenshotBase("handy_quer")

@Config(sdk = [35], qualifiers = "w1280dp-h800dp-land-xhdpi")
class TabletScreenshots : ScreenshotBase("tablet")

@Config(sdk = [35], qualifiers = "w800dp-h1280dp-port-xhdpi")
class TabletPortraitScreenshots : ScreenshotBase("tablet_hoch")
