package dev.flondy.snapchronik.ui.screens

import android.app.Activity
import android.content.ContentValues
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import dev.flondy.snapchronik.i18n.tr
import dev.flondy.snapchronik.ui.MainViewModel
import dev.flondy.snapchronik.ui.barsPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

/** 1.3.0: Video-Bedienung wie in Cine Wave (Gesten-Logik ohne Compose, damit sie testbar ist). */
object VideoGestures {
    val SPEEDS = floatArrayOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f)
    val FORMATS = listOf("fit", "fill", "stretch")
    /** Doppeltipp: linkes Drittel −10 s, rechtes Drittel +10 s, Mitte = Bildformat. */
    fun doubleTapZone(x: Float, width: Float): Int = when { width <= 0f -> 0; x < width / 3f -> -1; x > width * 2f / 3f -> 1; else -> 0 }
    fun seekBy(pos: Long, dur: Long, deltaMs: Long): Long = (pos + deltaMs).coerceIn(0L, if (dur > 0) dur else Long.MAX_VALUE)
    /** Waagerecht wischen: volle Breite ≈ 10 Minuten, bei kurzen Videos höchstens die ganze Länge. */
    fun seekTarget(startPos: Long, dur: Long, dx: Float, width: Float): Long {
        if (width <= 0f) return startPos
        val span = if (dur > 0) minOf(600_000L, dur) else 600_000L
        return seekBy(startPos, dur, (dx / width * span).toLong())
    }
    fun nextSpeed(cur: Float): Float { val i = SPEEDS.indexOfFirst { abs(it - cur) < 0.01f }; return SPEEDS[(i + 1) % SPEEDS.size] }
    fun nextFormat(cur: String): String = FORMATS[(FORMATS.indexOf(cur) + 1) % FORMATS.size]
    fun resizeMode(f: String) = when (f) { "fill" -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM; "stretch" -> AspectRatioFrameLayout.RESIZE_MODE_FILL; else -> AspectRatioFrameLayout.RESIZE_MODE_FIT }
    fun formatLabel(f: String) = tr(when (f) { "fill" -> "Füllen"; "stretch" -> "Strecken"; else -> "Einpassen" })
    /** Senkrecht wischen: Ziehen nach oben erhöht; die halbe Bildhöhe entspricht 100 %. */
    fun level(start: Float, dy: Float, height: Float): Float = if (height <= 0f) start else (start - dy / (height / 2f)).coerceIn(0f, 1f)
    fun time(ms: Long): String { val s = (ms / 1000).coerceAtLeast(0); return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, (s / 60) % 60, s % 60) else "%d:%02d".format(s / 60, s % 60) }
    fun speedLabel(v: Float) = (if (v % 1f == 0f) "%.0f".format(v) else "%s".format(v).trimEnd('0').replace('.', ',')) + "×"
}

private fun Context.activity(): Activity? { var c: Context? = this; while (c is ContextWrapper) { if (c is Activity) return c; c = c.baseContext }; return null }

/** Video-Großansicht mit Cine-Wave-Gesten. seekSwipe = waagerecht wischen spult (sonst blättert der Pager). */
@Composable
internal fun VideoPlayer(vm: MainViewModel, uri: String, active: Boolean, loop: Boolean, volume: Float, seekSwipe: Boolean, vertical: Boolean = true, bottomPad: androidx.compose.ui.unit.Dp = 0.dp,
                         /** 1.4.3: Touch Menü zum Spulen in der Großansicht (sichtbar beim Öffnen, Voriges/Nächstes statt Wischen) */
                         touchMenu: Boolean = false, onPrev: (() -> Unit)? = null, onNext: (() -> Unit)? = null) {
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val player = remember(uri) {
        val b = ExoPlayer.Builder(ctx)
        if (uri.startsWith("http")) b.setMediaSourceFactory(androidx.media3.exoplayer.source.DefaultMediaSourceFactory(androidx.media3.datasource.DefaultHttpDataSource.Factory().setDefaultRequestProperties(dev.flondy.snapchronik.ui.PcLink.headers(uri))))
        b.build().apply { setMediaItem(MediaItem.fromUri(Uri.parse(uri))); this.volume = volume; prepare() }
    }
    LaunchedEffect(volume) { player.volume = volume }
    LaunchedEffect(active) { player.playWhenReady = active; if (!active) player.pause() }
    LaunchedEffect(loop) { player.repeatMode = if (loop) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF }
    DisposableEffect(uri) { onDispose { player.release() } }
    // Helligkeit gilt nur für die Großansicht und wird beim Schließen zurückgesetzt
    DisposableEffect(Unit) { onDispose { ctx.activity()?.window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = -1f } } } }

    var ctl by remember(uri) { mutableStateOf(touchMenu) }; var playing by remember(uri) { mutableStateOf(active) }
    var touchedAt by remember(uri) { mutableLongStateOf(System.currentTimeMillis()) }
    var pos by remember(uri) { mutableLongStateOf(0L) }; var dur by remember(uri) { mutableLongStateOf(0L) }
    var speed by remember(uri) { mutableFloatStateOf(1f) }
    var format by remember { mutableStateOf("fit") }
    var bubble by remember { mutableStateOf<String?>(null) }; var bubbleAt by remember { mutableLongStateOf(0L) }
    var boost by remember(uri) { mutableStateOf(false) }
    var seekPreview by remember(uri) { mutableLongStateOf(-1L) }
    var tick by remember { mutableIntStateOf(0) }
    fun show(s: String) { bubble = s; bubbleAt = System.currentTimeMillis(); tick++ }
    LaunchedEffect(tick) { delay(900); if (System.currentTimeMillis() - bubbleAt >= 850) bubble = null }
    LaunchedEffect(uri) { while (true) { playing = player.isPlaying; dur = player.duration.coerceAtLeast(0L); if (seekPreview < 0) pos = player.currentPosition; delay(200) } }
    // 1.4.3: Menü blendet sich nach 4 s ohne Berührung aus, solange das Video läuft
    LaunchedEffect(ctl, touchedAt, playing) { if (ctl && playing) { delay(4000); if (System.currentTimeMillis() - touchedAt >= 3900) ctl = false } }
    LaunchedEffect(active) { if (active && touchMenu && seekSwipe) { delay(400); show(tr("Wischen spult vor und zurück")) } }
    fun jump(delta: Long) { val t = VideoGestures.seekBy(player.currentPosition, dur, delta); player.seekTo(t); pos = t; show((if (delta < 0) "« " else "» ") + "${abs(delta) / 1000} s") }
    fun brightness(): Float { val w = ctx.activity()?.window ?: return 0.5f; val b = w.attributes.screenBrightness; return if (b in 0f..1f) b else runCatching { android.provider.Settings.System.getInt(ctx.contentResolver, android.provider.Settings.System.SCREEN_BRIGHTNESS) / 255f }.getOrDefault(0.5f) }
    fun setBrightness(v: Float) { ctx.activity()?.window?.let { w -> w.attributes = w.attributes.apply { screenBrightness = v.coerceIn(0.02f, 1f) } } }

    Box(Modifier.fillMaxSize().barsPadding(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)) {
        AndroidView({ PlayerView(it).apply { this.player = player; useController = false; isClickable = false; isFocusable = false } }, Modifier.fillMaxSize(),
            update = { it.resizeMode = VideoGestures.resizeMode(format) })
        // Tippen, Doppeltippen, gedrückt halten
        Box(Modifier.fillMaxSize().testTag("videoGestures").semantics { contentDescription = tr("Video-Bedienung") }
            .pointerInput(uri) {
                detectTapGestures(
                    onTap = { ctl = !ctl; touchedAt = System.currentTimeMillis() },
                    onDoubleTap = { o ->
                        when (VideoGestures.doubleTapZone(o.x, size.width.toFloat())) {
                            -1 -> jump(-10_000); 1 -> jump(10_000)
                            else -> { format = VideoGestures.nextFormat(format); show(VideoGestures.formatLabel(format)) }
                        }
                    },
                    onLongPress = { boost = true; player.setPlaybackSpeed(2f); haptic.performHapticFeedback(HapticFeedbackType.LongPress); show("2× ▸▸") },
                    onPress = { tryAwaitRelease(); if (boost) { boost = false; player.setPlaybackSpeed(speed); bubble = null } },
                )
            }
            // senkrecht: rechts Lautstärke, links Helligkeit (nicht im Snap-Feed – dort blättert senkrechtes Wischen)
            .then(if (vertical) Modifier.pointerInput(uri) {
                var right = true; var start = 0f; var acc = 0f
                detectVerticalDragGestures(
                    onDragStart = { o -> right = o.x > size.width / 2f; acc = 0f; start = if (right) (if (vm.muted) 0f else vm.volume / 100f) else brightness() },
                    onVerticalDrag = { ch, dy ->
                        ch.consume(); acc += dy; val v = VideoGestures.level(start, acc, size.height.toFloat())
                        if (right) { vm.chooseVolume((v * 100).toInt()); show("🔊 ${(v * 100).toInt()} %") } else { setBrightness(v); show("☀ ${(v * 100).toInt()} %") }
                    },
                )
            } else Modifier)
            // waagerecht spulen (nur wenn in den Einstellungen gewählt – sonst blättert das Wischen weiter)
            .then(if (seekSwipe) Modifier.pointerInput(uri) {
                var start = 0L; var acc = 0f
                detectHorizontalDragGestures(
                    onDragStart = { start = player.currentPosition; acc = 0f; touchedAt = System.currentTimeMillis() },
                    onHorizontalDrag = { ch, dx -> ch.consume(); acc += dx; seekPreview = VideoGestures.seekTarget(start, dur, acc, size.width.toFloat()); pos = seekPreview; show("${VideoGestures.time(seekPreview)} / ${VideoGestures.time(dur)}") },
                    onDragEnd = { if (seekPreview >= 0) player.seekTo(seekPreview); seekPreview = -1L },
                    onDragCancel = { seekPreview = -1L },
                )
            } else Modifier))
        // Hinweis über dem Touch Menü, damit die Knöpfe frei bleiben
        AnimatedVisibility(bubble != null, Modifier.align(Alignment.Center).then(if (ctl && touchMenu) Modifier.offset(y = (-112).dp) else Modifier), enter = fadeIn(), exit = fadeOut()) {
            Text(bubble ?: "", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0xB3000000)).padding(horizontal = 20.dp, vertical = 12.dp))
        }
        if (ctl) {
            fun toggle() { touchedAt = System.currentTimeMillis(); if (player.isPlaying) player.pause() else { if (player.playbackState == Player.STATE_ENDED) player.seekTo(0); player.play() }; playing = !playing }
            // 1.4.3: Touch Menü: 10 s zurück, Abspielen/Pause, 10 s vor (große Flächen, gut mit dem Daumen)
            if (bubble == null || touchMenu) Row(Modifier.align(Alignment.Center).testTag("video_touch_menu"), horizontalArrangement = Arrangement.spacedBy(28.dp), verticalAlignment = Alignment.CenterVertically) {
                Round(64.dp, tr("10 Sekunden zurück"), "video_back10") { touchedAt = System.currentTimeMillis(); jump(-10_000) }
                Box(Modifier.size(76.dp).clip(CircleShape).background(Color(0x99000000)).clickable { toggle() }.testTag("video_play"), contentAlignment = Alignment.Center) {
                    Icon(if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow, tr(if (playing) "Pause" else "Abspielen"), tint = Color.White, modifier = Modifier.size(42.dp))
                }
                Round(64.dp, tr("10 Sekunden vor"), "video_fwd10") { touchedAt = System.currentTimeMillis(); jump(10_000) }
            }
            Column(Modifier.align(Alignment.BottomCenter).padding(bottom = bottomPad).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xB3000000)))).padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (onPrev != null) Chip("‹ " + tr("Voriges"), tr("Voriges"), "video_prev") { onPrev() }
                    if (onNext != null) Chip(tr("Nächstes") + " ›", tr("Nächstes"), "video_next") { onNext() }
                    Chip(VideoGestures.speedLabel(speed), tr("Tempo")) { speed = VideoGestures.nextSpeed(speed); player.setPlaybackSpeed(speed); show(VideoGestures.speedLabel(speed)) }
                    Chip(VideoGestures.formatLabel(format), tr("Bildformat")) { format = VideoGestures.nextFormat(format); show(VideoGestures.formatLabel(format)) }
                    if (!uri.startsWith("http")) Row(Modifier.clip(RoundedCornerShape(16.dp)).background(Color(0x33FFFFFF)).clickable {
                        val at = player.currentPosition
                        scope.launch { val ok = withContext(Dispatchers.IO) { saveFrame(ctx, uri, at) }; vm.toast = if (ok) "📸 " + tr("Screenshot gespeichert (Bilder/Snap Chronik)") else tr("Screenshot nicht möglich") }
                    }.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CameraAlt, null, tint = Color.White, modifier = Modifier.size(16.dp)); Text(" " + tr("Screenshot"), color = Color.White, fontSize = 12.sp)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(VideoGestures.time(pos), color = Color.White, fontSize = 12.sp)
                    androidx.compose.material3.Slider(if (dur > 0) (pos.toFloat() / dur).coerceIn(0f, 1f) else 0f, { f -> val t = (f * dur).toLong(); pos = t; seekPreview = t; touchedAt = System.currentTimeMillis(); show(VideoGestures.time(t)) },
                        Modifier.weight(1f).padding(horizontal = 10.dp).testTag("video_seekbar"), onValueChangeFinished = { if (seekPreview >= 0) player.seekTo(seekPreview); seekPreview = -1L })
                    Text(VideoGestures.time(dur), color = Color.White, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun Chip(label: String, desc: String, tag: String? = null, onClick: () -> Unit) {
    Text(label, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.clip(RoundedCornerShape(18.dp)).background(Color(0x33FFFFFF)).semantics { contentDescription = desc }.then(if (tag != null) Modifier.testTag(tag) else Modifier)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp))
}

/** Runder Knopf „10“ mit Pfeil, für das Touch Menü. */
@Composable
private fun Round(size: androidx.compose.ui.unit.Dp, desc: String, tag: String, onClick: () -> Unit) {
    val back = tag.contains("back")
    Box(Modifier.size(size).clip(CircleShape).background(Color(0x99000000)).semantics { contentDescription = desc }.testTag(tag).clickable(onClick = onClick), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (back) "↺" else "↻", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Text("10", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/** Standbild aus dem Video in „Bilder/Snap Chronik“ speichern. */
private fun saveFrame(ctx: Context, uri: String, atMs: Long): Boolean = runCatching {
    val r = MediaMetadataRetriever()
    val bmp: Bitmap = try { r.setDataSource(ctx, Uri.parse(uri)); r.getFrameAtTime(atMs * 1000, MediaMetadataRetriever.OPTION_CLOSEST) } finally { runCatching { r.release() } } ?: return false
    val name = "SnapChronik_" + java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.ROOT).format(java.util.Date()) + ".jpg"
    val cv = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, name); put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        if (Build.VERSION.SDK_INT >= 29) put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Snap Chronik")
    }
    if (Build.VERSION.SDK_INT < 29) return false // ältere Android-Versionen bräuchten Schreibrechte
    val out = ctx.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, cv) ?: return false
    ctx.contentResolver.openOutputStream(out)?.use { bmp.compress(Bitmap.CompressFormat.JPEG, 92, it) } != null
}.getOrDefault(false)
