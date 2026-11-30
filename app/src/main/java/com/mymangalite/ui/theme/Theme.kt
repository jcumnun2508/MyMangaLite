package com.mymangalite.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Color de iconos elegido en Ajustes, ya legible sobre el fondo; null si es el del tema. */
val LocalAccent = staticCompositionLocalOf<Color?> { null }

@Composable
fun MyMangaLiteTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val appearance by AppearancePrefs.get(context).state.collectAsStateWithLifecycle()

    val base = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> darkColorScheme()
        else -> lightColorScheme()
    }

    var colors = base
    var typography = Typography()
    appearance.textColor?.let { readableOn(it, base.surface) }
        ?.let { colors = colors.copy(onSurface = it, onBackground = it) }
    val accent = appearance.iconColor?.let { readableOn(it, base.surface) }
    accent?.let {
        val onAccent = if (it.luminance() > 0.4f) Color.Black else Color.White
        val container = lerp(base.surface, it, 0.3f)
        colors = colors.copy(
            onSurfaceVariant = it,
            primary = it,
            onPrimary = onAccent,
            primaryContainer = container,
            onPrimaryContainer = colors.onSurface,
            secondaryContainer = container,
            onSecondaryContainer = it,
            surfaceTint = it,
            outline = it,
        )
        typography = typography.copy(
            headlineLarge = typography.headlineLarge.copy(color = it),
            headlineMedium = typography.headlineMedium.copy(color = it),
            headlineSmall = typography.headlineSmall.copy(color = it),
            titleLarge = typography.titleLarge.copy(color = it),
        )
    }

    CompositionLocalProvider(LocalAccent provides accent) {
        MaterialTheme(colorScheme = colors, typography = typography, content = content)
    }
}

internal fun readable(color: Color, background: Color): Boolean {
    val a = color.luminance() + 0.05f
    val b = background.luminance() + 0.05f
    return maxOf(a, b) / minOf(a, b) >= 3f
}

internal fun readableOn(color: Color, background: Color): Color {
    if (readable(color, background)) return color
    val toward = if (background.luminance() > 0.5f) Color.Black else Color.White
    for (step in 1..10) {
        val c = lerp(color, toward, step / 10f)
        if (readable(c, background)) return c
    }
    return toward
}