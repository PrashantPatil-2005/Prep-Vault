package com.prashant.prepvault.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * The app's own palette (no wallpaper colors, so it looks the same on every phone).
 * Surfaces stay quiet; strong color goes to the few things that carry meaning.
 */

val LightColors = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE2DFFF),
    onPrimaryContainer = Color(0xFF17125C),
    secondary = Color(0xFF5B4FB8),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD9D6FF),
    onSecondaryContainer = Color(0xFF1B1660),
    tertiary = Color(0xFFA93A73),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFD8E7),
    onTertiaryContainer = Color(0xFF3D0025),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    background = Color(0xFFFBF9FF),
    onBackground = Color(0xFF1A1B23),
    surface = Color(0xFFFBF9FF),
    onSurface = Color(0xFF1A1B23),
    surfaceVariant = Color(0xFFE5E1F0),
    onSurfaceVariant = Color(0xFF474553),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF5F2FF),
    surfaceContainer = Color(0xFFEFECFB),
    surfaceContainerHigh = Color(0xFFE9E6F6),
    surfaceContainerHighest = Color(0xFFE3E0F0),
    outline = Color(0xFF777585),
    outlineVariant = Color(0xFFC8C5D6),
)

val DarkColors = darkColorScheme(
    primary = Color(0xFFC3C0FF),
    onPrimary = Color(0xFF221A8F),
    primaryContainer = Color(0xFF3730A3),
    onPrimaryContainer = Color(0xFFE2DFFF),
    secondary = Color(0xFFCBC2FF),
    onSecondary = Color(0xFF2B2175),
    secondaryContainer = Color(0xFF39357A),
    onSecondaryContainer = Color(0xFFE2DFFF),
    tertiary = Color(0xFFFFAFD2),
    onTertiary = Color(0xFF63003F),
    tertiaryContainer = Color(0xFF872159),
    onTertiaryContainer = Color(0xFFFFD8E7),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF12131B),
    onBackground = Color(0xFFE4E1EC),
    surface = Color(0xFF12131B),
    onSurface = Color(0xFFE4E1EC),
    surfaceVariant = Color(0xFF474553),
    onSurfaceVariant = Color(0xFFC8C5D6),
    surfaceContainerLowest = Color(0xFF0D0E15),
    surfaceContainerLow = Color(0xFF1A1B24),
    surfaceContainer = Color(0xFF1E1F29),
    surfaceContainerHigh = Color(0xFF292A34),
    surfaceContainerHighest = Color(0xFF34343F),
    outline = Color(0xFF928F9F),
    outlineVariant = Color(0xFF474553),
)

/** Gradient for the one most important card on a screen. White text is readable on both ends. */
val HeroGradient = listOf(Color(0xFF4F46E5), Color(0xFF8B2FC9))
val OnHero = Color.White
