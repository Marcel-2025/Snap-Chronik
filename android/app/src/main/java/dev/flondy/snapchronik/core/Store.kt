package dev.flondy.snapchronik.core

import org.json.JSONObject

/** Skins (gemeinsame Datei assets/skins.json – identisch mit Windows renderer/shared/skins.json). */
data class Skin(
    val id: String, val name: String, val nameEn: String, val pack: String, val light: Boolean,
    val bg: Long, val panel: Long, val panel2: Long, val line: Long, val fg: Long, val muted: Long,
    val acc: Long, val onAcc: Long, val acc2: Long, val fx: String, val new: Boolean = false,
)

class SkinConfig(val skins: List<Skin>, val previewSeconds: Int, val defaultDark: String, val defaultLight: String, val seasonal: Map<String, String> = emptyMap()) {
    private val byId = skins.associateBy { it.id }
    fun byId(id: String?) = id?.let { byId[it] }

    /** Wie Windows effectiveSkin: Vorschau > gewählt (falls erlaubt) > passendes Gratis-Design. */
    fun effective(chosen: String?, ent: Entitlements, systemDark: Boolean, preview: String? = null): Skin {
        byId(preview)?.let { return it }
        val c = byId(chosen) ?: return byId.getValue(if (systemDark) defaultDark else defaultLight)
        if (!ent.canUse(c)) return byId.getValue(if (c.light) defaultLight else defaultDark)
        return c
    }

    /** Saison-Skin (Premium), wie Windows seasonalSkinId. */
    fun seasonalSkinId(month: Int, ent: Entitlements): String? {
        val key = when (month) { 12, 1, 2 -> "winter"; in 3..5 -> "spring"; in 6..8 -> "summer"; else -> "autumn" }
        val id = seasonal[key]; val s = byId(id)
        if (s != null && ent.canUse(s)) return id
        return if (key == "autumn") seasonal["autumnFallback"] else id
    }

    companion object {
        private fun col(s: String) = s.removePrefix("#").toLong(16)
        fun parse(json: String): SkinConfig {
            val o = JSONObject(json); val arr = o.getJSONArray("skins")
            val list = (0 until arr.length()).map { i ->
                val s = arr.getJSONObject(i)
                Skin(s.getString("id"), s.getString("name"), s.getString("nameEn"), s.getString("pack"), s.getBoolean("light"),
                    col(s.getString("bg")), col(s.getString("panel")), col(s.getString("panel2")), col(s.getString("line")), col(s.getString("fg")), col(s.getString("muted")),
                    col(s.getString("acc")), col(s.getString("onAcc")), col(s.getString("acc2")), s.optString("fx", "none"), s.optBoolean("new", false))
            }
            val se = o.optJSONObject("seasonal"); val seasonal = se?.keys()?.asSequence()?.associateWith { se.getString(it) } ?: emptyMap()
            return SkinConfig(list, o.optInt("previewSeconds", 30), o.getString("defaultDark"), o.getString("defaultLight"), seasonal)
        }
    }
}

/**
 * Käufe → Freischaltungen. Google Play: premium_unlock (Einmalkauf), premium_abo (Abo: monatlich/jaehrlich),
 * pack_retro, pack_neon, pack_natur (Design-Pakete), pack_alle (alle drei). Microsoft Store (Windows) nutzt sc_* – gleiche Zuordnung.
 * Premium enthält Neon, nicht Retro/Natur. Grundfunktionen bleiben immer gratis.
 */
data class Entitlements(val premium: Boolean, val packs: Set<String>) {
    fun canUse(s: Skin) = s.pack == "free" || s.pack in packs
    fun allowed(feature: String) = premium || feature !in PREMIUM_FEATURES

    companion object {
        const val PREMIUM_UNLOCK = "premium_unlock"
        const val PREMIUM_SUB = "premium_abo"
        const val SUB_MONTHLY = "monatlich"
        const val SUB_YEARLY = "jaehrlich"
        const val PACK_RETRO = "pack_retro"
        const val PACK_NEON = "pack_neon"
        const val PACK_NATUR = "pack_natur"
        const val PACK_ALLE = "pack_alle"
        const val FREE_LIBRARIES = 1
        val PREMIUM_FEATURES = setOf("social", "libraries", "wrapped", "repair", "sortcopy", "duplicates", "statsCharts", "accent", "slideshowPro", "seasonal", "frame", "compare")
        private val ALL3 = listOf("retro", "neon", "natur")
        private val PACK_OF = mapOf(PREMIUM_UNLOCK to listOf("premium"), PREMIUM_SUB to listOf("premium"), "mc_lifetime" to listOf("premium"), "mc_premium_monat" to listOf("premium"), "mc_premium_jahr" to listOf("premium"),
            PACK_RETRO to listOf("retro"), "mc_pack_retro" to listOf("retro"), PACK_NEON to listOf("neon"), "mc_pack_neon" to listOf("neon"),
            PACK_NATUR to listOf("natur"), "mc_pack_natur" to listOf("natur"), PACK_ALLE to ALL3, "mc_pack_alle" to ALL3)

        fun of(owned: Collection<String>): Entitlements {
            val packs = mutableSetOf("free")
            owned.forEach { PACK_OF[it]?.let(packs::addAll) }
            if ("premium" in packs) packs += "neon"
            return Entitlements("premium" in packs, packs)
        }
    }
}
