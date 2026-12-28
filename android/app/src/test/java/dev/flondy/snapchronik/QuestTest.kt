package dev.flondy.snapchronik

import dev.flondy.snapchronik.core.Quest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

/** 1.5.0: gleiche Testfälle wie windows/tests/selftest.js („Teilen-Quest“). */
class QuestTest {
    private fun utc(y: Int, m: Int, d: Int, h: Int) = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { clear(); set(y, m, d, h, 0, 0) }.timeInMillis

    @Test fun xpLimitSerieErfolgeTestzeit() {
        val t0 = utc(2026, 11, 18, 12); val d = Quest.DAY; val d0 = Quest.dayOf(t0, 0)
        val s = Quest.State()
        var r = Quest.act(s, "share", "wa", emptySet(), t0, d0)
        assertEquals(20, r.xp); assertEquals(listOf("first_share"), r.newAch); assertEquals(24, r.trialH); assertEquals(t0 + 24 * Quest.HOUR, s.trialUntil)
        r = Quest.act(s, "story", "ig_story", setOf("storycard"), t0, d0); assertEquals(30, r.xp); assertTrue("first_story" in r.newAch && "story_card" in r.newAch)
        r = Quest.act(s, "share", "wa_status", setOf("ms"), t0, d0); assertTrue("three_platforms" in r.newAch && "wa_status" in r.newAch && "pc_shared" in r.newAch)
        Quest.act(s, "invite", "more", emptySet(), t0, d0); r = Quest.act(s, "card", "feed", emptySet(), t0, d0); assertEquals(1, r.rankUp); assertEquals(4, s.shares)
        assertEquals(105, s.xp); assertEquals(5, s.dayCount)
        r = Quest.act(s, "share", "tg", emptySet(), t0, d0); assertFalse(r.counted); assertEquals(0, r.xp); assertEquals(105, s.xp)
        r = Quest.act(s, "share", "tg", emptySet(), t0 + d, d0 + 1); assertEquals(30, r.xp); assertEquals(2, s.streak); assertEquals(1, Quest.rankIndex(s.xp)); assertNull(r.rankUp)
        r = Quest.act(s, "share", "tg", emptySet(), t0 + 3 * d, d0 + 3); assertEquals(20, r.xp); assertEquals(1, s.streak)
        val c = Quest.State(); assertEquals(300, Quest.grantTrial(c, 300, t0)); assertEquals(36, Quest.grantTrial(c, 168, t0)); assertEquals(0, Quest.grantTrial(c, 24, t0))
        assertEquals(24, Quest.grantTrial(c, 24, utc(2027, 0, 5, 12)))
        assertEquals(4, Quest.rankIndex(2999)); assertEquals(5, Quest.rankIndex(3000)); assertTrue(Quest.styleUnlocked("gold", 100) && !Quest.styleUnlocked("neon", 699))
        val h = Quest.State(); assertTrue(Quest.hintDue(h, t0, d0)); Quest.hintShown(h, t0, d0); assertFalse(Quest.hintDue(h, t0, d0)); assertTrue(Quest.hintDue(h, t0 + d, d0 + 1))
        repeat(3) { Quest.hintDismissed(h, t0) }; assertFalse(Quest.hintDue(h, t0 + 2 * d, d0 + 2)); assertTrue(Quest.hintDue(h, t0 + 8 * d, d0 + 8))
    }

    @Test fun jsonUndEinladung() {
        val s = Quest.State(xp = 42); s.ach += "first_share"; val code = Quest.ensureCode(s, java.util.Random(1))
        val b = Quest.State.fromJson(s.toJson()); assertEquals(42, b.xp); assertEquals(setOf("first_share"), b.ach); assertEquals(code, b.refCode)
        assertTrue(Quest.inviteLink(code).contains("referrer=utm_source%3Dapp_share%26utm_medium%3Dinvite%26ref%3D$code"))
        assertEquals("ABC234", Quest.refFromReferrer("utm_source=app_share&utm_medium=invite&ref=ABC234", code))
        assertNull(Quest.refFromReferrer("utm_source=google-play&utm_medium=organic", code)); assertNull(Quest.refFromReferrer("ref=$code", code))
        val w = Quest.State(); assertEquals(72, Quest.welcome(w, 1000L)); assertEquals(0, Quest.welcome(w, 2000L))
    }
}
