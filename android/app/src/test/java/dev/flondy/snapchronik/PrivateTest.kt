package dev.flondy.snapchronik

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.net.Uri
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.longClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.flondy.snapchronik.billing.BillingState
import dev.flondy.snapchronik.core.Vault
import dev.flondy.snapchronik.data.MItem
import dev.flondy.snapchronik.i18n.I18n
import dev.flondy.snapchronik.ui.Actions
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

/** 1.4.3/1.4.4: Privater Bereich (nur ausblenden), Touch Menü zum Spulen, Mehr Apps von Flondy Dev. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w412dp-h892dp-port-xxhdpi")
class PrivateTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()

    private fun shot(name: String) {
        repeat(4) { Thread.sleep(100); rule.waitForIdle() }
        val out = File("build/screenshots").apply { mkdirs() }
        rule.runOnUiThread { val v = rule.activity.window.decorView.rootView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(Canvas(b)); File(out, "handy_$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }
    }
    private fun photo(name: String, color: Int): File {
        val f = File(ctx.cacheDir, name); val b = Bitmap.createBitmap(400, 300, Bitmap.Config.ARGB_8888).apply { eraseColor(color) }
        f.outputStream().use { b.compress(Bitmap.CompressFormat.JPEG, 90, it) }; return f
    }
    private fun item(f: File, d: String, video: Boolean = false) = MItem(id = "t:" + f.name, uri = Uri.fromFile(f).toString(), rel = "Kamera/" + f.name, video = video, d = d, src = "exif", lat = 52.5, lon = 13.4)
    private fun setup(actions: Actions = Actions()): MainViewModel {
        I18n.lang = "de"; Motion.reduced = true
        val vm = MainViewModel(ctx); vm.onboarding = false; vm.langAsk = false
        rule.setContent { App(vm, BillingState(available = true), actions) }
        rule.runOnIdle { vm.openDemo(); vm.view = View.FEED }
        return vm
    }

    @Test fun tresorKopiertListetUndLoescht() {
        Vault.list(ctx).forEach { Vault.drop(ctx, listOf(it.id)) }
        val a = photo("a.jpg", 0xFFFF8800.toInt()); val b = photo("b.jpg", 0xFF0088FF.toInt())
        val copies = Vault.copyIn(ctx, listOf(item(a, "2024-05-01 10:00:00"), item(b, "2025-07-02 18:30:00")))
        assertEquals(2, copies.size)
        val l = Vault.list(ctx); assertEquals(2, l.size)
        assertEquals("2025-07-02 18:30:00", l.first().d)                   // neueste zuerst
        assertTrue(Vault.fileOf(ctx, l.first()).path.startsWith(File(ctx.filesDir, "privat").path))   // im internen App Speicher
        assertEquals(a.length(), Vault.fileOf(ctx, l.last()).length())
        val m = Vault.toItem(ctx, l.first()); assertTrue(Vault.isPrivate(m)); assertTrue(m.id.startsWith("privat:")); assertEquals(52.5, m.lat!!, 0.0)
        // Datei ohne Galerie und ohne Ordner Zugriff: Original lässt sich nicht entfernen → wird weder gelöscht noch abgefragt
        val (done, ask) = Vault.deleteOriginals(ctx, copies.map { it.first }); assertTrue(done.isEmpty()); assertTrue(ask.isEmpty())
        // Demo und PC Dateien kommen nicht hinein
        assertTrue(Vault.copyIn(ctx, listOf(item(a, "2024-01-01 00:00:00").copy(uri = "http://192.168.0.2/x.jpg"))).isEmpty())
        Vault.drop(ctx, listOf(l.first().id)); assertEquals(1, Vault.list(ctx).size)
        assertTrue(Vault.millis("2024-06-01 10:00:00") != null)
        assertEquals("video/quicktime", Vault.mime("x.MOV", true)); assertEquals("image/png", Vault.mime("a.png", false))
        Vault.list(ctx).forEach { Vault.drop(ctx, listOf(it.id)) }
    }

    @Test fun privaterBereichNurAusblendenNichtsLoeschen() {
        Vault.list(ctx).forEach { Vault.drop(ctx, listOf(it.id)) }
        // ein alter Tresor Eintrag aus 1.4.3 bleibt sichtbar
        Vault.copyIn(ctx, listOf(item(photo("c.jpg", 0xFFE0405A.toInt()), "2025-08-03 12:00:00")))
        lateinit var vm: MainViewModel
        vm = setup(Actions(movePrivate = { vm.privateHide(it) }))
        rule.onNodeWithTag("chip_private", useUnmergedTree = true).assertExists()          // gut sichtbar in Fotos
        val two = rule.runOnIdle { vm.list.take(2) }; val before = rule.runOnIdle { vm.list.size }
        val files = two.map { it.uri }
        rule.runOnIdle { vm.privateAsk = two }
        rule.onNodeWithTag("private_ask").assertExists(); shot("144_privat_frage")
        rule.onNodeWithTag("private_ask_ok").performClick(); rule.waitForIdle()
        // aus allen Ansichten verschwunden, aber nichts kopiert oder gelöscht (Index der Bibliothek unverändert)
        rule.runOnIdle {
            assertEquals(before - 2, vm.list.size); assertFalse(vm.index!!.items.any { m -> two.any { it.id == m.id } })
            assertFalse(vm.visibleItems.any { m -> two.any { it.id == m.id } }); assertEquals(1, Vault.list(ctx).size)
            assertTrue(two.all { vm.isPriv(it) }); assertEquals(files, two.map { it.uri })
        }
        rule.runOnIdle { vm.privateOpen = true }
        repeat(30) { if (vm.privateItems.size < 3) { Thread.sleep(100); rule.waitForIdle() } }
        assertEquals(3, vm.privateItems.size)
        rule.onAllNodesWithTag("private_item").assertCountEquals(3)
        shot("144_privat")
        // Großansicht: kein Favorit, kein Teilen, kein Löschen, nur „Wieder in Fotos zeigen“
        rule.onAllNodesWithTag("private_item").onFirst().performClick(); rule.waitForIdle()
        assertTrue(vm.viewerPrivate)
        rule.onNodeWithContentDescription("Wieder in Fotos zeigen").assertExists()
        rule.onAllNodesWithContentDescription("Endgültig löschen").assertCountEquals(0)
        rule.onAllNodesWithContentDescription("Teilen").assertCountEquals(0)
        rule.onAllNodesWithContentDescription("Zu Favoriten hinzufügen").assertCountEquals(0)
        shot("144_privat_ansicht")
        rule.onNodeWithContentDescription("Wieder in Fotos zeigen").performClick()
        repeat(30) { if (vm.privateItems.size != 2) { Thread.sleep(100); rule.waitForIdle() } }
        assertEquals(2, vm.privateItems.size); assertEquals(null, vm.viewer)
        rule.runOnIdle { assertEquals(before - 1, vm.list.size) }
        Vault.list(ctx).forEach { Vault.drop(ctx, listOf(it.id)) }
    }

    @Test fun formatFilterZeitleisteUndKompakt() {
        val vm = setup()
        rule.onNodeWithTag("chip_landscape", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("chip_portrait", useUnmergedTree = true).assertExists()
        val all = rule.runOnIdle { vm.list.size }
        rule.runOnIdle { vm.filterBy(vm.filter.copy(orient = "q")) }
        rule.runOnIdle { assertTrue(vm.list.isNotEmpty()); assertTrue(vm.list.all { dev.flondy.snapchronik.ui.Ratios.of(it) > 1f }) }
        val q = rule.runOnIdle { vm.list.size }
        rule.runOnIdle { vm.filterBy(vm.filter.copy(orient = "h")) }
        rule.runOnIdle { assertTrue(vm.list.all { dev.flondy.snapchronik.ui.Ratios.of(it) < 1f }); assertTrue(vm.list.size + q <= all) }
        shot("146_hochformat")
        rule.runOnIdle { vm.filterBy(vm.filter.copy(orient = null)); vm.chooseTimeline(false) }
        rule.runOnIdle { assertEquals(1, vm.days.size); assertEquals("*", vm.days.first().first); assertEquals(all, vm.list.size) }
        rule.runOnIdle { vm.chooseCompact(true) }; rule.waitForIdle(); shot("146_kompakt_ohne_zeitleiste")
        rule.runOnIdle { vm.chooseTimeline(true); vm.chooseCompact(false); assertTrue(vm.days.size > 1); assertFalse(vm.fillTiles) }
    }

    @Test fun mehrAppsVonFlondyMitPcVersionen() {
        val vm = setup()
        val apps = dev.flondy.snapchronik.ui.screens.FlondyApps.load(ctx)
        assertFalse(apps.any { it.play == "dev.flondy.snap" })                                     // die eigene App nicht doppelt
        val pc = dev.flondy.snapchronik.ui.screens.FlondyApps.pc(apps)
        assertEquals(17, pc.size); assertTrue(pc.all { Regex("^9[A-Z0-9]{11}$").matches(it.ms!!) })
        assertTrue(apps.all { ctx.assets.list("apps")!!.contains(it.icon) })
        rule.runOnIdle { vm.drawerOpen = true }; rule.waitForIdle()
        rule.onNodeWithTag("drawer_private").assertExists()                                        // 1.4.5: Privat als eigener Bereich
        rule.onNodeWithTag("moreapps_banner").assertExists().performClick(); rule.waitForIdle()
        assertTrue(vm.moreAppsOpen)
        rule.onNodeWithTag("moreapps_screen").assertExists()
        rule.onNodeWithTag("moreapps_self_ms").assertExists()
        shot("144_mehr_apps")
        rule.onNodeWithTag("moreapps_close").performClick(); rule.waitForIdle(); assertFalse(vm.moreAppsOpen)
    }

    @Test fun videoTouchMenueSpulen() {
        val vm = setup()
        val v = File(ctx.cacheDir, "clip.mp4").apply { writeBytes(ByteArray(2048)) }
        val img = photo("f.jpg", 0xFF3366CC.toInt())
        val list = listOf(item(v, "2025-03-01 10:00:00", video = true), item(img, "2025-03-01 10:01:00"))
        rule.runOnIdle { vm.viewer = list to 0 }
        rule.waitForIdle()
        rule.onNodeWithTag("video_touch_menu").assertExists()
        rule.onNodeWithTag("video_back10").assertExists(); rule.onNodeWithTag("video_fwd10").assertExists(); rule.onNodeWithTag("video_play").assertExists()
        rule.onNodeWithTag("video_seekbar").assertExists()
        rule.onAllNodesWithTag("video_prev").assertCountEquals(0); rule.onNodeWithTag("video_next").assertExists()
        shot("143_video_touchmenue")
        // Wischen blättert bei Videos nicht weiter (es spult)
        rule.onNodeWithTag("videoGestures").performTouchInput { swipeLeft() }; rule.waitForIdle()
        rule.onNodeWithText("1 / 2", substring = true).assertExists()
        // „Nächstes“ geht zum Bild, dort blättert Wischen wieder
        rule.onNodeWithTag("video_next").performClick(); repeat(5) { Thread.sleep(100); rule.waitForIdle() }
        rule.onAllNodesWithTag("video_touch_menu").assertCountEquals(0)
    }

    @Test fun mehrfachauswahlImPrivatenBereich() {
        Vault.list(ctx).forEach { Vault.drop(ctx, listOf(it.id)) }
        val vm = setup()
        rule.runOnIdle { vm.privateHide(vm.list.take(3)); vm.privateOpen = true }
        repeat(30) { if (vm.privateItems.size < 3) { Thread.sleep(100); rule.waitForIdle() } }
        assertEquals(3, vm.privateItems.size)
        rule.onAllNodesWithTag("private_item")[0].performTouchInput { longClick() }; rule.waitForIdle()
        rule.onAllNodesWithTag("private_item")[1].performClick(); rule.waitForIdle()
        assertEquals(2, vm.privSel.size); assertEquals(null, vm.viewer)          // Tippen wählt jetzt, statt zu öffnen
        rule.onNodeWithTag("private_selbar", useUnmergedTree = true).assertExists(); rule.onNodeWithTag("private_sel_restore", useUnmergedTree = true).assertExists()
        rule.onAllNodesWithTag("private_sel_delete", useUnmergedTree = true).assertCountEquals(0)      // 1.4.4: kein Löschen mehr
        shot("144_privat_auswahl")
        rule.onNodeWithTag("private_sel_restore", useUnmergedTree = true).performClick()
        repeat(30) { if (vm.privateItems.size != 1) { Thread.sleep(100); rule.waitForIdle() } }
        assertEquals(1, vm.privateItems.size); assertTrue(vm.privSel.isEmpty())
        Vault.list(ctx).forEach { Vault.drop(ctx, listOf(it.id)) }
    }

    @Test fun zurueckAusDemAlbumNichtAusDerApp() {
        val vm = setup()
        rule.runOnIdle { vm.view = View.ALBUMS }; rule.waitForIdle()
        val id = rule.runOnIdle { vm.createAlbum("Urlaub", vm.list.take(2).map { it.id }) }
        rule.runOnIdle { vm.openAlbum(id) }; rule.waitForIdle()
        assertEquals(View.FEED, vm.view); assertEquals(id, vm.filter.ualbum)
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle()
        assertEquals("zurück zu den Alben", View.ALBUMS, vm.view); assertEquals(null, vm.filter.ualbum)
        assertFalse(rule.activity.isFinishing)
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle()
        assertEquals(View.FEED, vm.view); assertFalse(rule.activity.isFinishing)
        // Ordner aus der Ordneransicht: zurück entfernt den Ordnerfilter
        rule.runOnIdle { vm.filterBy(vm.filter.copy(folder = "Kamera")) }; rule.waitForIdle()
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle()
        assertEquals(null, vm.filter.folder); assertFalse(rule.activity.isFinishing)
    }
}
