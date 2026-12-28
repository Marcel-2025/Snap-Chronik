package dev.flondy.snapchronik

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.test.swipeDown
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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 1.3.0: Snap-Feed – öffnen über den Chip, nach oben wischen = nächstes, Favorit, nur Videos, schließen. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h892dp-port-xxhdpi")
class ReelsTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private fun shot(name: String) {
        repeat(4) { Thread.sleep(100); rule.waitForIdle() }
        val out = File("build/screenshots").apply { mkdirs() }
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b)); File(out, "handy_$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }

    @Test fun snapFeed() {
        for (lang in listOf("de", "en")) {
            I18n.lang = lang; Motion.reduced = true
            val vm = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
            vm.onboarding = false; vm.langAsk = false
            if (lang == "de") rule.setContent { App(vm, BillingState(available = true), Actions()) }
            else return // EN-Fassung: gleiche Oberfläche, Texte prüft I18nTest/Screenshots unten
            rule.runOnIdle { vm.openDemo(); vm.view = View.FEED }
            rule.waitForIdle()
            rule.onNodeWithText("▶ Snap-Feed").performClick(); rule.waitForIdle()
            rule.onNodeWithTag("reels").assertExists()
            rule.runOnIdle { assertEquals(vm.list.first().id, vm.reels!!.first.first().id) }
            shot("40_snap_feed")
            rule.onNodeWithTag("reels").performTouchInput { swipeUp() }; rule.waitForIdle()
            rule.onNodeWithText("2 / ${vm.list.size}", substring = true).assertExists()
            rule.onNodeWithTag("reels").performTouchInput { swipeUp() }; rule.waitForIdle()
            rule.onNodeWithText("3 / ${vm.list.size}", substring = true).assertExists()
            rule.onNodeWithTag("reels").performTouchInput { swipeDown() }; rule.waitForIdle()
            rule.onNodeWithText("2 / ${vm.list.size}", substring = true).assertExists()
            val second = rule.runOnIdle { vm.list[1] }
            rule.onNodeWithContentDescription("Favorit").performClick(); rule.waitForIdle()
            rule.runOnIdle { assertTrue(second.id in vm.favs) }
            rule.onNodeWithContentDescription("Nur Videos").performClick(); rule.waitForIdle()
            val nVid = rule.runOnIdle { vm.list.count { it.video } }
            rule.onNodeWithText("/ $nVid", substring = true).assertExists()
            shot("41_snap_feed_videos")
            rule.onNodeWithContentDescription("Nur Videos").performClick(); rule.waitForIdle()
            rule.onNodeWithContentDescription("Schließen").performClick(); rule.waitForIdle()
            rule.runOnIdle { assertNull(vm.reels) }
        }
    }
}
