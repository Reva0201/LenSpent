package org.umn.lensspent.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

val LocalLensDarkTheme = staticCompositionLocalOf { false }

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
