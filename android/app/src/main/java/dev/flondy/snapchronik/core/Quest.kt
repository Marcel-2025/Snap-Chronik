package dev.flondy.snapchronik.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * 1.5.0 (§13 Teilen-Quest): XP, Ränge, Erfolge und Premium-Testzeit fürs Teilen – alles lokal, kein Server.
 * Gleiche Regeln wie Windows src/quest.js (gemeinsame Testfälle in QuestTest / tests/quest_test.js).
 */
object Quest {
    const val XP_SHARE = 20; const val XP_STORY = 30; const val XP_CARD = 10; const val XP_INVITE = 25; const val XP_STREAK = 10
    const val MAX_PER_DAY = 5
    const val YEAR_CAP_H = 14 * 24
    const val DAY = 86_400_000L; const val HOUR = 3_600_000L
    /** Ränge: Schlüssel, Symbol, ab XP. */
    val RANKS = listOf(Triple("Fan", "🙂", 0), Triple("Unterstützer", "🤝", 100), Triple("Botschafter", "📣", 300), Triple("Influencer", "🚀", 700), Triple("Star", "⭐", 1500), Triple("Legende", "👑", 3000))
    /** Erfolge: Schlüssel, Symbol, Titel, Beschreibung. */
    val ACHIEVEMENTS = listOf(
        listOf("first_share", "🎉", "Erstes Teilen", "Teile Snap Chronik zum ersten Mal."),
        listOf("three_platforms", "🌐", "Drei Plattformen", "Teile auf 3 verschiedenen Plattformen."),
        listOf("first_story", "📸", "Erste Story", "Teile eine Story (Instagram, Facebook, Snapchat …)."),
        listOf("wa_status", "🟢", "WhatsApp-Status", "Teile in deinem WhatsApp-Status."),
        listOf("streak7", "🔥", "7-Tage-Serie", "Teile an 7 Tagen hintereinander."),
        listOf("streak30", "🏆", "30-Tage-Serie", "Teile an 30 Tagen hintereinander."),
        listOf("first_invite", "💌", "Erste Einladung", "Lade Freunde mit deinem Einladungslink ein."),
        listOf("pc_shared", "💻", "PC-Version geteilt", "Teile den Link zur PC-Version im Microsoft Store."),
        listOf("own_shot", "🖼️", "Eigener Screenshot", "Teile einen eigenen Screenshot."),
        listOf("story_card", "📱", "Story-Karte", "Teile eine Teilen-Karte im Story-Format."),
        listOf("feature_card", "✨", "Funktion vorgestellt", "Teile eine Funktions-Karte."),
        listOf("all_ranks", "👑", "Alle Ränge", "Erreiche den Rang Legende."),
    )
    /** Kosmetik: Karten-Stile ab Rang (Index). */
    val CARD_STYLES = listOf(Triple("std", "Standard", 0), Triple("gold", "Goldrahmen", 1), Triple("neon", "Neon", 3), Triple("legend", "Legende", 5))
    /** Story-artige Ziele. */
    val STORY_TARGETS = setOf("ig_story", "fb_story", "wa_status", "snap", "story")

    data class State(
        var xp: Int = 0, var day: Long = -1, var dayCount: Int = 0, var lastShareDay: Long = -1, var streak: Int = 0, var bestStreak: Int = 0,
        val platforms: MutableSet<String> = mutableSetOf(), val ach: MutableSet<String> = mutableSetOf(), var shares: Int = 0,
        var trialUntil: Long = 0, var trialYear: Int = 0, var trialYearH: Int = 0, val granted: MutableSet<String> = mutableSetOf(),
        var refCode: String = "", var refHandled: Boolean = false,
        var hintDay: Long = -1, var hintDismiss: Int = 0, var hintPause: Long = 0,
    ) {
        fun toJson(): String = JSONObject().apply {
            put("xp", xp); put("day", day); put("dayCount", dayCount); put("lastShareDay", lastShareDay); put("streak", streak); put("bestStreak", bestStreak)
            put("platforms", JSONArray(platforms.toList())); put("ach", JSONArray(ach.toList())); put("shares", shares)
            put("trialUntil", trialUntil); put("trialYear", trialYear); put("trialYearH", trialYearH); put("granted", JSONArray(granted.toList()))
            put("refCode", refCode); put("refHandled", refHandled); put("hintDay", hintDay); put("hintDismiss", hintDismiss); put("hintPause", hintPause)
        }.toString()
        companion object {
            fun fromJson(s: String?): State = runCatching {
                val o = JSONObject(s ?: "{}"); fun set(k: String) = o.optJSONArray(k)?.let { a -> (0 until a.length()).map { a.getString(it) }.toMutableSet() } ?: mutableSetOf()
                State(o.optInt("xp"), o.optLong("day", -1), o.optInt("dayCount"), o.optLong("lastShareDay", -1), o.optInt("streak"), o.optInt("bestStreak"),
                    set("platforms"), set("ach"), o.optInt("shares"), o.optLong("trialUntil"), o.optInt("trialYear"), o.optInt("trialYearH"), set("granted"),
                    o.optString("refCode"), o.optBoolean("refHandled"), o.optLong("hintDay", -1), o.optInt("hintDismiss"), o.optLong("hintPause"))
            }.getOrDefault(State())
        }
    }

    fun rankIndex(xp: Int) = RANKS.indexOfLast { xp >= it.third }
    /** Fortschritt zum nächsten Rang 0..1 (1 beim letzten Rang). */
    fun progress(xp: Int): Float { val i = rankIndex(xp); if (i >= RANKS.lastIndex) return 1f; val a = RANKS[i].third; val b = RANKS[i + 1].third; return (xp - a).toFloat() / (b - a) }
    fun styleUnlocked(style: String, xp: Int) = (CARD_STYLES.firstOrNull { it.first == style }?.third ?: 99) <= rankIndex(xp)
    fun dayOf(now: Long, tzOffsetMs: Long = java.util.TimeZone.getDefault().getOffset(now).toLong()) = (now + tzOffsetMs) / DAY
    private fun yearOf(now: Long) = java.util.Calendar.getInstance().apply { timeInMillis = now }.get(java.util.Calendar.YEAR)

    /** Ergebnis einer Aktion fürs UI. */
    data class Result(val xp: Int, val counted: Boolean, val newAch: List<String>, val rankUp: Int?, val trialH: Int)

    /**
     * Eine Teilen-Aktion zählen. kind: "share" | "story" | "card" | "invite"; target: Ziel-Schlüssel (wa, wa_status, ig_story, fb, x, …);
     * flags: "ms" (PC-Link), "own" (eigener Screenshot), "storycard", "feature". Höchstens 5 gezählte Aktionen pro Tag.
     */
    fun act(s: State, kind: String, target: String, flags: Set<String>, now: Long, today: Long = dayOf(now)): Result {
        if (s.day != today) { s.day = today; s.dayCount = 0 }
        val before = rankIndex(s.xp); val achBefore = s.ach.toSet()
        if (kind != "card") { s.platforms += target; s.shares++ }
        val counted = s.dayCount < MAX_PER_DAY
        var gain = 0
        if (counted) {
            s.dayCount++
            gain = when (kind) { "story" -> XP_STORY; "card" -> XP_CARD; "invite" -> XP_INVITE; else -> XP_SHARE }
            if (kind != "card" && s.lastShareDay != today) {
                s.streak = if (s.lastShareDay == today - 1) s.streak + 1 else 1
                if (s.streak > 1) gain += XP_STREAK
                s.bestStreak = maxOf(s.bestStreak, s.streak); s.lastShareDay = today
            }
            s.xp += gain
        }
        if (kind != "card") s.ach += "first_share"
        if (s.platforms.count { it != "copy" && it != "qr" } >= 3) s.ach += "three_platforms"
        if (kind == "story" || target in STORY_TARGETS) s.ach += "first_story"
        if (target == "wa_status") s.ach += "wa_status"
        if (s.streak >= 7) s.ach += "streak7"; if (s.streak >= 30) s.ach += "streak30"
        if (kind == "invite") s.ach += "first_invite"
        if ("ms" in flags && kind != "card") s.ach += "pc_shared"
        if ("own" in flags && kind != "card") s.ach += "own_shot"
        if ("storycard" in flags && kind != "card") s.ach += "story_card"
        if ("feature" in flags && kind != "card") s.ach += "feature_card"
        val after = rankIndex(s.xp); if (after == RANKS.lastIndex) s.ach += "all_ranks"
        var trialH = 0
        if (kind != "card" && "first" !in s.granted) { s.granted += "first"; trialH += grantTrial(s, 24, now) }
        if (after >= 2 && "rank3" !in s.granted) { s.granted += "rank3"; trialH += grantTrial(s, 72, now) }
        if (after >= 4 && "rank5" !in s.granted) { s.granted += "rank5"; trialH += grantTrial(s, 168, now) }
        return Result(gain, counted, (s.ach - achBefore).toList(), if (after > before) after else null, trialH)
    }

    /** Premium-Testzeit gutschreiben, höchstens 14 Tage pro Kalenderjahr und Gerät. Gibt die gutgeschriebenen Stunden zurück. */
    fun grantTrial(s: State, hours: Int, now: Long): Int {
        val y = yearOf(now); if (s.trialYear != y) { s.trialYear = y; s.trialYearH = 0 }
        val h = minOf(hours, YEAR_CAP_H - s.trialYearH); if (h <= 0) return 0
        s.trialYearH += h; s.trialUntil = maxOf(now, s.trialUntil) + h * HOUR; return h
    }
    fun trialActive(s: State, now: Long) = s.trialUntil > now
    fun trialLeft(s: State, now: Long) = (s.trialUntil - now).coerceAtLeast(0)

    /** Einladungscode (einmal pro Gerät erzeugt). */
    fun ensureCode(s: State, rnd: java.util.Random = java.security.SecureRandom()): String {
        if (s.refCode.isEmpty()) { val a = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; s.refCode = (1..6).map { a[rnd.nextInt(a.length)] }.joinToString("") }
        return s.refCode
    }
    /** Play-Link mit Install-Referrer (Stufe 1, ohne Server). */
    fun inviteLink(code: String) = "https://play.google.com/store/apps/details?id=dev.flondy.snap&referrer=" +
        java.net.URLEncoder.encode("utm_source=app_share&utm_medium=invite&ref=$code", "UTF-8")
    /** Code aus dem Install-Referrer lesen (null, wenn keiner oder der eigene). */
    fun refFromReferrer(referrer: String?, own: String): String? =
        referrer?.split('&')?.firstOrNull { it.startsWith("ref=") }?.substringAfter("ref=")?.takeIf { it.matches(Regex("[A-Z0-9]{6}")) && it != own }
    /** Willkommen-Bonus für Eingeladene: 3 Tage, einmalig. */
    fun welcome(s: State, now: Long): Int { if (s.refHandled) return 0; s.refHandled = true; s.granted += "welcome"; return grantTrial(s, 72, now) }

    /** Teilen-Hinweis nach Erfolgsmoment: höchstens 1× pro Tag, nach 3× Wegklicken 7 Tage Pause. */
    fun hintDue(s: State, now: Long, today: Long = dayOf(now)) = s.hintDay != today && now >= s.hintPause
    fun hintShown(s: State, now: Long, today: Long = dayOf(now)) { s.hintDay = today }
    fun hintDismissed(s: State, now: Long) { s.hintDismiss++; if (s.hintDismiss >= 3) { s.hintDismiss = 0; s.hintPause = now + 7 * DAY } }
    fun hintUsed(s: State) { s.hintDismiss = 0 }
}
