package dev.flondy.snapchronik

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.semantics.SemanticsActions
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.flondy.snapchronik.billing.BillingState
import dev.flondy.snapchronik.i18n.I18n
import dev.flondy.snapchronik.ui.Actions
import dev.flondy.snapchronik.ui.App
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.Motion
import dev.flondy.snapchronik.ui.View
import dev.flondy.snapchronik.data.Repo
import dev.flondy.snapchronik.core.FolderPaths
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 1.3.0: Gedrückt halten → Auswahl, antippen → weitere wählen, „Alle“, neues Album, Sortierung. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h892dp-port-xxhdpi")
class SelectionTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private fun shot(name: String) {
        repeat(4) { Thread.sleep(100); rule.waitForIdle() }
        val out = File("build/screenshots").apply { mkdirs() }
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b)); File(out, "handy_$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }

    private fun rawShot(name: String) {
        val out = File("build/screenshots").apply { mkdirs() }
        rule.runOnUiThread { val v = rule.activity.window.decorView.rootView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b)); File(out, "handy_$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }

    @Test fun auswahlAlbumUndSortierung() {
        I18n.lang = "de"; Motion.reduced = true
        val vm = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        vm.onboarding = false; vm.langAsk = false
        rule.setContent { App(vm, BillingState(available = true), Actions()) }
        rule.runOnIdle { vm.openDemo(); vm.view = View.FEED }
        rule.waitForIdle()
        // 1.4.0: Kacheln im Raster (gedrückt halten übernimmt das Raster)
        val clickable = SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick) and hasTestTag("media_tile") and androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag("photo_rows"))
        val tiles = rule.onAllNodes(clickable)
        // 1) gedrückt halten auf das erste Bild → Auswahl mit 1
        tiles[0].let { n -> n.performTouchInput { down(center) }; rule.mainClock.advanceTimeBy(700); n.performTouchInput { up() } }; rule.waitForIdle()
        rule.onNodeWithText("1 ausgewählt").assertExists()
        // 2) zwei weitere antippen
        tiles[1].performClick(); tiles[2].performClick(); rule.waitForIdle()
        rule.onNodeWithText("3 ausgewählt").assertExists()
        shot("32_auswahl")
        // 3) Zum Album → neues Album „Urlaub“
        // Dialoge mit Textfeld werden in Robolectric nie „idle“ (blinkender Cursor) → Uhr anhalten
        rule.mainClock.autoAdvance = false
        rule.onNodeWithText("Zum Album").performClick(); rule.mainClock.advanceTimeBy(800)
        rule.runOnIdle { assertTrue(vm.albumAsk) }
        // Dialog-Inhalt selbst wird in Robolectric nicht zuverlässig gezeichnet → Aktion direkt auslösen (wie „Anlegen“)
        rule.runOnIdle { vm.newAlbumFromSelection("Urlaub") }; rule.mainClock.advanceTimeBy(800)
        rule.mainClock.autoAdvance = true; rule.waitForIdle()
        rule.runOnIdle { assertEquals(1, vm.albums.size); assertEquals("Urlaub", vm.albums[0].name); assertEquals(3, vm.albums[0].items.size); assertTrue(vm.selected.isEmpty()) }
        // 4) Alle auswählen
        tiles[0].let { n -> n.performTouchInput { down(center) }; rule.mainClock.advanceTimeBy(700); n.performTouchInput { up() } }; rule.waitForIdle()
        rule.onNodeWithText("Alle").performClick(); rule.waitForIdle()
        val all = rule.runOnIdle { vm.list.size }
        rule.onNodeWithText("$all ausgewählt").assertExists()
        rule.onNodeWithText("Favorit").performClick(); rule.waitForIdle()
        rule.runOnIdle { assertEquals(all, vm.favs.size); assertTrue(!vm.selecting) }
        // 5) Album öffnen, darin auswählen und entfernen
        rule.runOnIdle { vm.view = View.ALBUMS }; shot("34_alben")
        rule.runOnIdle { vm.openAlbum(vm.albums[0].id) }; rule.waitForIdle()
        rule.runOnIdle { assertEquals(3, vm.list.size) }
        rule.onAllNodes(clickable)[0].let { n -> n.performTouchInput { down(center) }; rule.mainClock.advanceTimeBy(700); n.performTouchInput { up() } }; rule.waitForIdle()
        rule.onNodeWithText("Aus Album entfernen").performClick(); rule.waitForIdle()
        rule.runOnIdle { assertEquals(2, vm.albums[0].items.size); assertEquals(2, vm.list.size) }
        // 6) Sortierung
        rule.runOnIdle { vm.filterBy(dev.flondy.snapchronik.ui.Filter()); vm.chooseSort("old") }
        rule.runOnIdle { val ds = vm.list.map { it.d }; assertEquals(ds.sorted(), ds) }
        rule.runOnIdle { vm.chooseSort("size") }
        rule.runOnIdle { val zs = vm.list.map { it.size }; assertEquals(zs.sortedDescending(), zs) }
        shot("35_sortierung_groesse")
        rule.runOnIdle { vm.chooseSort("new") }
    }

    /** 1.4.0: gedrückt halten und ziehen markiert alles dazwischen (wie in einer Galerie). */
    @Test fun gedruecktHaltenUndZiehen() {
        I18n.lang = "de"; Motion.reduced = true
        val vm = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        vm.onboarding = false; vm.langAsk = false
        rule.setContent { App(vm, BillingState(available = true), Actions()) }
        rule.runOnIdle { vm.openDemo(); vm.view = View.FEED; vm.hideOnThisDay(); vm.chooseTipsOn(false) }   // 1.5.0: Karte „An diesem Tag“ und Tipp aus dem Weg
        rule.waitForIdle()
        val clickable = SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick) and androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag("photo_rows"))
        val tiles = rule.onAllNodes(clickable)
        val a = tiles[0].fetchSemanticsNode().boundsInRoot.center; val b = tiles[6].fetchSemanticsNode().boundsInRoot.center
        rule.onNodeWithTag("photo_rows").performTouchInput {
            val o = rule.onNodeWithTag("photo_rows").fetchSemanticsNode().boundsInRoot.topLeft
            down(a - o); advanceEventTime(700); moveTo(a - o + androidx.compose.ui.geometry.Offset(0f, 20f)); advanceEventTime(50)
            moveTo((a + b) / 2f - o); advanceEventTime(50); moveTo(b - o); advanceEventTime(50); up()
        }
        rule.waitForIdle()
        val ids = rule.runOnIdle { vm.list.map { it.id } }
        val n = rule.runOnIdle { vm.selected.size }
        assertTrue("Ziehen sollte mehrere markieren, markiert: $n", n >= 5)
        rule.runOnIdle { assertTrue(vm.selected.all { it in ids.take(n + 3) }); assertTrue(!vm.dragSelecting) }
        shot("36_ziehen_auswahl")
        // zurückziehen über bereits markierte: Start auf markiertem Bild wählt ab
        rule.onNodeWithTag("photo_rows").performTouchInput {
            val o = rule.onNodeWithTag("photo_rows").fetchSemanticsNode().boundsInRoot.topLeft
            down(a - o); advanceEventTime(700); moveTo(a - o + androidx.compose.ui.geometry.Offset(0f, 20f)); advanceEventTime(50); moveTo(b - o); advanceEventTime(50); up()
        }
        rule.runOnIdle { assertTrue("abwählen per Ziehen", vm.selected.size < n) }
    }

    @Test fun tagesauswahlUndSichtbarerScrollbalken() {
        I18n.lang = "de"; Motion.reduced = true
        val vm = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        vm.onboarding = false; vm.langAsk = false
        rule.setContent { App(vm, BillingState(available = true), Actions()) }
        rule.runOnIdle { vm.openDemo(); vm.view = View.FEED }
        rule.waitForIdle()
        rule.onNodeWithTag("feed_scrollbar").assertExists()

        val (day, keepId, dayIds) = rule.runOnIdle {
            val keep = vm.days[1].second.first()
            val currentDay = vm.days.first()
            vm.startSelect(keep, vm.list)
            Triple(currentDay.first, keep.id, currentDay.second.map { it.id }.toSet())
        }
        rule.waitForIdle()
        rule.onNodeWithTag("select_day_$day").performClick()
        rule.runOnIdle { assertTrue(vm.selected.containsAll(dayIds)); assertTrue(keepId in vm.selected) }
        rule.onNodeWithTag("select_day_$day").performClick()
        rule.runOnIdle { assertEquals(setOf(keepId), vm.selected) }
    }

    @Test fun ordneralbumOeffnetFeedStattVorschaubild() {
        I18n.lang = "de"; Motion.reduced = true
        val vm = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        vm.onboarding = false; vm.langAsk = false
        rule.setContent { App(vm, BillingState(available = true), Actions()) }
        rule.runOnIdle { vm.openDemo(); vm.view = View.ALBUMS }
        rule.waitForIdle()

        val album = rule.runOnIdle {
            vm.index!!.items.filter { it.album != null }.groupBy { it.album!! }
                .entries.first { (_, items) -> items.any { it.video } }.key
        }
        val tag = "folder_album_$album"
        rule.onNodeWithTag("albums_grid").performScrollToNode(hasTestTag(tag))
        rule.onNodeWithTag(tag).performClick()
        rule.runOnIdle {
            assertEquals(View.FEED, vm.view)
            assertNull(vm.viewer)
            assertEquals(album, vm.filter.album)
            assertTrue(vm.list.isNotEmpty() && vm.list.all { it.album == album })
        }
    }

    @Test fun devProEntitlementStaysDebugBuildOnly() {
        val vm = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        vm.ownedChanged(emptySet())
        vm.setDevPremiumForTesting(true)
        assertEquals(dev.flondy.snapchronik.BuildConfig.DEBUG, vm.ent.premium)
        if (dev.flondy.snapchronik.BuildConfig.DEBUG) {
            assertTrue(vm.ent.canUse(vm.skins.byId("polaroid")!!))
            assertTrue(vm.ent.canUse(vm.skins.byId("cyber")!!))
            assertTrue(vm.ent.canUse(vm.skins.byId("wald")!!))
        }
        vm.setDevPremiumForTesting(false)
        assertFalse(vm.ent.premium)
        assertFalse(vm.ent.canUse(vm.skins.byId("polaroid")!!))
        assertFalse(vm.ent.canUse(vm.skins.byId("wald")!!))
    }

    @Test fun ordnerAusschliessenUndAusgeblendetenOrdnerBrowsen() {
        I18n.lang = "de"; Motion.reduced = true
        val vm = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        vm.onboarding = false; vm.langAsk = false
        rule.setContent { App(vm, BillingState(available = true), Actions()) }
        val (folder, album, ids) = rule.runOnIdle {
            vm.openDemo(); vm.view = View.FEED
            val all = vm.index!!.items
            Triple(FolderPaths.tree(all).first().path, all.first { it.album != null }.album!!, all.map { it.id }.toSet())
        }
        rule.runOnIdle { vm.openFolderBrowser() }
        rule.waitForIdle()
        rule.onNodeWithTag("folder_visibility_$folder").performClick()
        rule.runOnIdle {
            assertEquals(setOf(folder), vm.excludedFolders)
            assertTrue(vm.visibleItems.isEmpty())
            assertTrue(vm.list.isEmpty())
        }
        rule.runOnIdle { vm.view = View.ALBUMS }
        rule.waitForIdle()
        rule.onNodeWithTag("folder_album_$album").assertDoesNotExist()
        rule.onNodeWithTag("browse_folder_$folder").performClick()
        rule.runOnIdle {
            assertEquals(View.FEED, vm.view)
            assertEquals(folder, vm.filter.folder)
            assertEquals(ids, vm.list.map { it.id }.toSet())
            assertTrue(vm.visibleItems.isEmpty())
        }
    }

    @Test fun folderExclusionsPersistPerLibrary() {
        val repo = Repo(ApplicationProvider.getApplicationContext<Application>())
        val id = "folder-test-${System.nanoTime()}"
        val paths = setOf("Camera/Private", "Downloads/Shared")
        repo.setExcludedFolders(id, paths)
        assertEquals(paths, repo.excludedFolders(id))
        assertTrue(repo.excludedFolders("$id-other").isEmpty())
        repo.setExcludedFolders(id, emptySet())
    }

    // 1.4.1: Schalter „Pro zum Testen freischalten“ in den Einstellungen der Test-Version (Debug), bleibt gespeichert
    @Test fun proTestSchalterInEinstellungen() {
        I18n.lang = "de"; Motion.reduced = true
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val vm = MainViewModel(ctx)
        vm.onboarding = false; vm.langAsk = false; vm.ownedChanged(emptySet())
        rule.setContent { App(vm, BillingState(available = true), Actions()) }
        rule.runOnIdle { vm.openDemo(); vm.view = View.SETTINGS }
        rule.waitForIdle()
        assertTrue(vm.isTestBuild)
        rule.onNodeWithTag("dev_pro_switch").performScrollTo().performClick()
        rule.runOnIdle { assertTrue(vm.devPremium); assertTrue(vm.ent.premium) }
        shot("141_pro_test_schalter")
        assertTrue(MainViewModel(ctx).devPremium)   // nach Neustart noch an
        rule.onNodeWithTag("dev_pro_switch").performScrollTo().performClick()
        rule.runOnIdle { assertFalse(vm.ent.premium) }
        assertFalse(MainViewModel(ctx).devPremium)
    }

    // 1.4.1: In der Info-Ansicht den Ordner der Datei direkt ausblenden
    @Test fun ordnerAusInfoAusblenden() {
        I18n.lang = "de"; Motion.reduced = true
        val vm = MainViewModel(ApplicationProvider.getApplicationContext<Application>())
        vm.onboarding = false; vm.langAsk = false
        rule.setContent { App(vm, BillingState(available = true), Actions()) }
        val dir = rule.runOnIdle {
            vm.openDemo(); vm.view = View.FEED
            val m = vm.list.first { FolderPaths.directoryOf(it.rel).isNotEmpty() }
            vm.viewer = vm.list to vm.list.indexOf(m); vm.viewerInfo = true
            FolderPaths.directoryOf(m.rel)
        }
        rule.waitForIdle()
        rule.onNodeWithTag("hide_folder").performScrollTo().performClick()
        rule.runOnIdle {
            assertNull(vm.viewer)
            assertTrue(vm.isFolderExcluded(dir))
            assertTrue(vm.list.none { FolderPaths.contains(it.rel, dir) })
            assertTrue(vm.visibleItems.none { FolderPaths.contains(it.rel, dir) })
            vm.clearFolderExclusions()
        }
    }
}
