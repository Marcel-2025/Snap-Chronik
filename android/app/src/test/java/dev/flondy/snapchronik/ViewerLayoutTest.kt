package dev.flondy.snapchronik

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.flondy.snapchronik.data.MItem
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.SnapTheme
import dev.flondy.snapchronik.ui.screens.ViewerHeader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Worst case: video, stickers, share, volume and all header actions together. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class ViewerLayoutBase(private val profile: String) {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Test fun dateAndControlsFitInBothLanguages() {
        val vm = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        val video = MItem("header-test", "", "video.mp4", true, "2026-11-22 18:30:00", "name", overlay = "overlay.png")
        rule.runOnIdle { vm.chooseMuted(false) }
        rule.setContent { SnapTheme(LocalPal.current) {
            Box(Modifier.fillMaxSize().background(Color.Black)) { ViewerHeader(vm, video, 1, 12345) {} }
        } }
        for (lang in listOf("de", "en")) {
            rule.runOnIdle { vm.setLanguage(lang); vm.chooseMuted(false) }
            rule.waitForIdle()
            val date = rule.onNodeWithTag("viewer_date")
            date.assertIsDisplayed()
            val layouts = mutableListOf<TextLayoutResult>()
            date.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
            assertEquals(1, layouts.size)
            assertEquals(1, layouts.single().lineCount)
            // Bei einzeiligem Text mit Ellipsis meldet Compose hasVisualOverflow immer (Absatzbreite = maxWidth) → abgeschnitten heißt: mit „…“ gekürzt
            assertFalse("Date clipped in $profile/$lang", layouts.single().isLineEllipsized(0))
            val bounds = rule.onNodeWithTag("viewer_header").fetchSemanticsNode().boundsInRoot
            val descriptions = if (lang == "de") listOf("Zurück", "Info", "Teilen", "Diashow starten", "Stummschalten", "Sticker ein-/ausblenden", "Lautstärke", "Löschen")
                else listOf("Back", "Info", "Share", "Start slideshow", "Mute", "Show or hide stickers", "Volume", "Delete")
            descriptions.forEach { description ->
                val node = rule.onNodeWithContentDescription(description).assertIsDisplayed().fetchSemanticsNode()
                val b = node.boundsInRoot
                assertTrue("$description outside header", b.left >= bounds.left && b.right <= bounds.right && b.top >= bounds.top && b.bottom <= bounds.bottom)
            }
            val out = File("build/viewer-regression").apply { mkdirs() }
            rule.runOnUiThread {
                val v = rule.activity.window.decorView
                val bmp = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888)
                v.draw(Canvas(bmp))
                File(out, "${profile}_${lang}.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                bmp.recycle()
            }
            rule.onNodeWithContentDescription(if (lang == "de") "Stummschalten" else "Mute").performClick()
            rule.runOnIdle { assertTrue(vm.muted) }
            rule.onNodeWithContentDescription(if (lang == "de") "Ton einschalten" else "Unmute").performClick()
            rule.runOnIdle { assertFalse(vm.muted) }
        }
    }
}

@Config(sdk = [35], qualifiers = "w320dp-h640dp-port-mdpi") class ViewerLayoutSmallPhone : ViewerLayoutBase("320_phone")
@Config(sdk = [35], qualifiers = "w412dp-h892dp-port-xxhdpi") class ViewerLayoutPhone : ViewerLayoutBase("412_phone")
@Config(sdk = [35], qualifiers = "w800dp-h1280dp-port-xhdpi") class ViewerLayoutTabletPortrait : ViewerLayoutBase("800_tablet_portrait")
@Config(sdk = [35], qualifiers = "w1280dp-h800dp-land-xhdpi") class ViewerLayoutTabletLandscape : ViewerLayoutBase("1280_tablet_landscape")
