package dev.flondy.snapchronik

import dev.flondy.snapchronik.core.Core
import dev.flondy.snapchronik.core.Entitlements
import dev.flondy.snapchronik.core.FolderPaths
import dev.flondy.snapchronik.core.SkinConfig
import dev.flondy.snapchronik.data.MItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Dieselben Fälle wie tests/selftest.js der Windows-Version – beide Plattformen rechnen gleich. */
class CoreTest {
    @Test fun folderTreeBrowsingAndExclusions() {
        fun item(id: String, rel: String) = MItem(id, "uri:$id", rel, false, "2024-01-01 10:00:00", "exif")
        val items = listOf(
            item("1", "Camera/Trips/a.jpg"),
            item("2", "Camera/Trips/More/b.mp4"),
            item("3", "Camera/Trips2/c.jpg"),
            item("4", "Screenshots/d.jpg"),
            item("5", "root.jpg"),
        )
        val tree = FolderPaths.tree(items)
        assertEquals(listOf("Camera", "Screenshots"), tree.map { it.path })
        assertEquals(3, tree.first().itemCount)
        assertEquals(listOf("Camera/Trips", "Camera/Trips2"), tree.first().children.map { it.path })
        assertEquals(listOf("Camera", "Camera/Trips", "Camera/Trips2", "Screenshots"),
            FolderPaths.visible(tree, setOf("Camera")).map { it.node.path })
        assertEquals("Camera/Trips", FolderPaths.directoryOf("Camera\\Trips\\a.jpg"))
        assertTrue(FolderPaths.contains("Camera/Trips/More/b.mp4", "Camera/Trips"))
        assertFalse(FolderPaths.contains("Camera/Trips2/c.jpg", "Camera/Trips"))
        assertTrue(FolderPaths.isExcluded("Camera/Trips/More/b.mp4", setOf("Camera/Trips")))
        assertFalse(FolderPaths.isExcluded("Camera/Trips2/c.jpg", setOf("Camera/Trips")))
        assertFalse(FolderPaths.isExcluded("Screenshots/d.jpg", setOf("Camera/Trips")))
    }

    @Test fun folderRanges() {
        assertEquals(Core.Range("2017-08-03", "2017-08-03"), Core.parseFolderRange("Affenberg mit Jenny (3. Aug. 2017)"))
        assertEquals(Core.Range("2017-05-14", "2017-05-22"), Core.parseFolderRange("Mit Jenny Holy (14.–22. Mai 2017)"))
        assertEquals(Core.Range("2018-06-19", "2018-08-16"), Core.parseFolderRange("Freibad (19. Juni – 16. Aug. 2018)"))
        assertEquals(Core.Range("2015-07-21", "2015-07-21"), Core.parseFolderRange("Hip Hop Open (21.07.2015)"))
        assertEquals(Core.Range("2019-10-01", "2019-10-31"), Core.parseFolderRange("Da fing es an (Okt. 2019)"))
        assertEquals(Core.Range("2013-01-01", "2014-12-31"), Core.parseFolderRange("Ganze Zeit (2013 - 2014)"))
        assertEquals(Core.Range("2024-08-02", "2024-09-20"), Core.parseFolderRange("Fotos (2. Aug. – 20. Sept.)", 2024))
        assertNull(Core.parseFolderRange("Snowboarden Urlaub"))
    }

    @Test fun filenameDates() {
        assertEquals("2017-08-03 14:22:33", Core.dateFromFilename("IMG_20170803_142233.jpg"))
        assertEquals("2019-01-02 10:11:12", Core.dateFromFilename("Screenshot_2019-01-02-10-11-12.png"))
        assertEquals("2017-08-03 12:00:00", Core.dateFromFilename("IMG-20170803-WA0001.jpg"))
        assertNull(Core.dateFromFilename("Urlaub.jpg"))
    }

    @Test fun snapNames() {
        val a = Core.snapName("2020-01-31_8ed99118-257d-6c73-46d6-6e82cca529d4-main.jpg")!!
        assertEquals("8ed99118", a.key); assertEquals("main", a.kind)
        assertEquals("overlay", Core.snapName("2026-01-16_F22E1771-4891-4647-99E0-05EBCBD614A4-overlay.png")!!.kind)
        assertEquals("8ed99118", Core.snapName("2020-01-31_14-20-00_8ed99118.mp4")!!.key)
        val e = Core.snapHistoryEntry("2020-01-31 13:20:00 UTC", "Image", "Latitude, Longitude: 0.0, 0.0", "https://x/?uid=a&mid=8ED99118-257d-6c73-46d6-6e82cca529d4&ts=1")!!
        assertEquals("8ed99118", e.key); assertNull(e.lat); assertFalse(e.video)
    }

    @Test fun checkDates() {
        assertEquals("ok", Core.checkDate("2017-08-03 14:00:00", "exif", listOf("X", "Affenberg (3. Aug. 2017)")).status)
        assertEquals("folder", Core.checkDate("2015-05-01 10:00:00", "exif", listOf("Affenberg (3. Aug. 2017)")).status)
        assertEquals("ok", Core.checkDate("2017-08-05 10:00:00", "exif", listOf("Affenberg (3. Aug. 2017)")).status)
        assertEquals("none", Core.checkDate("2017-08-03 10:00:00", "mtime", listOf("A")).status)
        assertEquals("flagged", Core.checkDate("2019-01-01 10:00:00", "exif", listOf("Datum passt nicht")).status)
        assertEquals(Core.Range("2017-08-03", "2017-08-03"), Core.checkDate(null, "mtime", listOf("Affenberg (3. Aug. 2017)")).range)
    }

    @Test fun sortTargetsAndSearch() {
        assertEquals("2020/2020-01 Januar/2020-01-31_14-23-05_8ed99118.mp4", Core.sortedTarget("2020-01-31 14:23:05", "2020-01-31_8ed99118-257d-6c73-46d6-6e82cca529d4-main.mp4", "de"))
        assertEquals("2017/2017-08 August/2017-08-03_14-00-00_IMG_0001.jpg", Core.sortedTarget("2017-08-03 14:00:00", "IMG_0001.JPG", "en"))
        val m = { q: String -> Core.matchQuery("2020-01-31", true, true, true, false, "Gardasee", "a/b.mp4", q) }
        assertTrue(m("31.01.2020")); assertTrue(m("01.2020")); assertTrue(m("januar 2020")); assertTrue(m("January 2020")); assertTrue(m("video sticker")); assertTrue(m("garda")); assertFalse(m("foto"))
        assertEquals("3.–5. Mai 2024", Core.fmtRange("2024-05-03", "2024-05-05"))
    }

    @Test fun entitlementsAndSkins() {
        assertFalse(Entitlements.of(emptyList()).premium)
        val sub = Entitlements.of(listOf("premium_abo")); assertTrue(sub.premium); assertTrue("neon" in sub.packs); assertFalse("retro" in sub.packs)
        assertTrue("retro" in Entitlements.of(listOf("pack_retro")).packs); assertFalse(Entitlements.of(listOf("pack_retro")).premium)
        assertTrue(sub.allowed("wrapped")); assertFalse(Entitlements.of(emptyList()).allowed("wrapped")); assertTrue(Entitlements.of(emptyList()).allowed("feed"))
        val cfg = SkinConfig.parse(File("src/main/assets/skins.json").readText())
        assertEquals(28, cfg.skins.size)
        val free = Entitlements.of(emptyList())
        assertEquals("sonne", cfg.effective(null, free, true).id)
        assertEquals("hell", cfg.effective(null, free, false).id)
        assertEquals("sonne", cfg.effective("neon", free, true).id)
        assertEquals("hell", cfg.effective("kirschbluete", free, true).id)
        assertEquals("neon", cfg.effective("neon", free, true, "neon").id)
        assertEquals("hell", cfg.effective("polaroid", Entitlements.of(listOf("premium_unlock")), true).id)
        assertEquals("polaroid", cfg.effective("polaroid", Entitlements.of(listOf("pack_retro")), true).id)
    }

    @Test fun packsAndSeasons110() {
        val cfg = SkinConfig.parse(File("src/main/assets/skins.json").readText())
        val alle = Entitlements.of(listOf("pack_alle")); assertTrue(alle.packs.containsAll(listOf("retro", "neon", "natur"))); assertFalse(alle.premium)
        assertTrue("natur" in Entitlements.of(listOf("mc_pack_natur")).packs); assertFalse("natur" in Entitlements.of(listOf("premium_unlock")).packs)
        val prem = Entitlements.of(listOf("premium_unlock"))
        assertEquals(listOf("winter", "fruehling", "sonnenuntergang", "sand"), listOf(12, 4, 7, 10).map { cfg.seasonalSkinId(it, prem) })
        assertEquals("herbst", cfg.seasonalSkinId(10, Entitlements.of(listOf("premium_unlock", "pack_natur"))))
        assertFalse(Entitlements.of(emptyList()).allowed("frame")); assertTrue(prem.allowed("seasonal"))
    }

    @Test fun calendarAndLayout110() {
        val w = Core.calendarMonth(2026, 11, mapOf("2026-11-17" to 5))
        assertEquals(6, w.size); assertNull(w[0][5]); assertEquals("2026-11-01", w[0][6]!!.day)
        assertEquals(5, w.flatten().first { it?.day == "2026-11-17" }!!.n)
        assertEquals(4, Core.calendarMonth(2021, 2, emptyMap()).size)
        assertEquals(listOf(0, 1, 2, 4), listOf(0, 1, 5, 10).map { Core.heatLevel(it, 10) })
        assertEquals(listOf("2024" to listOf("2024-11-18"), "2020" to listOf("2020-11-19"), "2019" to listOf("2019-11-15")),
            Core.sameWeekYears(listOf("2019-11-15", "2020-11-19", "2020-12-30", "2024-11-18", "2025-01-02"), "2026-11-17"))
        assertEquals(Core.Layout("expanded", true), Core.layoutClass(1280, 800)); assertEquals(Core.Layout("medium", false), Core.layoutClass(800, 1280))
    }

    // ---------- 1.2.0 (gleiche Fälle wie tests/selftest.js) ----------
    private val FIX = File("../../windows/tests/fixture_social")
    @Test fun metaDateAndBlocks120() {
        assertEquals("2025-12-24 18:13:00", Core.parseMetaDate("Dez. 24, 2025 6:13 pm"))
        assertEquals("2023-03-02 00:05:00", Core.parseMetaDate("Mar 2, 2023, 12:05 AM"))
        assertEquals("2023-09-13 02:56:21", Core.parseMetaDate("Sept. 13, 2023 2:56:21 am"))
        assertNull(Core.parseMetaDate("kein Datum"))
        val b = Core.htmlBlocks(File(FIX, "facebook-Test-26.12.2025-xyz/your_facebook_activity/posts/your_posts__check_ins__photos_and_videos_1.html").readText())
        assertEquals(1, b.size); assertEquals("2015-07-20 22:30:09", b[0].date)
        assertEquals("followers", Core.socialKind("connections/followers_and_following/followers_2.html"))
        assertEquals("removedFriends", Core.socialKind("connections/friends/removed_friends.json"))
        assertNull(Core.socialKind("your_instagram_activity/likes/liked_posts.html"))
        assertEquals(Core.Diff(listOf("d"), listOf("a")), Core.socialDiff(listOf("a", "B", "c"), listOf("b", "c", "d")))
        assertEquals("Name;Text\r\n\"a;b\";\"x\"\"y\"", Core.toCsv(listOf(listOf("Name", "Text"), listOf("a;b", "x\"y"))))
        assertEquals("Sommer & 😀 '", Core.decodeHtml("Sommer &amp; &#x1f600; &#039;"))
        assertEquals("202105/x.jpg", Core.metaKey("a\\b\\media/stories/202105/X.jpg"))
        assertEquals("insta", Core.metaPlatform("your_instagram_activity/content/stories.json")); assertEquals("fb", Core.metaPlatform("your_facebook_activity/posts/album/0.json")); assertNull(Core.metaPlatform("Urlaub/data.json"))
        assertEquals(listOf(listOf(0, 1), listOf(2)), Core.clusterPins(listOf(Triple(1f, 1f, 0), Triple(5f, 5f, 1), Triple(100f, 5f, 2)), 56f).map { it.idx })
        assertEquals(listOf("2024-05" to 0, "2024-04" to 2, "2023-12" to 3), Core.monthMarks(listOf("2024-05-03", "2024-05-01", "2024-04-30", "2023-12-24")))
        val e = Core.metaHtmlEntries(File(FIX, "instagram-test.user-2025-12-25-abc/your_instagram_activity/media/posts_1.html").readText(), "insta")
        assertEquals(listOf(Core.MetaEntry("202306/555.jpg", "2023-06-18 19:45:00", 47.9833, 9.11667, "insta")), e)
    }
    @Test fun socialExport120() {
        val files = FIX.walkTopDown().filter { it.isFile }.associate { it.relativeTo(FIX).invariantSeparatorsPath to it.path }
        val x = dev.flondy.snapchronik.data.Social.build(files, emptyMap()) { File(it).readText() }
        assertEquals(listOf("fb", "insta"), x.map { it.platform }.sorted())
        val ig = x.first { it.platform == "insta" }; val fb = x.first { it.platform == "fb" }
        assertEquals("test.user", ig.owner); assertEquals(listOf("anna.berg", "max_92", "lea.art"), ig.people["followers"]!!.map { it.n })
        assertEquals(listOf("anna.berg", "tom.mtb"), ig.people["following"]!!.map { it.n })
        assertEquals(1, ig.threads.size); assertEquals(2, ig.threads[0].n); assertEquals(2, ig.counts["messages"])
        assertEquals(listOf("Hallo 😀", "Hi Anna"), dev.flondy.snapchronik.data.Social.thread(ig.threads[0], ig.me, ig.owner) { File(it).readText() }.map { it.text })
        assertEquals("Test Person", fb.owner); assertEquals(listOf("Jana Müller", "Kai Lang"), fb.people["friends"]!!.map { it.n })
        val round = dev.flondy.snapchronik.data.Social.fromJson(dev.flondy.snapchronik.data.Social.toJson(x))
        assertEquals(x.map { it.people.mapValues { e -> e.value.size } }, round.map { it.people.mapValues { e -> e.value.size } })
    }

    @Test fun ganzeBilderZeilen122() {
        val r = dev.flondy.snapchronik.ui.Ratios
        val items = listOf(0.5625f, 1.333f, 3f, 1f, 0.75f, 1.777f, 0.5625f).mapIndexed { i, a -> r.map["t$i"] = a; dev.flondy.snapchronik.data.MItem("t$i", "u", "r", false, "2024-07-14 10:00:00", "exif") }
        val rows = r.rows(items, 400f, 150f, 3f, false)
        assertEquals(items.size, rows.sumOf { it.items.size })
        for (row in rows.filter { it.full }) {
            // volle Zeilen füllen die Breite genau: Summe (Verhältnis × Höhe) + Lücken = Breite
            val w = row.items.sumOf { (r.of(it) * row.height).toDouble() } + 3.0 * (row.items.size - 1)
            assertEquals(400.0, w, 0.5); assertTrue(row.height <= 150f)
        }
        assertFalse(rows.last().full && rows.last().items.size == 1 && rows.last().height > 150f)
        // „Kacheln füllen“: alles quadratisch
        assertTrue(r.rows(items, 400f, 150f, 3f, true).all { row -> row.items.isNotEmpty() })
    }

    @Test fun abgleichUndSortierung130() {
        val c = dev.flondy.snapchronik.core.Core
        val known = mapOf("a.jpg" to (100L to 5L), "b.jpg" to (200L to 6L), "c.jpg" to (300L to 0L))
        // a unverändert, b geändert (Größe), c ohne bekannte Zeit = unverändert, d neu, e fehlt nicht
        val plan = c.planSync(known, listOf(Triple("a.jpg", 100L, 5L), Triple("b.jpg", 201L, 6L), Triple("c.jpg", 300L, 9L), Triple("d.jpg", 1L, 1L)))
        assertEquals(setOf("a.jpg", "c.jpg"), plan.same); assertEquals(setOf("b.jpg", "d.jpg"), plan.changed); assertTrue(plan.gone.isEmpty())
        val gone = c.planSync(known, listOf(Triple("a.jpg", 100L, 5L), Triple("b.jpg", 200L, 6L)))
        assertEquals(setOf("c.jpg"), gone.gone); assertFalse(gone.unchanged)
        assertTrue(c.planSync(known, listOf(Triple("a.jpg", 100L, 5L), Triple("b.jpg", 200L, 6L), Triple("c.jpg", 300L, 1L))).unchanged)
        assertEquals(setOf("n") to setOf("o"), c.diffIds(listOf("o", "x"), listOf("x", "n")))
        assertTrue(c.sameItems(listOf("1" to "d"), listOf("1" to "d"))); assertFalse(c.sameItems(listOf("1" to "d"), listOf("1" to "e")))
        data class X(val d: String, val n: String, val z: Long)
        val xs = listOf(X("2024-01-02 10:00:00", "b", 5), X("2023-05-01 09:00:00", "A", 9), X("2024-01-02 08:00:00", "c", 1))
        assertEquals(listOf("2024-01-02", "2023-05-01"), c.sortAndGroup(xs, "new", { it.d }, { it.n }, { it.z }).map { it.first })
        assertEquals(listOf("2023-05-01", "2024-01-02"), c.sortAndGroup(xs, "old", { it.d }, { it.n }, { it.z }).map { it.first })
        assertEquals(listOf("c", "b"), c.sortAndGroup(xs, "old", { it.d }, { it.n }, { it.z })[1].second.map { it.n })
        assertEquals(listOf("A", "b", "c"), c.sortAndGroup(xs, "name", { it.d }, { it.n }, { it.z }).single().second.map { it.n })
        assertEquals(listOf(9L, 5L, 1L), c.sortAndGroup(xs, "size", { it.d }, { it.n }, { it.z }).single().second.map { it.z })
    }

    @Test fun bewertungUndFeedback() {
        val d = 86_400_000L; val t0 = 1_000L * d
        assertFalse(Core.reviewDue(t0 + 2 * d, t0, 10, 0))      // zu früh
        assertFalse(Core.reviewDue(t0 + 5 * d, t0, 4, 0))       // zu wenige Starts
        assertTrue(Core.reviewDue(t0 + 5 * d, t0, 5, 0))
        assertFalse(Core.reviewDue(t0 + 50 * d, t0, 9, t0 + 5 * d)) // < 60 Tage seit letzter Frage
        assertTrue(Core.reviewDue(t0 + 70 * d, t0, 9, t0 + 5 * d))
        val (sub, body) = Core.feedbackMail("Snap Chronik", "1.4.0", "Fehler", "  Absturz  ", "a@b.de", "Android 14")
        assertEquals("[Snap Chronik 1.4.0] Fehler", sub)
        assertTrue(body.startsWith("Absturz") && body.contains("a@b.de") && body.contains("Android 14"))
        assertEquals("x", Core.feedbackMail("A", "1", "Lob", "x", null, null).second)
        assertTrue(Core.ABOUT_LINKS.none { (_, u) -> u.contains("paypal", true) || u.contains("patreon", true) || u.contains("wix", true) })
    }
}
