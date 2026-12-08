package org.umn.lensspent.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

internal val ReceiptInk = Color(0xFF172420)
internal val ReceiptCream = Color(0xFFFFF8EA)
internal val ReceiptAccent = Color(0xFFB7EBCD)

private val MintPage = Color(0xFFF6FAF8)
private val Graphite = Color(0xFF111D17)
private val GraphitePanel = Color(0xFF19271E)
private val Emerald = Color(0xFF08724C)
private val SeaGlass = Color(0xFFA9E6C3)
private val NightText = Color(0xFFF0F7F2)

internal val LensSpentLightColors = lightColorScheme(
    primary = Emerald, onPrimary = Color.White, primaryContainer = Color(0xFFD8F2E3),
    onPrimaryContainer = Color(0xFF143B2A), inversePrimary = SeaGlass,
    secondary = Color(0xFF32634B), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE1F0E8), onSecondaryContainer = Color(0xFF1C3D2C),
    tertiary = Color(0xFF875640), onTertiary = Color.White,
    tertiaryContainer = Color(0xFFF5DFD1), onTertiaryContainer = Color(0xFF492A1B),
    error = Color(0xFF9D3535), onError = Color.White, errorContainer = Color(0xFFFBDDD7),
    onErrorContainer = Color(0xFF591718),
    background = MintPage, onBackground = ReceiptInk, surface = Color.White, onSurface = ReceiptInk,
    surfaceVariant = Color(0xFFE9F2ED), onSurfaceVariant = Color(0xFF496257), surfaceTint = Color.Transparent,
    inverseSurface = GraphitePanel, inverseOnSurface = NightText,
    outline = Color(0xFF738B7E), outlineVariant = Color(0xFFD0E2D8),
    surfaceBright = Color.White, surfaceDim = Color(0xFFE0EBE5),
    surfaceContainerLowest = Color.White, surfaceContainerLow = Color(0xFFEAF5EF),
    surfaceContainer = Color(0xFFE6F2EB), surfaceContainerHigh = Color(0xFFDCEEE4),
    surfaceContainerHighest = Color(0xFFD1E7DA)
)

internal val LensSpentDarkColors = darkColorScheme(
    primary = SeaGlass, onPrimary = Color(0xFF14372F), primaryContainer = Color(0xFF2A3D35),
    onPrimaryContainer = Color(0xFFD7EFE3), inversePrimary = Emerald,
    secondary = Color(0xFFD4DABD), onSecondary = Color(0xFF303A28),
    secondaryContainer = Color(0xFF394336), onSecondaryContainer = Color(0xFFE7ECD4),
    tertiary = Color(0xFFF0BDA5), onTertiary = Color(0xFF4C291A),
    tertiaryContainer = Color(0xFF51372B), onTertiaryContainer = Color(0xFFFDE1D0),
    error = Color(0xFFFFB6AD), onError = Color(0xFF541819), errorContainer = Color(0xFF552C2A),
    onErrorContainer = Color(0xFFFFDCD6),
    background = Graphite, onBackground = NightText, surface = GraphitePanel, onSurface = NightText,
    surfaceVariant = Color(0xFF343D37), onSurfaceVariant = Color(0xFFC1CDC3), surfaceTint = Color.Transparent,
    inverseSurface = MintPage, inverseOnSurface = ReceiptInk,
    outline = Color(0xFF92A098), outlineVariant = Color(0xFF4A564E),
    surfaceBright = Color(0xFF353E37), surfaceDim = Graphite,
    surfaceContainerLowest = Color(0xFF111614), surfaceContainerLow = Color(0xFF1E2420),
    surfaceContainer = Color(0xFF252C27), surfaceContainerHigh = Color(0xFF2F3731),
    surfaceContainerHighest = Color(0xFF39423B)
)
