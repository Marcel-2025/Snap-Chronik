package dev.flondy.snapchronik

import androidx.media3.ui.AspectRatioFrameLayout
import dev.flondy.snapchronik.data.MItem
import dev.flondy.snapchronik.ui.screens.ReelsLogic
import dev.flondy.snapchronik.ui.screens.VideoGestures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.3.0: Video-Gesten wie Cine Wave + Snap-Feed. */
class VideoGesturesTest {
    @Test fun doppeltippZonen() {
        assertEquals(-1, VideoGestures.doubleTapZone(50f, 900f)); assertEquals(0, VideoGestures.doubleTapZone(450f, 900f)); assertEquals(1, VideoGestures.doubleTapZone(850f, 900f))
    }
    @Test fun springenUndSpulen() {
        assertEquals(0L, VideoGestures.seekBy(4_000, 60_000, -10_000)); assertEquals(60_000L, VideoGestures.seekBy(55_000, 60_000, 10_000)); assertEquals(25_000L, VideoGestures.seekBy(15_000, 60_000, 10_000))
        // volle Breite = ganze Länge bei kurzen Videos, sonst 10 min
        assertEquals(30_000L, VideoGestures.seekTarget(0, 60_000, 500f, 1000f))
        assertEquals(300_000L, VideoGestures.seekTarget(0, 3_600_000, 500f, 1000f))
        assertEquals(0L, VideoGestures.seekTarget(10_000, 60_000, -900f, 1000f))
    }
    @Test fun tempoFormatPegel() {
        assertEquals(1.25f, VideoGestures.nextSpeed(1f)); assertEquals(0.5f, VideoGestures.nextSpeed(2f))
        assertEquals("fill", VideoGestures.nextFormat("fit")); assertEquals("fit", VideoGestures.nextFormat("stretch"))
        assertEquals(AspectRatioFrameLayout.RESIZE_MODE_ZOOM, VideoGestures.resizeMode("fill"))
        assertEquals(1f, VideoGestures.level(0.5f, -600f, 1000f)); assertEquals(0.3f, VideoGestures.level(0.5f, 100f, 1000f), 0.001f)
        assertEquals("1:05", VideoGestures.time(65_000)); assertEquals("1:00:00", VideoGestures.time(3_600_000)); assertEquals("1,5×", VideoGestures.speedLabel(1.5f)); assertEquals("2×", VideoGestures.speedLabel(2f))
    }
    @Test fun feedListe() {
        val l = (0 until 10).map { MItem("i$it", "u$it", "r$it", video = it % 3 == 0, d = "2024-01-0${it % 9 + 1} 10:00:00", src = "exif") }
        assertEquals(listOf("i0", "i3", "i6", "i9"), ReelsLogic.build(l, true, false, 1).map { it.id })
        val sh = ReelsLogic.build(l, false, true, 42); assertEquals(l.toSet(), sh.toSet()); assertTrue(sh != l)
        assertEquals(sh, ReelsLogic.build(l, false, true, 42))
    }
}
