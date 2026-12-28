package dev.flondy.snapchronik.ui

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed

/**
 * Systemleisten zentral (1.2.0): Die App zeichnet randlos (enableEdgeToEdge, targetSdk 36).
 * Alles, was Abstand zu Status-/Navigationsleiste braucht, holt ihn hier – nie direkt über safeDrawing/statusBarsPadding.
 * LocalSimInsets erlaubt Tests und Vorschauen, Leisten vorzugeben.
 */
val LocalSimInsets = staticCompositionLocalOf<WindowInsets?> { null }

@Composable fun appInsets(): WindowInsets = LocalSimInsets.current ?: WindowInsets.safeDrawing

/** Abstand zu den Systemleisten auf den angegebenen Seiten. */
fun Modifier.barsPadding(sides: WindowInsetsSides): Modifier = composed { windowInsetsPadding(appInsets().only(sides)) }
