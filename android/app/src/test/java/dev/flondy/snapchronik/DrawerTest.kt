package dev.flondy.snapchronik

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.flondy.snapchronik.billing.BillingState
import dev.flondy.snapchronik.i18n.I18n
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

/** 1.4.0: Seitenleiste am Handy – ☰ öffnet alle Bereiche, Tippen wechselt und schließt. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h892dp-port-xxhdpi")
class DrawerTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private fun shot(name: String) {
        repeat(6) { Thread.sleep(100); rule.waitForIdle() }
        val out = File("build/screenshots").apply { mkdirs() }
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b)); File(out, "handy_$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }

    @Test fun seitenleiste() {
        I18n.lang = "de"; Motion.reduced = true
        val vm = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        vm.onboarding = false; vm.langAsk = false
        rule.setContent { App(vm, BillingState(available = true), Actions()) }
        rule.runOnIdle { vm.openDemo(); vm.view = View.FEED }
        rule.onNodeWithTag("menu").performClick(); rule.waitForIdle()
        rule.onNodeWithTag("drawer").assertExists()
        rule.runOnIdle { assertTrue(vm.drawerOpen) }
        shot("60_seitenleiste")
        rule.onNodeWithText("Karte").performClick(); rule.waitForIdle()
        rule.runOnIdle { assertEquals(View.MAP, vm.view); assertTrue(!vm.drawerOpen) }
        rule.onNodeWithTag("menu").performClick(); rule.waitForIdle()
        rule.onNodeWithText("Snap-Feed").performScrollTo().performClick(); rule.waitForIdle()
        rule.runOnIdle { assertTrue(vm.reels != null); vm.reels = null }
        rule.runOnIdle { vm.setLanguage("it"); vm.drawerOpen = true }; shot("61_seitenleiste_it")
        rule.runOnIdle { vm.drawerOpen = false; vm.setLanguage("de") }
    }
}
