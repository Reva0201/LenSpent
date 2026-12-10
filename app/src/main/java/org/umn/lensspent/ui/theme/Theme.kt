package org.umn.lensspent.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val LocalLensDarkTheme = staticCompositionLocalOf { false }

/**
 * Green for a state that is working as intended, legible on either scheme.
 *
 * Read the scheme through the composition local rather than the system setting, so a phone left in
 * light mode but forced to Dark in the app still gets the dark value.
 */
@Composable
fun syncOkColor(): Color = if (LocalLensDarkTheme.current) SyncOkDark else SyncOkLight

@Suppress("UNUSED_PARAMETER")
@Composable
fun LensSpentTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) LensSpentDarkColors else LensSpentLightColors,
        typography = LensSpentTypography,
        shapes = LensSpentShapes
    ) {
        CompositionLocalProvider(LocalLensDarkTheme provides darkTheme, content = content)
    }
}
