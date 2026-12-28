package dev.flondy.snapchronik.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import dev.flondy.snapchronik.R
import androidx.core.graphics.drawable.toBitmap
import dev.flondy.snapchronik.core.Capture
import dev.flondy.snapchronik.core.ShareQr
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.Chip
import dev.flondy.snapchronik.ui.LocalActions
import dev.flondy.snapchronik.ui.LocalPal
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.Motion
import dev.flondy.snapchronik.ui.Pal
import dev.flondy.snapchronik.ui.appInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

/** 1.4.2 (§8): ein Bild in der Teilen-Galerie – eigener Screenshot (uri) oder mitgeliefertes Store-Bild (asset). */
data class ShareImg(val key: String, val uri: Uri?, val asset: String?, val video: Boolean = false)

object ShareText {
    /** 1.5.0 (§13): die wichtigsten Funktionen (Symbol, Titel ≤ 30 Zeichen, ein Satz, echter Screenshot oder null). Nur wahre Aussagen. */
    data class Feature(val key: String, val icon: String, val title: String, val text: String, val shot: String?)
    val FEATURES = listOf(
        Feature("days", "🗓️", "Zeitreise nach Tagen", "Alle Fotos und Videos nach Tagen sortiert, mit Zeitleiste und Kompaktansicht.", "share/store_1.jpg"),
        Feature("cal", "📅", "Kalender und Damals", "Jeder Tag im Kalender, dazu Erinnerungen aus früheren Jahren.", "share/store_2.jpg"),
        Feature("map", "🗺️", "Fotos auf der Karte", "Fotos mit Ort auf der Karte, Ortsnamen auch offline.", "share/store_3.jpg"),
        Feature("snap", "👻", "Snapchat-Export lesen", "Liest deine Snapchat-Memories samt Datum und Ort aus dem Export.", null),
        Feature("wrapped", "🎬", "Jahresrückblick", "Dein Jahr als Rückblick mit den schönsten Momenten.", null),
        Feature("private", "🔒", "Privat und offline", "Läuft lokal ohne Konto und Cloud, mit privatem Bereich und PIN.", null),
    )
    fun features(keys: List<String>) = keys.mapNotNull { k -> FEATURES.firstOrNull { it.key == k } }.ifEmpty { FEATURES.take(3) }
    /** Vorlagen (Schlüssel, Name, Text mit {0} = Link, {1} = Funktionen) – gleiche Texte wie Windows share.js. */
    fun templates() = listOf(
        Triple("short", tr("Kurz"), tr("Schau dir Snap Chronik an: {1}. {0}")),
        Triple("happy", tr("Begeistert"), tr("Ich liebe Snap Chronik! Meine Fotos und Snaps als Zeitreise, komplett privat. Mit dabei: {1}. Probier es aus: {0}")),
        Triple("facts", tr("Sachlich"), tr("Snap Chronik zeigt Fotos, Videos und Snapchat-Exporte als Chronik. {1}. Läuft lokal, ohne Konto: {0}")),
    )
    fun text(tpl: String, target: String, medium: String = "text", feats: List<String> = emptyList(), ad: Boolean = false): String =
        (templates().firstOrNull { it.first == tpl } ?: templates()[0]).third.replace("{1}", features(feats).joinToString(", ") { tr(it.title) }).replace("{0}", ShareQr.link(target, medium)) + if (ad) " " + tr("#Werbung") else ""
    val STORE = listOf("share/store_1.jpg", "share/store_2.jpg", "share/store_3.jpg")
    /** Ziele: Schlüssel, Symbol, Paket (null = immer da). */
    val TARGETS = listOf(
        Triple("wa", "💬", "com.whatsapp"), Triple("wa_status", "🟢", "com.whatsapp"), Triple("ig_story", "📸", "com.instagram.android"),
        Triple("fb", "📘", "com.facebook.katana"), Triple("fb_story", "📖", "com.facebook.katana"), Triple("x", "✖️", "com.twitter.android"),
        Triple("tg", "✈️", "org.telegram.messenger"), Triple("tt", "🎵", "com.zhiliaoapp.musically"), Triple("snap", "👻", "com.snapchat.android"),
        Triple("threads", "🧵", "com.instagram.barcelona"), Triple("mail", "✉️", null), Triple("copy", "🔗", null), Triple("qr", "▦", null), Triple("more", "⋯", null),
    )
    fun targetName(k: String) = when (k) { "wa" -> "WhatsApp"; "wa_status" -> tr("WhatsApp-Status"); "ig", "ig_story" -> tr("Instagram-Story"); "fb" -> "Facebook"; "fb_story" -> tr("Facebook-Story")
        "x" -> "X"; "tg" -> "Telegram"; "tt" -> "TikTok"; "snap" -> "Snapchat"; "threads" -> "Threads"; "mail" -> tr("E-Mail"); "copy" -> tr("Link kopieren"); "qr" -> tr("QR-Code"); else -> tr("Mehr …") }
    /** Art der Aktion für die Teilen-Quest. */
    fun kindOf(target: String) = if (target in dev.flondy.snapchronik.core.Quest.STORY_TARGETS) "story" else "share"
    fun installed(ctx: Context, pkg: String?): Boolean = pkg == null || runCatching { ctx.packageManager.getPackageInfo(pkg, 0); true }.getOrDefault(false) ||
        (pkg == "com.whatsapp" && runCatching { ctx.packageManager.getPackageInfo("com.whatsapp.w4b", 0); true }.getOrDefault(false)) ||
        (pkg == "com.zhiliaoapp.musically" && runCatching { ctx.packageManager.getPackageInfo("com.ss.android.ugc.trill", 0); true }.getOrDefault(false))
}

/** App-Symbol als Bild (das Launcher-Symbol ist ab Android 8 ein adaptives Symbol, daher über Drawable). */
fun appIcon(ctx: Context): Bitmap? = runCatching { androidx.core.content.res.ResourcesCompat.getDrawable(ctx.resources, R.mipmap.ic_launcher, null)?.toBitmap(192, 192) }.getOrNull()

/** Lädt ein Galerie-Bild klein (für Vorschau und Karte). */
fun loadShareBitmap(ctx: Context, img: ShareImg, maxSide: Int = 1200): Bitmap? = runCatching {
    val open = { if (img.asset != null) ctx.assets.open(img.asset) else ctx.contentResolver.openInputStream(img.uri!!)!! }
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; open().use { BitmapFactory.decodeStream(it, null, o) }
    var s = 1; while (maxOf(o.outWidth, o.outHeight) / (s * 2) >= maxSide) s *= 2
    open().use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) }
}.getOrNull()

/** Text auf Breite umbrechen (höchstens maxLines Zeilen). */
private fun wrapLines(t: String, p: Paint, w: Float, maxLines: Int): List<String> {
    val out = ArrayList<String>(); var cur = ""
    for (word in t.split(' ')) { val n = if (cur.isEmpty()) word else "$cur $word"; if (p.measureText(n) <= w) cur = n else { if (cur.isNotEmpty()) out += cur; cur = word } }
    if (cur.isNotEmpty()) out += cur; return out.take(maxLines)
}

/**
 * Teilen-Karte 1080×1350 (Feed) oder 1080×1920 (Story) im App-Design: Icon, Name, Slogan, Bild im Rahmen, QR zum Store.
 * 1.5.0: Funktions-Karte (Titel + Satz), Karten-Stile aus der Teilen-Quest (Gold, Neon, Legende) und Rang-Abzeichen.
 */
fun renderShareCard(ctx: Context, pal: Pal, story: Boolean, shot: Bitmap?, target: String, style: String = "std", feature: ShareText.Feature? = null, badge: String? = null): Bitmap {
    val W = 1080; val H = if (story) 1920 else 1350
    val bmp = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); val c = Canvas(bmp)
    val acc = pal.acc.toArgb(); val fg = pal.fg.toArgb()
    c.drawColor(pal.bg.toArgb())
    c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), Paint().apply { shader = LinearGradient(0f, 0f, W.toFloat(), H.toFloat(), (acc and 0x00FFFFFF) or 0x55000000, 0x00000000, Shader.TileMode.CLAMP) })
    if (style == "neon") c.drawRect(0f, 0f, W.toFloat(), H.toFloat(), Paint().apply { shader = LinearGradient(0f, H.toFloat(), W.toFloat(), 0f, 0x5500E5FF, 0x55FF2BD6, Shader.TileMode.CLAMP) })
    val top = if (story) 260f else 70f
    appIcon(ctx)?.let { ic ->
        val r = RectF(80f, top, 230f, top + 150f); c.save(); c.clipPath(android.graphics.Path().apply { addRoundRect(r, 36f, 36f, android.graphics.Path.Direction.CW) }); c.drawBitmap(ic, null, r, Paint(Paint.FILTER_BITMAP_FLAG)); c.restore()
    }
    val bold = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    c.drawText("Snap Chronik", 260f, top + 80f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fg; textSize = 76f; typeface = bold })
    val slogan = tr("Deine Fotos als Zeitreise, lokal und privat.")
    val sp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = acc; textSize = 40f; typeface = bold }; while (sp.textSize > 22f && sp.measureText(slogan) > W - 262f - 60f) sp.textSize -= 2f
    c.drawText(slogan, 262f, top + 135f, sp)
    var extra = 0f
    if (feature != null) {
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fg; textSize = 64f; typeface = bold }; val title = feature.icon + " " + tr(feature.title)
        while (tp.textSize > 40f && tp.measureText(title) > W - 160f) tp.textSize -= 2f
        c.drawText(title, 80f, top + 250f, tp)
        val lp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (fg and 0x00FFFFFF) or 0xCC000000.toInt(); textSize = 40f }
        val lines = wrapLines(tr(feature.text), lp, W - 160f, 2); lines.forEachIndexed { i, l -> c.drawText(l, 80f, top + 310f + i * 52f, lp) }
        extra = 140f + lines.size * 52f
    }
    val land = shot != null && shot.width > shot.height
    val phW: Float; val phH: Float; val px: Float; var py = top + 220f + extra; var rad = 48f
    if (land) { phW = 920f; phH = phW * shot!!.height / shot.width; px = (W - phW) / 2; rad = 18f; if (story) py = top + 300f + extra }
    else { phH = (if (story) 960f else 860f) - (if (story) extra * 0.5f else extra); phW = phH * 0.56f; px = (W - phW) / 2 - if (story) 0f else 140f }
    if (shot == null && feature != null) {
        c.drawText(feature.icon, (W / 2).toFloat() - if (story) 0f else 140f, py + phH / 2 + 110f, Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 320f; textAlign = Paint.Align.CENTER })
    } else {
        c.drawRoundRect(RectF(px - 18, py - 18, px + phW + 18, py + phH + 18), rad + 16, rad + 16, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF111111.toInt(); setShadowLayer(50f, 0f, 10f, 0x73000000) })
        val frame = RectF(px, py, px + phW, py + phH)
        c.save(); c.clipPath(android.graphics.Path().apply { addRoundRect(frame, rad, rad, android.graphics.Path.Direction.CW) }); c.drawColor(0xFF000000.toInt())
        shot?.let { s -> val k = maxOf(phW / s.width, phH / s.height); val w = s.width * k; val h = s.height * k; c.drawBitmap(s, null, RectF(px + (phW - w) / 2, py + (phH - h) / 2, px + (phW + w) / 2, py + (phH + h) / 2), Paint(Paint.FILTER_BITMAP_FLAG)) }
        c.restore()
    }
    ShareQr.matrix(target, "card")?.let { m ->
        val n = m.size; val size = 280f; val cell = kotlin.math.floor(size / (n + 8)); val qs = cell * (n + 8)
        val qx = if (story || land) (W - qs) / 2 else W - qs - 80f
        val qy = if (story) H - qs - 150f else if (land) minOf(H - qs - 130f, py + phH + 160f) else py + phH - qs
        c.drawRoundRect(RectF(qx, qy, qx + qs, qy + qs), 24f, 24f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt() })
        val dark = Paint().apply { color = 0xFF000000.toInt() }
        for (r in 0 until n) for (col in 0 until n) if (m[r][col]) c.drawRect(qx + (col + 4) * cell, qy + (r + 4) * cell, qx + (col + 5) * cell, qy + (r + 5) * cell, dark)
        c.drawText(mapOf("play" to "Google Play", "ms" to "Microsoft Store", "flondy" to "Flondy Store")[target] ?: "", qx + qs / 2, qy - 20f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fg; textSize = 34f; typeface = bold; textAlign = Paint.Align.CENTER })
    }
    c.drawText("Flondy Dev.", 80f, H - 60f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (fg and 0x00FFFFFF) or 0xAA000000.toInt(); textSize = 30f })
    badge?.let { b -> val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fg; textSize = 30f; typeface = bold; textAlign = Paint.Align.RIGHT }
        val w = bp.measureText(b); c.drawRoundRect(RectF(W - 80f - w - 24f, H - 100f, W - 56f, H - 48f), 26f, 26f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (acc and 0x00FFFFFF) or 0x66000000 }); c.drawText(b, W - 68f, H - 63f, bp) }
    val border = when (style) { "gold" -> intArrayOf(0xFFFFD54F.toInt(), 0xFFB8860B.toInt()); "neon" -> intArrayOf(0xFF00E5FF.toInt(), 0xFFFF2BD6.toInt()); "legend" -> intArrayOf(0xFFFFF176.toInt(), 0xFFFF8F00.toInt()); else -> null }
    border?.let { col -> c.drawRoundRect(RectF(14f, 14f, W - 14f, H - 14f), 40f, 40f, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.style = Paint.Style.STROKE; strokeWidth = 20f; shader = LinearGradient(0f, 0f, W.toFloat(), H.toFloat(), col[0], col[1], Shader.TileMode.CLAMP) }) }
    if (style == "legend") c.drawText("👑", W - 110f, if (story) 200f else 140f, Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 90f; textAlign = Paint.Align.CENTER })
    return bmp
}

/** Große Teilen-Ansicht (Vollbild von unten): Reiter Teilen · Fertige Werbung · Alle Flondy-Apps, App-Karte, Funktionen, Bildauswahl, Teilen-Karte, Nachricht und Ziel-Kacheln. */
@OptIn(ExperimentalFoundationApi::class, ExperimentalLayoutApi::class)
@Composable
fun ShareSheet(vm: MainViewModel) {
    val p = LocalPal.current; val ctx = LocalContext.current; val act = LocalActions.current
    val own = remember { mutableStateListOf<ShareImg>() }
    val sel = remember { mutableStateListOf<String>() }
    var tab by remember { mutableStateOf("share") }
    var card by remember { mutableStateOf("feed") }; var tpl by remember { mutableStateOf("short") }; var target by remember { mutableStateOf("play") }
    var featKey by remember { mutableStateOf(ShareText.FEATURES[0].key) }
    val feats = vm.shareFeatures
    fun build() = ShareText.text(tpl, target, "text", feats, vm.adTag)
    var text by remember { mutableStateOf(build()) }
    var preview by remember { mutableStateOf<Bitmap?>(null) }; var big by remember { mutableStateOf<ShareImg?>(null) }; var qr by remember { mutableStateOf(false) }
    var thanks by remember { mutableIntStateOf(0) }; var shown by remember { mutableStateOf(false) }
    val store = remember { ShareText.STORE.map { ShareImg(it, null, it) } }
    val all = own + store
    val q = vm.quest; vm.questTick
    val rank = dev.flondy.snapchronik.core.Quest.rankIndex(q.xp); val rk = dev.flondy.snapchronik.core.Quest.RANKS[rank]
    LaunchedEffect(Unit) {
        val l = withContext(Dispatchers.IO) { Capture.list(ctx) }
        own.clear(); own += l.map { ShareImg(it.uri.toString(), it.uri, null, it.video) }
        sel.clear(); sel += vm.sharePre.ifEmpty { (own.filter { !it.video }.take(3).ifEmpty { store.take(3) }).map { it.key } }
        vm.markShotsSeen(); shown = true
    }
    LaunchedEffect(feats, vm.adTag) { text = build() }
    LaunchedEffect(sel.toList(), card, target, p, featKey, vm.cardStyle, rank) {
        if (card == "none") { preview = null; return@LaunchedEffect }
        val f = if (card == "feature") ShareText.FEATURES.first { it.key == featKey } else null
        val img = all.firstOrNull { it.key in sel && !it.video } ?: store.first()
        val badge = if (rank > 0) rk.second + " " + tr(rk.first) else null
        preview = withContext(Dispatchers.Default) { renderShareCard(ctx, p, card == "story", if (f != null) f.shot?.let { loadShareBitmap(ctx, ShareImg(it, null, it)) } else loadShareBitmap(ctx, img), target, vm.cardStyle, f, badge) }
    }
    val enter by animateFloatAsState(if (shown) 1f else 0f, tween(if (Motion.reduced) 0 else 380), label = "share")
    Dialog({ vm.shareOpen = false }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.55f * enter)).clickable(onClick = { vm.shareOpen = false })) {
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().widthIn(max = 760.dp).graphicsLayer { translationY = (1f - enter) * 260f; alpha = enter }
                .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)).background(p.panel).clickable(enabled = false) {}
                .windowInsetsPadding(appInsets()).verticalScroll(rememberScrollState()).padding(18.dp).testTag("share_sheet"), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🔗 " + tr("App teilen"), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.weight(1f))
                    Text("✕", color = p.muted, fontSize = 20.sp, modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable { vm.shareOpen = false }.padding(10.dp).semantics { contentDescription = tr("Schließen") })
                }
                // 1.5.0: Rang und XP, führt zur Seite „Teilen & Belohnungen“
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.panel2).clickable { vm.questOpen = true }.padding(horizontal = 12.dp, vertical = 10.dp).testTag("share_rank"), verticalAlignment = Alignment.CenterVertically) {
                    Text(rk.second, fontSize = 22.sp); Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tr(rk.first) + " · ${q.xp} XP", color = p.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        androidx.compose.material3.LinearProgressIndicator(progress = { dev.flondy.snapchronik.core.Quest.progress(q.xp) }, color = p.acc, trackColor = p.line, modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(6.dp).clip(RoundedCornerShape(3.dp)))
                    }
                    Spacer(Modifier.width(10.dp)); Text("🏆 " + tr("Belohnungen"), color = p.acc, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("share" to "📤 " + tr("Teilen"), "ads" to "🖼️ " + tr("Fertige Werbung"), "flondy" to "🧡 " + tr("Alle Flondy-Apps")).forEach { (k, n) -> Chip(n, tab == k, Modifier.testTag("share_tab_$k")) { tab = k } }
                }
                if (tab != "share") { AdsTab(vm, if (tab == "ads") dev.flondy.snapchronik.core.Werbung.APP else "flondy") { n -> thanks += n }; return@Column }
                // App-Karte
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(p.panel2).border(1.dp, p.line, RoundedCornerShape(16.dp)).padding(14.dp).stagger(enter, 0), verticalAlignment = Alignment.CenterVertically) {
                    remember { appIcon(ctx) }?.let { Image(it.asImageBitmap(), null, Modifier.size(64.dp).clip(RoundedCornerShape(16.dp))) }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text("Snap Chronik", color = p.fg, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text(tr("Deine Fotos als Zeitreise, lokal und privat."), color = p.muted, fontSize = 13.sp)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 6.dp)) {
                            ShareText.features(feats).forEach { Text(it.icon + " " + tr(it.title), color = p.fg, fontSize = 11.sp, modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(p.bg).padding(horizontal = 8.dp, vertical = 3.dp)) }
                        }
                        Text("Google Play · Microsoft Store", color = p.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                }
                // Funktionen für den Text (Top 3 vorgewählt)
                Column(Modifier.stagger(enter, 1)) {
                    Text(tr("Funktionen im Text"), color = p.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp).testTag("share_features")) {
                        val chosen = ShareText.features(feats).map { it.key }
                        ShareText.FEATURES.forEach { f -> Chip(f.icon + " " + tr(f.title), f.key in chosen) {
                            val n = if (f.key in chosen) chosen - f.key else chosen + f.key; vm.chooseShareFeatures(if (n.isEmpty()) listOf(f.key) else n) } }
                    }
                }
                // Bilder
                Column(Modifier.stagger(enter, 1)) {
                    Text(tr("Bilder auswählen") + if (sel.isNotEmpty()) " · " + tr("{0} gewählt", sel.size) else "", color = p.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(vertical = 8.dp).testTag("share_gallery")) {
                        items(all, key = { it.key }) { img ->
                            val n = sel.indexOf(img.key)
                            Box(Modifier.size(width = 96.dp, height = 128.dp).clip(RoundedCornerShape(12.dp)).background(Color.Black)
                                .border(if (n >= 0) 3.dp else 0.dp, if (n >= 0) p.acc else Color.Transparent, RoundedCornerShape(12.dp))
                                .combinedClickable(onClick = { if (n >= 0) sel.remove(img.key) else sel.add(img.key) }, onLongClick = { big = img }).testTag("share_img")) {
                                val b by produceThumb(ctx, img)
                                b?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
                                if (img.video) Text("▶", color = Color.White, fontSize = 26.sp, modifier = Modifier.align(Alignment.Center))
                                if (n >= 0) Text("${n + 1}", color = p.onAcc, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).clip(RoundedCornerShape(12.dp)).background(p.acc).padding(horizontal = 7.dp, vertical = 2.dp))
                                if (img.asset != null) Text(tr("Store-Bild"), color = Color.White, fontSize = 10.sp, modifier = Modifier.align(Alignment.BottomStart).padding(6.dp).clip(RoundedCornerShape(6.dp)).background(Color.Black.copy(alpha = .6f)).padding(horizontal = 5.dp, vertical = 1.dp))
                            }
                        }
                    }
                    Text(tr("Antippen wählt an oder ab, lange drücken zeigt das Bild groß."), color = p.muted, fontSize = 12.sp)
                }
                // Karte + Nachricht
                Column(Modifier.stagger(enter, 2), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tr("Teilen-Karte"), color = p.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { listOf("feed" to tr("Feed 4:5"), "story" to tr("Story 9:16"), "feature" to tr("Funktion teilen"), "none" to tr("Ohne Karte")).forEach { (k, n) -> Chip(n, card == k, Modifier.testTag("share_card_$k")) { card = k } } }
                    if (card == "feature") FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ShareText.FEATURES.forEach { f -> Chip(f.icon + " " + tr(f.title), featKey == f.key) { featKey = f.key } }
                    }
                    if (card != "none") FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.testTag("share_styles")) {
                        dev.flondy.snapchronik.core.Quest.CARD_STYLES.forEach { (k, n, r) -> val open = r <= rank
                            Chip((if (open) "" else "🔒 ") + tr(n), vm.cardStyle == k) { vm.chooseCardStyle(k) } }
                    }
                    preview?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxWidth().heightIn(max = 300.dp).clip(RoundedCornerShape(12.dp)).testTag("share_card"), contentScale = ContentScale.Fit) }
                    Text(tr("Nachricht"), color = p.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { ShareText.templates().forEach { (k, n, _) -> Chip(n, tpl == k) { tpl = k; text = ShareText.text(k, target, "text", feats, vm.adTag) } } }
                    BasicTextField(text, { text = it }, textStyle = TextStyle(color = p.fg, fontSize = 14.sp), cursorBrush = SolidColor(p.acc),
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(p.panel2).border(1.dp, p.line, RoundedCornerShape(10.dp)).padding(10.dp).testTag("share_text"))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { vm.chooseAdTag(!vm.adTag) }) {
                        androidx.compose.material3.Checkbox(vm.adTag, { vm.chooseAdTag(it) }, colors = androidx.compose.material3.CheckboxDefaults.colors(checkedColor = p.acc, checkmarkColor = p.onAcc))
                        Text(tr("#Werbung anhängen (bei Belohnungen fürs Teilen vorgeschrieben)"), color = p.muted, fontSize = 12.sp)
                    }
                    Text(tr("Link zu"), color = p.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { listOf("play" to "Google Play", "ms" to "Microsoft Store", "flondy" to "Flondy Store").forEach { (k, n) -> Chip(n, target == k) { text = text.replace(ShareQr.link(target, "text"), ShareQr.link(k, "text")); target = k } } }
                }
                // Ziele
                Column(Modifier.stagger(enter, 3)) {
                    Text(tr("Ziel wählen"), color = p.fg, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    if (ShareText.installed(ctx, "com.whatsapp")) Text(tr("WhatsApp-Status: Bild an WhatsApp senden und dort „Mein Status“ wählen."), color = p.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                    val tg = remember { ShareText.TARGETS.filter { ShareText.installed(ctx, it.third) } }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 8.dp)) {
                        tg.forEach { (k, ic, _) ->
                            Column(Modifier.width(84.dp).clip(RoundedCornerShape(14.dp)).background(p.panel2).border(1.dp, p.line, RoundedCornerShape(14.dp)).clickable {
                                if (k == "qr") { qr = true; return@clickable }
                                val cardUri = if (card != "none" && k != "copy") preview?.let { Capture.saveCard(ctx, it) } else null
                                val chosen = all.filter { it.key in sel && it.uri != null }
                                act.shareTo(k, text.replace(ShareQr.link(target, "text"), ShareQr.link(target, k)), listOfNotNull(cardUri) + chosen.map { it.uri!! })
                                val flags = buildSet { if (target == "ms") add("ms"); if (chosen.isNotEmpty()) add("own"); if (card == "story" && cardUri != null) add("storycard"); if (card == "feature" && cardUri != null) add("feature") }
                                vm.questAct(ShareText.kindOf(k), k, flags)
                                if (k == "copy") vm.toast = "📋 " + tr("Text mit Link kopiert") + " · " + (vm.toast ?: "")
                                thanks++
                            }.padding(vertical = 12.dp).testTag("share_target_$k"), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(ic, fontSize = 26.sp); Text(ShareText.targetName(k), color = p.fg, fontSize = 11.sp, maxLines = 1)
                            }
                        }
                    }
                    Text(tr("Teilen ist freiwillig. Alles in der App funktioniert auch ohne Teilen."), color = p.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
                }
            }
            if (thanks > 0) ThanksBubble(thanks, p)
        }
        big?.let { b -> Dialog({ big = null }) { val bm by produceThumb(ctx, b, 1600); bm?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { big = null }) } } }
        if (qr) QrDialog(ShareQr.link(target, "qr"), target) { qr = false }
    }
}

/** 1.5.0: Reiter „Fertige Werbung“ / „Alle Flondy-Apps“ – Raster aus der Werbe-Bibliothek, mehrere auswählen, teilen oder speichern. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdsTab(vm: MainViewModel, app: String, onShared: (Int) -> Unit) {
    val p = LocalPal.current; val ctx = LocalContext.current; val act = LocalActions.current
    val W = dev.flondy.snapchronik.core.Werbung
    var ads by remember(app) { mutableStateOf<List<dev.flondy.snapchronik.core.Werbung.Ad>?>(null) }
    var offline by remember(app) { mutableStateOf(false) }
    val sel = remember(app) { mutableStateListOf<String>() }
    var big by remember { mutableStateOf<dev.flondy.snapchronik.core.Werbung.Ad?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(app) {
        val l = withContext(Dispatchers.IO) { W.index(ctx) }?.let { W.pick(it, app, dev.flondy.snapchronik.i18n.I18n.lang) }
        if (l.isNullOrEmpty()) { offline = true; ads = W.BUILTIN.filter { it.app == app } } else ads = l
    }
    Text(if (app == W.APP) tr("Fertige Werbegrafiken und Story-Videos für Snap Chronik. Antippen wählt aus, lange drücken zeigt sie groß.") else tr("Werbung für alle Apps von Flondy Dev."), color = p.muted, fontSize = 12.sp)
    if (offline) Text("📴 " + tr("Ohne Internet: eingebaute Auswahl"), color = p.muted, fontSize = 12.sp)
    val l = ads
    if (l == null) androidx.compose.material3.CircularProgressIndicator(color = p.acc, modifier = Modifier.padding(20.dp))
    else FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.testTag("ads_grid")) {
        l.forEach { ad -> val n = sel.indexOf(ad.key)
            Box(Modifier.size(width = 104.dp, height = 104.dp * (if (ad.h > ad.w * 1.5) 1.6f else if (ad.w > ad.h * 1.5) 0.6f else 1.25f)).clip(RoundedCornerShape(12.dp)).background(Color.Black)
                .border(if (n >= 0) 3.dp else 0.dp, if (n >= 0) p.acc else Color.Transparent, RoundedCornerShape(12.dp))
                .combinedClickableCompat(onClick = { if (n >= 0) sel.remove(ad.key) else sel.add(ad.key) }, onLongClick = { big = ad }).testTag("ad_tile")) {
                val b by produceAdThumb(ctx, ad)
                b?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
                if (ad.video) Text("▶", color = Color.White, fontSize = 26.sp, modifier = Modifier.align(Alignment.Center))
                if (n >= 0) Text("${n + 1}", color = p.onAcc, fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).clip(RoundedCornerShape(12.dp)).background(p.acc).padding(horizontal = 7.dp, vertical = 2.dp))
            }
        }
    }
    val chosen = l.orEmpty().filter { it.key in sel }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        androidx.compose.material3.Button({
            if (busy) return@Button; busy = true
            scope.launch {
                val uris = withContext(Dispatchers.IO) { chosen.mapNotNull { W.shareUri(ctx, it) } }; busy = false
                if (uris.isEmpty()) { vm.toast = tr("Bitte zuerst Grafiken auswählen"); return@launch }
                act.shareTo("more", ShareText.text("short", "play", "werbung", vm.shareFeatures, vm.adTag), uris)
                vm.questAct("share", "ads", if (chosen.any { it.type == "story" || it.h > it.w * 1.5 }) setOf("storycard") else emptySet()); onShared(1)
            }
        }, enabled = chosen.isNotEmpty() && !busy, colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = p.acc, contentColor = p.onAcc), modifier = Modifier.testTag("ads_share")) { Text("📤 " + tr("Teilen") + if (chosen.isNotEmpty()) " (${chosen.size})" else "") }
        androidx.compose.material3.OutlinedButton({
            if (busy) return@OutlinedButton; busy = true
            scope.launch { val ok = withContext(Dispatchers.IO) { chosen.count { W.save(ctx, it) } }; busy = false; vm.toast = "💾 " + tr("{0} gespeichert", ok) }
        }, enabled = chosen.isNotEmpty() && !busy) { Text("💾 " + tr("Speichern"), color = p.fg) }
    }
    big?.let { b -> Dialog({ big = null }) {
        val bm by produceAdThumb(ctx, b, full = true)
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.Black).clickable { big = null }, contentAlignment = Alignment.Center) {
            bm?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxWidth(), contentScale = ContentScale.Fit) } ?: androidx.compose.material3.CircularProgressIndicator(color = p.acc, modifier = Modifier.padding(40.dp))
            if (b.video) Text("▶ " + tr("Video"), color = Color.White, modifier = Modifier.align(Alignment.BottomCenter).padding(10.dp))
        }
    } }
}

@OptIn(ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableCompat(onClick: () -> Unit, onLongClick: () -> Unit) = this.combinedClickable(onClick = onClick, onLongClick = onLongClick)

@Composable
private fun produceAdThumb(ctx: Context, ad: dev.flondy.snapchronik.core.Werbung.Ad, full: Boolean = false) = androidx.compose.runtime.produceState<Bitmap?>(null, ad.key, full) {
    value = withContext(Dispatchers.IO) { runCatching {
        if (ad.asset != null) ctx.assets.open(ad.asset).use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = if (full) 1 else 4 }) }
        else dev.flondy.snapchronik.core.Werbung.file(ctx, if (full && !ad.video) ad.url else ad.thumb)?.let { BitmapFactory.decodeFile(it.path) }
    }.getOrNull() }
}

@Composable
private fun ThanksBubble(n: Int, p: Pal) {
    var vis by remember(n) { mutableStateOf(true) }
    LaunchedEffect(n) { delay(3500); vis = false }
    val a by animateFloatAsState(if (vis) 1f else 0f, tween(if (Motion.reduced) 0 else 300), label = "thx")
    if (a > 0f) Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(Modifier.graphicsLayer { alpha = a; scaleX = .9f + .1f * a; scaleY = .9f + .1f * a }.clip(RoundedCornerShape(18.dp)).background(p.panel).border(1.dp, p.acc, RoundedCornerShape(18.dp)).padding(horizontal = 28.dp, vertical = 20.dp).testTag("share_thanks"), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("💛", fontSize = 40.sp); Text(tr("Danke fürs Teilen!"), color = p.fg, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun QrDialog(link: String, target: String, onClose: () -> Unit) {
    val p = LocalPal.current
    Dialog(onClose) {
        Column(Modifier.clip(RoundedCornerShape(18.dp)).background(p.panel).padding(20.dp).testTag("share_qr"), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("▦ " + tr("QR-Code"), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            val m = remember(target) { ShareQr.matrix(target, "qr") }
            m?.let { mm -> androidx.compose.foundation.Canvas(Modifier.padding(12.dp).size(240.dp).background(Color.White)) {
                val n = mm.size + 8; val cell = size.width / n
                for (r in mm.indices) for (c in mm.indices) if (mm[r][c]) drawRect(Color.Black, androidx.compose.ui.geometry.Offset((c + 4) * cell, (r + 4) * cell), androidx.compose.ui.geometry.Size(cell + .5f, cell + .5f))
            } }
            Text(link, color = p.muted, fontSize = 11.sp)
            Text(tr("Schließen"), color = p.acc, modifier = Modifier.padding(top = 10.dp).clickable(onClick = onClose).padding(8.dp))
        }
    }
}

@Composable
private fun produceThumb(ctx: Context, img: ShareImg, max: Int = 360) = androidx.compose.runtime.produceState<Bitmap?>(null, img.key) {
    value = withContext(Dispatchers.IO) {
        if (img.video && img.uri != null) runCatching { android.media.MediaMetadataRetriever().run { setDataSource(ctx, img.uri); val f = frameAtTime; release(); f } }.getOrNull()
        else loadShareBitmap(ctx, img, max)
    }
}

private fun Modifier.stagger(enter: Float, i: Int): Modifier = graphicsLayer { val k = ((enter * 1.6f) - i * 0.15f).coerceIn(0f, 1f); alpha = k; translationY = (1f - k) * 40f }

/** „Meine Screenshots & Aufnahmen“ – eingebaute Galerie mit Öffnen, Teilen, Löschen und „In Galerie öffnen“. */
@Composable
fun MyShotsScreen(vm: MainViewModel) {
    val p = LocalPal.current; val ctx = LocalContext.current; val act = LocalActions.current
    val list = remember { mutableStateListOf<Capture.Shot>() }
    var reload by remember { mutableIntStateOf(0) }
    LaunchedEffect(reload) { val l = withContext(Dispatchers.IO) { Capture.list(ctx) }; list.clear(); list += l; vm.markShotsSeen() }
    Dialog({ vm.shotsOpen = false }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Column(Modifier.fillMaxSize().background(p.bg).windowInsetsPadding(appInsets()).padding(14.dp).testTag("my_shots")) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("📁 " + tr("Meine Screenshots & Aufnahmen"), color = p.fg, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.weight(1f))
                Text("✕", color = p.muted, fontSize = 20.sp, modifier = Modifier.clip(RoundedCornerShape(20.dp)).clickable { vm.shotsOpen = false }.padding(10.dp).semantics { contentDescription = tr("Schließen") })
            }
            Text(tr("Gespeichert in Bilder/Flondy/Snap Chronik. Nichts wird hochgeladen."), color = p.muted, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 10.dp)) {
                Btn("📷 " + tr("Screenshot")) { vm.shotsOpen = false; act.screenshot() }
                Btn("🖼️ " + tr("In Galerie öffnen")) { act.openGallery() }
            }
            if (list.isEmpty()) Text(tr("Noch keine eigenen Screenshots."), color = p.muted, modifier = Modifier.padding(top = 20.dp))
            LazyVerticalGrid(GridCells.Adaptive(150.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(list, key = { it.uri.toString() }) { s ->
                    var m by remember { mutableStateOf(false) }
                    Box(Modifier.aspectRatio(.75f).clip(RoundedCornerShape(12.dp)).background(Color.Black).clickable { m = true }.testTag("my_shot")) {
                        val b by produceThumb(ctx, ShareImg(s.uri.toString(), s.uri, null, s.video))
                        b?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                        if (s.video) Text("▶", color = Color.White, fontSize = 28.sp, modifier = Modifier.align(Alignment.Center))
                        androidx.compose.material3.DropdownMenu(m, { m = false }, containerColor = p.panel) {
                            androidx.compose.material3.DropdownMenuItem(text = { Text(tr("Öffnen"), color = p.fg) }, onClick = { m = false; act.openUri(s.uri.toString()) })
                            androidx.compose.material3.DropdownMenuItem(text = { Text(tr("Teilen"), color = p.fg) }, onClick = { m = false; vm.shotsOpen = false; vm.openShare(listOf(s.uri.toString())) })
                            androidx.compose.material3.DropdownMenuItem(text = { Text(tr("Löschen"), color = p.fg) }, onClick = { m = false; if (Capture.delete(ctx, s)) reload++ })
                        }
                    }
                }
            }
        }
    }
}

/** Hinweis nach einem Screenshot: „Gespeichert“ mit „Teilen“ und „Öffnen“. */
@Composable
fun ShotHint(vm: MainViewModel) {
    val p = LocalPal.current; val act = LocalActions.current; val uri = vm.shotHint ?: return
    LaunchedEffect(uri) { delay(6000); if (vm.shotHint == uri) vm.shotHint = null }
    Box(Modifier.fillMaxSize().windowInsetsPadding(appInsets()).padding(16.dp), contentAlignment = Alignment.BottomCenter) {
        Column(Modifier.widthIn(max = 420.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(p.panel).border(1.dp, p.line, RoundedCornerShape(14.dp)).padding(14.dp).testTag("shot_hint")) {
            Text("📷 " + tr("Screenshot gespeichert"), color = p.fg, fontWeight = FontWeight.Bold)
            Text(tr("In Bilder/Flondy/Snap Chronik."), color = p.muted, fontSize = 12.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                Btn("🔗 " + tr("Teilen"), primary = true) { vm.shotHint = null; vm.openShare(listOf(uri)) }
                Btn("🖼️ " + tr("Öffnen")) { vm.shotHint = null; act.openUri(uri) }
            }
        }
    }
}
