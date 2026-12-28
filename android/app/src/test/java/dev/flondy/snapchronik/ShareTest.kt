package dev.flondy.snapchronik

import android.app.Application
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToLog
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.flondy.snapchronik.billing.BillingState
import dev.flondy.snapchronik.core.Capture
import dev.flondy.snapchronik.core.ShareQr
import dev.flondy.snapchronik.i18n.I18n
import dev.flondy.snapchronik.ui.Actions
import dev.flondy.snapchronik.ui.App
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.Motion
import dev.flondy.snapchronik.ui.Pal
import dev.flondy.snapchronik.ui.View
import dev.flondy.snapchronik.ui.screens.renderShareCard
import dev.flondy.snapchronik.ui.screens.ShareText
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.graphics.asAndroidBitmap
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 1.4.2 (§8/§9): Screenshot, Teilen-Ansicht, eigene Screenshots, Kopfleiste am Handy und am Tablet. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h892dp-port-xxhdpi")
class ShareTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()

    private fun shot(name: String) {
        repeat(4) { Thread.sleep(100); rule.waitForIdle() }
        val out = File("build/screenshots").apply { mkdirs() }
        // Dialoge (Teilen-Ansicht, Meine Screenshots) liegen in einem eigenen Fenster: dann dieses aufnehmen
        val hasDialog = rule.onAllNodes(androidx.compose.ui.test.isDialog()).fetchSemanticsNodes().isNotEmpty()
        rule.runOnUiThread { val d = if (hasDialog) org.robolectric.shadows.ShadowDialog.getLatestDialog() else null
            val v = d?.window?.decorView ?: rule.activity.window.decorView.rootView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b)); File(out, "handy_$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }
    private fun setup(actions: Actions = Actions()): MainViewModel {
        I18n.lang = "de"; Motion.reduced = true
        val vm = MainViewModel(ctx); vm.onboarding = false; vm.langAsk = false
        rule.setContent { App(vm, BillingState(available = true), actions) }
        rule.runOnIdle { vm.openDemo(); vm.view = View.FEED }
        return vm
    }

    @Test fun qrLinksUndVorlagen() {
        for (t in listOf("play", "ms", "flondy")) for (m in listOf("card", "qr")) { val q = ShareQr.matrix(t, m); assertNotNull("$t/$m", q); assertEquals(q!!.size, q[0].size) }
        assertTrue(ShareQr.link("ms", "wa").startsWith("https://apps.microsoft.com/detail/9P41QXND4DGM?utm_source=app_share&utm_medium=wa"))
        assertTrue(ShareQr.link("play", "wa").contains("id=dev.flondy.snap&utm_source=app_share"))
        I18n.lang = "de"; assertEquals(3, ShareText.templates().size); assertTrue(ShareText.text("happy", "play").contains("Ich liebe Snap Chronik"))
        I18n.lang = "pl"; val pl = ShareText.text("short", "play"); I18n.lang = "de"; assertTrue(pl, !pl.startsWith("Schau dir"))
    }

    @Test fun teilenKarteFeedUndStory() {
        val pal = Pal(Color(0xFF0F0F10), Color(0xFF1A1A1C), Color(0xFF242427), Color(0x22FFFFFF), Color.White, Color.Gray, Color(0xFFFFFC00), Color.Black, Color(0xFFFFE066), "", false)
        val shot = ctx.assets.open("share/store_1.jpg").use { android.graphics.BitmapFactory.decodeStream(it) }
        val feed = renderShareCard(ctx, pal, false, shot, "play"); val story = renderShareCard(ctx, pal, true, shot, "ms")
        assertEquals(1080, feed.width); assertEquals(1350, feed.height); assertEquals(1920, story.height)
        val out = File("build/screenshots").apply { mkdirs() }
        File(out, "karte_feed.png").outputStream().use { feed.compress(Bitmap.CompressFormat.PNG, 100, it) }
        File(out, "karte_story.png").outputStream().use { story.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Test fun handyKopfleisteUndTeilenAnsicht() {
        val sent = ArrayList<Pair<String, String>>()
        val vm = setup(Actions(shareTo = { t, txt, _ -> sent += t to txt }))
        rule.waitForIdle()
        // Handy: nur ⋯ oben, keine Einzelknöpfe
        assertTrue(rule.onAllNodesWithTag("tb_shot").fetchSemanticsNodes().isEmpty())
        rule.onNodeWithTag("tb_more").performClick()
        rule.onNodeWithTag("more_share").performClick()
        rule.waitForIdle(); Thread.sleep(300); rule.waitForIdle()
        rule.onNodeWithTag("share_sheet").assertExists()
        rule.runOnIdle { assertTrue(vm.shareOpen) }
        // ohne eigene Screenshots: 3 Store-Bilder vorgewählt
        assertEquals(3, rule.onAllNodesWithTag("share_img").fetchSemanticsNodes().size)
        rule.onNodeWithText("3 gewählt", substring = true).assertExists()
        shot("142_teilen_ansicht")
        rule.onNodeWithTag("share_target_copy").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals("copy", sent.last().first); assertTrue(sent.last().second.contains("utm_medium=copy"))
        rule.onNodeWithTag("share_thanks", useUnmergedTree = true).assertExists()
        rule.runOnIdle { assertEquals(1, vm.quest.shares); assertTrue("first_share" in vm.quest.ach); assertTrue(vm.trialOn && vm.ent.premium) }
        shot("142_teilen_danke")
        rule.onNodeWithTag("share_target_qr").performScrollTo().performClick(); rule.waitForIdle()
        rule.onNodeWithTag("share_qr").assertExists()
    }

    @Test fun eigenerScreenshotWirdVorgewaehlt() {
        Capture.filesOnly = true
        val b = Bitmap.createBitmap(200, 400, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF3366FF.toInt()) }
        val uri = Capture.savePng(ctx, b); assertNotNull(uri)
        val list = Capture.list(ctx); assertTrue(list.isNotEmpty()); assertTrue(list[0].name.matches(Regex("SnapChronik_\\d{4}-\\d\\d-\\d\\d_\\d\\d-\\d\\d-\\d\\d\\.png")))
        val vm = setup()
        rule.runOnIdle { vm.countNewShots(list); assertEquals(1, vm.newShots); vm.shotSaved(uri.toString()) }
        rule.waitForIdle(); rule.onNodeWithTag("shot_hint").assertExists()
        shot("142_screenshot_hinweis")
        rule.runOnIdle { vm.shotHint = null; vm.openShare() }
        rule.waitForIdle(); Thread.sleep(300); rule.waitForIdle()
        assertEquals(4, rule.onAllNodesWithTag("share_img").fetchSemanticsNodes().size)
        rule.onNodeWithText("1 gewählt", substring = true).assertExists()
        rule.runOnIdle { assertEquals(0, vm.newShots); vm.shareOpen = false; vm.shotsOpen = true }
        rule.waitForIdle(); rule.onNodeWithTag("my_shots").assertExists()
        assertEquals(1, rule.onAllNodesWithTag("my_shot").fetchSemanticsNodes().size)
        shot("142_meine_screenshots")
    }

    @Config(qualifiers = "w1280dp-h800dp-land")
    @Test fun tabletKopfleisteMitKnoepfen() {
        val vm = setup(); rule.waitForIdle()
        rule.onNodeWithTag("tb_shot").assertExists(); rule.onNodeWithTag("tb_share").assertExists(); rule.onNodeWithTag("tb_dir").assertExists()
        rule.onNodeWithTag("tb_share").performClick(); rule.waitForIdle()
        rule.runOnIdle { assertTrue(vm.shareOpen) }
    }
}
