package dev.flondy.snapchronik.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import dev.flondy.snapchronik.core.Skin

/** Farben des aktiven Skins (gleiche Werte wie Windows). */
data class Pal(val bg: Color, val panel: Color, val panel2: Color, val line: Color, val fg: Color, val muted: Color, val acc: Color, val onAcc: Color, val acc2: Color, val fx: String, val light: Boolean)

val LocalPal = staticCompositionLocalOf { Pal(Color(0xFF0F0F10), Color(0xFF18181B), Color(0xFF232327), Color(0xFF2C2C31), Color(0xFFECECF0), Color(0xFF9A9AA6), Color(0xFFFFFC00), Color(0xFF111111), Color(0xFF8AB4F8), "none", false) }

fun Skin.pal(accent: String? = null): Pal {
    val c = { v: Long -> Color(0xFF000000 or v) }
    val acc = accent?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: c(acc)
    return Pal(c(bg), c(panel), c(panel2), c(line), c(fg), c(muted), acc, c(onAcc), c(acc2), fx, light)
}

@Composable
fun SnapTheme(p: Pal, content: @Composable () -> Unit) {
    val scheme = if (p.light) lightColorScheme(primary = p.acc, onPrimary = p.onAcc, secondary = p.acc2, background = p.bg, onBackground = p.fg, surface = p.panel, onSurface = p.fg,
        surfaceVariant = p.panel2, onSurfaceVariant = p.muted, outline = p.line, surfaceContainer = p.panel, surfaceContainerHigh = p.panel2, primaryContainer = p.acc, onPrimaryContainer = p.onAcc, secondaryContainer = p.acc, onSecondaryContainer = p.onAcc)
    else darkColorScheme(primary = p.acc, onPrimary = p.onAcc, secondary = p.acc2, background = p.bg, onBackground = p.fg, surface = p.panel, onSurface = p.fg,
        surfaceVariant = p.panel2, onSurfaceVariant = p.muted, outline = p.line, surfaceContainer = p.panel, surfaceContainerHigh = p.panel2, primaryContainer = p.acc, onPrimaryContainer = p.onAcc, secondaryContainer = p.acc, onSecondaryContainer = p.onAcc)
    CompositionLocalProvider(LocalPal provides p) { MaterialTheme(colorScheme = scheme, content = content) }
}
