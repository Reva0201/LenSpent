package org.umn.lensspent.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

internal val ReceiptInk = Color(0xFF172420)
internal val ReceiptCream = Color(0xFFFFF8EA)

/** The scan accent, once mint. Now a cool slate so the viewfinder follows the app's neutral palette. */
internal val ReceiptAccent = Color(0xFFB9C2CE)

/**
 * The receipt card's paper, the colour the month's total is printed on.
 *
 * A warm sand rather than a tinted grey: it reads as paper stock, which is the metaphor the torn edge
 * and the dashed rule already carry. The ink on top stays the app's own text colour rather than a
 * darker brown, so the figures match the rest of the dashboard.
 */
internal val ReceiptPaper = Color(0xFFDFCFA8)
internal val ReceiptPaperDark = Color(0xFF3B372A)

private val MintPage = Color(0xFFF6FAF8)
private val Graphite = Color(0xFF121316)
private val GraphitePanel = Color(0xFF1A1C20)
private val Emerald = Color(0xFF08724C)
private val SeaGlass = Color(0xFFA9E6C3)
private val NightText = Color(0xFFEDEEF1)

/**
 * The "nothing is wrong" green, for the sync badge and any other confirmatory state.
 *
 * `primary` cannot serve this: it is emerald in the light scheme but near-white in the dark one, so a
 * dot painted with it goes grey exactly when the phone is dark — which reads as "unknown", not "fine".
 * The light value is the scheme's own emerald so nothing moves for existing screens; the dark value is
 * a mint light enough to survive a near-black surface without glowing.
 */
internal val SyncOkLight = Emerald
internal val SyncOkDark = Color(0xFF5ED6A2)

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
    primary = Color(0xFFD5D8DE), onPrimary = Color(0xFF1B1D21), primaryContainer = Color(0xFF2C3037),
    onPrimaryContainer = Color(0xFFE7E9EE), inversePrimary = Color(0xFF5B6068),
    secondary = Color(0xFFA8AEB8), onSecondary = Color(0xFF1B1D21),
    secondaryContainer = Color(0xFF33373E), onSecondaryContainer = Color(0xFFDCE0E6),
    tertiary = Color(0xFFBFC6D1), onTertiary = Color(0xFF1B1D21),
    tertiaryContainer = Color(0xFF3A3F47), onTertiaryContainer = Color(0xFFE3E7ED),
    error = Color(0xFFFFB4AB), onError = Color(0xFF541819), errorContainer = Color(0xFF552C2A),
    onErrorContainer = Color(0xFFFFDCD6),
    background = Graphite, onBackground = NightText, surface = GraphitePanel, onSurface = NightText,
    surfaceVariant = Color(0xFF2A2D33), onSurfaceVariant = Color(0xFFB9BEC7), surfaceTint = Color.Transparent,
    inverseSurface = MintPage, inverseOnSurface = ReceiptInk,
    outline = Color(0xFF8B9099), outlineVariant = Color(0xFF41454D),
    surfaceBright = Color(0xFF32353B), surfaceDim = Graphite,
    surfaceContainerLowest = Color(0xFF0E0F12), surfaceContainerLow = Color(0xFF191B1F),
    surfaceContainer = Color(0xFF1E2025), surfaceContainerHigh = Color(0xFF262930),
    surfaceContainerHighest = Color(0xFF31343B)
)
