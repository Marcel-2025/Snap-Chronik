package dev.flondy.snapchronik

import dev.flondy.snapchronik.core.Guide
import dev.flondy.snapchronik.data.MItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 1.5.0: gleiche Testfälle wie windows/tests/selftest.js („Was kann Snap Chronik?“). */
class GuideTest {
    private fun m(id: String, d: String, size: Long, video: Boolean = false) = MItem(id, "u$id", "$id.jpg", video, d, "exif", size = size)

    @Test fun speicherUndAnDiesemTag() {
        val l = listOf(m("a", "2024-12-18T10:00:00", 3_000_000), m("b", "2023-12-18T09:00:00", 50_000_000, true), m("c", "2026-12-18T08:00:00", 1_000_000), m("d", "2025-06-01T08:00:00", 0))
        val s = Guide.storage(l)
        assertEquals(54_000_000L, s.total); assertEquals(50_000_000L, s.videos); assertEquals(3, s.nPhotos); assertEquals(1, s.nVideos)
        assertEquals(listOf("b", "a", "c"), s.largest.map { it.id }); assertEquals("2026", s.byYear.first().first)
        assertEquals(listOf("a", "b"), Guide.onThisDay(l, "2026-12-18").map { it.id })
        assertEquals("1,2 GB", Guide.fmtSize(1_234_567_890)); assertEquals("340 MB", Guide.fmtSize(340_000_000)); assertEquals("3,0 MB", Guide.fmtSize(3_000_000))
    }

    @Test fun tippsUndFortschritt() {
        assertEquals("cal", Guide.tipFor("cal", emptySet())?.key); assertNull(Guide.tipFor("cal", setOf("tip_cal"))); assertNull(Guide.tipFor("social", emptySet()))
        assertEquals(15, Guide.ENTRIES.size); assertEquals(3, Guide.tried(setOf("used_feed", "used_cal", "tip_map")))
    }
}
