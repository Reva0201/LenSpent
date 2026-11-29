package org.umn.lensspent.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/** The registration colour points to the current subject of inspection. Keep it under 5% of the frame. */
internal val LensSpentDarkColors = darkColorScheme(
    background = Color(0xFF101818), onBackground = Color(0xFFEDF4F1),
    surface = Color(0xFF101818), onSurface = Color(0xFFEDF4F1),
    surfaceVariant = Color(0xFF223534), onSurfaceVariant = Color(0xFFA8BFBB),
    surfaceContainerLowest = Color(0xFF0A1212), surfaceContainerLow = Color(0xFF172322),
    surfaceContainer = Color(0xFF1C2A29), surfaceContainerHigh = Color(0xFF263937),
    surfaceContainerHighest = Color(0xFF304441), surfaceTint = Color.Transparent,
    primary = Color(0xFF72F1DB), onPrimary = Color(0xFF092D27),
    primaryContainer = Color(0xFF203E38), onPrimaryContainer = Color(0xFFC1EBE3),
    secondary = Color(0xFFB9D2CD), onSecondary = Color(0xFF203431),
    secondaryContainer = Color(0xFF304441), onSecondaryContainer = Color(0xFFEDF4F1),
    tertiary = Color(0xFFAED7FB), onTertiary = Color(0xFF0F3046),
    tertiaryContainer = Color(0xFF203B4B), onTertiaryContainer = Color(0xFFDCF0FF),
    error = Color(0xFFFFAAA1), onError = Color(0xFF4E1515),
    errorContainer = Color(0xFF512E2C), onErrorContainer = Color(0xFFFFDAD5),
    outline = Color(0xFF77928E), outlineVariant = Color(0xFF47625E),
    inverseSurface = Color(0xFFEDF4F1), inverseOnSurface = Color(0xFF132723),
    inversePrimary = Color(0xFF006658), scrim = Color(0xFF000000)
)

internal val LensSpentLightColors = lightColorScheme(
    background = Color(0xFFEAF4F5), onBackground = Color(0xFF102725),
    surface = Color(0xFFEAF4F5), onSurface = Color(0xFF102725),
    surfaceVariant = Color(0xFFD5E6E7), onSurfaceVariant = Color(0xFF425E61),
    surfaceContainerLowest = Color(0xFFF4FAFA), surfaceContainerLow = Color(0xFFE5F0F1),
    surfaceContainer = Color(0xFFDCECED), surfaceContainerHigh = Color(0xFFCEE2E4),
    surfaceContainerHighest = Color(0xFFC1D8DA), surfaceTint = Color.Transparent,
    primary = Color(0xFF006658), onPrimary = Color(0xFFF7FFFD),
    primaryContainer = Color(0xFFCBE8E1), onPrimaryContainer = Color(0xFF0B362F),
    secondary = Color(0xFF3D5D5D), onSecondary = Color(0xFFF8FFFF),
    secondaryContainer = Color(0xFFCAE2E3), onSecondaryContainer = Color(0xFF183737),
    tertiary = Color(0xFF275F85), onTertiary = Color(0xFFF7FCFF),
    tertiaryContainer = Color(0xFFCDE7F9), onTertiaryContainer = Color(0xFF163C58),
    error = Color(0xFFA33734), onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDBD7), onErrorContainer = Color(0xFF54201F),
    outline = Color(0xFF577577), outlineVariant = Color(0xFF8CA7AA),
    inverseSurface = Color(0xFF203535), inverseOnSurface = Color(0xFFF0F7F7),
    inversePrimary = Color(0xFF72F1DB), scrim = Color(0xFF000000)
)
