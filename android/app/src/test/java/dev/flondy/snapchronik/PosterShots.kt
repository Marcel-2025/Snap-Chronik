package dev.flondy.snapchronik

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Echte Screenshots (Demo-Bibliothek) für die Werbeplakate, je Sprache (build/postershots). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h892dp-port-xxhdpi")
abstract class PosterShotsBase(private val lang: String) {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val out = File("build/postershots").apply { mkdirs() }

    private fun shot(name: String) {
        repeat(8) { Thread.sleep(150); rule.waitForIdle() }
        val v = rule.activity.window.decorView
        val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
        File(out, "${lang}_$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun shots() {
        I18n.lang = lang; Motion.reduced = true
        val vm = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        vm.onboarding = false; vm.langAsk = false
        val bs = BillingState(available = true, prices = mapOf("monatlich" to "1,99 €", "jaehrlich" to "9,99 €", "premium_unlock" to "14,99 €"))
        rule.setContent { App(vm, bs.copy(owned = vm.owned), Actions()) }
        rule.runOnIdle { vm.openDemo(); vm.chooseSkin("sonne"); vm.view = View.FEED }; shot("fotos")
        rule.runOnIdle { vm.index!!.items.filterIndexed { i, _ -> i % 7 == 0 }.take(16).forEach { vm.toggleFav(it) }; vm.view = View.FAVS }; shot("favoriten")
        rule.runOnIdle { vm.view = View.CAL }; shot("kalender")
        rule.runOnIdle { vm.calendarJump(vm.index!!.items.first().day) }; shot("kalender_tag")
        rule.runOnIdle { vm.calDay = null; vm.view = View.BACK }; shot("rueckblick")
        rule.runOnIdle { vm.view = View.CHRON }; shot("chronik")
        rule.runOnIdle { vm.myLoc = 47.99 to 9.11; vm.view = View.MAP }; shot("karte")
        rule.runOnIdle { vm.view = View.FEED; vm.viewer = vm.list to 2 }; shot("grossansicht")
        rule.runOnIdle { vm.viewer = null; vm.ownedChanged(setOf(Entitlements.PREMIUM_UNLOCK)); vm.view = View.SOCIAL }; shot("social")
        rule.runOnIdle { vm.view = View.STATS }; shot("statistik")
        rule.runOnIdle { vm.wrappedYear = vm.index!!.items.first().day.take(4) }; Thread.sleep(1500); shot("jahresrueckblick")
        rule.runOnIdle { vm.wrappedYear = null; vm.ownedChanged(emptySet()); vm.view = View.SHOP }; shot("shop")
    }
}

class PosterShotsDe : PosterShotsBase("de")
class PosterShotsEn : PosterShotsBase("en")
