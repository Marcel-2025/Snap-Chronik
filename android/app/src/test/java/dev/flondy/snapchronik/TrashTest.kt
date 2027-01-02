package dev.flondy.snapchronik

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertCountEquals
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.flondy.snapchronik.billing.BillingState
import dev.flondy.snapchronik.data.Repo
import dev.flondy.snapchronik.i18n.I18n
import dev.flondy.snapchronik.ui.App
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.Motion
import dev.flondy.snapchronik.ui.View
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 1.6.0: Papierkorb – löschen, wiederherstellen, endgültig löschen, leeren. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h892dp-port-xxhdpi")
class TrashTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()

    private fun shot(name: String) {
        repeat(4) { Thread.sleep(100); rule.waitForIdle() }
        val out = File("build/screenshots").apply { mkdirs() }
        rule.runOnUiThread { val v = rule.activity.window.decorView.rootView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b)); File(out, "handy_$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }
    private fun setup(): MainViewModel {
        I18n.lang = "de"; Motion.reduced = true
        val vm = MainViewModel(ctx); vm.onboarding = false; vm.langAsk = false
        rule.setContent { App(vm, BillingState(available = true), dev.flondy.snapchronik.ui.Actions()) }
        rule.runOnIdle { vm.openDemo(); vm.view = View.FEED; vm.chooseTipsOn(false); vm.hideOnThisDay() }
        return vm
    }

    @Test fun repoMerktPapierkorb() {
        val r = Repo(ctx)
        r.setTrash("libX", mapOf("a" to 5L, "b" to 7L)); assertEquals(mapOf("a" to 5L, "b" to 7L), r.trash("libX"))
        r.setTrash("libX", emptyMap()); assertTrue(r.trash("libX").isEmpty())
        r.setRemoved("libX", setOf("c")); assertEquals(setOf("c"), r.removed("libX"))
    }

    @Test fun loeschenWiederherstellenUndLeeren() {
        val vm = setup()
        var total = 0
        rule.runOnIdle {
            total = vm.visibleItems.size; assertTrue(total > 5)
            val three = vm.visibleItems.take(3)
            vm.moveToTrash(three)
            assertEquals(total - 3, vm.visibleItems.size)
            assertEquals(3, vm.trashCount)
            assertTrue(vm.list.none { m -> three.any { it.id == m.id } })
            assertFalse(vm.trashCanDelete)   // Demo: nur aus Snap Chronik entfernen
            vm.openTrash()
        }
        rule.onNodeWithTag("trash_screen").assertExists()
        rule.onAllNodesWithTag("trash_item").assertCountEquals(3)
        shot("papierkorb")
        // eins wiederherstellen
        rule.runOnIdle { vm.toggleTrashSel(vm.trashItems.first()) }
        rule.onNodeWithTag("trash_sel_restore").performClick()
        rule.runOnIdle { assertEquals(2, vm.trashCount); assertEquals(total - 2, vm.visibleItems.size) }
        // Papierkorb leeren mit Sicherheitsabfrage
        rule.onNodeWithTag("trash_empty").performClick()
        rule.onNodeWithTag("trash_ask_ok").assertExists()
        shot("papierkorb_leeren")
        rule.onNodeWithTag("trash_ask_ok").performClick()
        rule.runOnIdle { assertEquals(0, vm.trashCount); assertEquals(total - 2, vm.visibleItems.size) }
        rule.onNodeWithTag("trash_empty_hint", useUnmergedTree = true).assertExists()
    }

    @Test fun ausAuswahlUndViewerLoeschen() {
        val vm = setup()
        rule.runOnIdle { val l = vm.list; vm.startSelect(l[0], l); vm.toggleSel(l[1]) }
        rule.onNodeWithTag("sel_trash").performClick()
        rule.runOnIdle { assertEquals(2, vm.trashCount); assertTrue(vm.selected.isEmpty()) }
        // aus der Großansicht
        rule.runOnIdle { vm.viewer = vm.list to 0 }
        rule.waitForIdle()
        rule.runOnIdle { val m = vm.viewer!!.first[0]; vm.moveToTrash(listOf(m)); assertEquals(3, vm.trashCount) }
    }
}
