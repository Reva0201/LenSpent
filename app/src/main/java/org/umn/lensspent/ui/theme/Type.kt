package org.umn.lensspent.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.umn.lensspent.R

@OptIn(ExperimentalTextApi::class)
private fun family(resource: Int) = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
        Font(resource, weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)))
    }
)

private val DmSans = family(R.font.dm_sans)
private val Numerical = family(R.font.manrope)

private fun reading(
    size: Int,
    lineHeight: Int,
    weight: FontWeight = FontWeight.Normal,
    money: Boolean = false
) = TextStyle(
    fontFamily = if (money) Numerical else DmSans,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = if (size >= 30) (-0.55).sp else 0.sp,
    fontFeatureSettings = if (money) "'tnum', 'lnum'" else null
)

internal val TextStyle.tabular: TextStyle get() = copy(fontFamily = Numerical, fontFeatureSettings = "'tnum', 'lnum'")

val LensSpentTypography = Typography(
    displayLarge = reading(50, 55, FontWeight.Bold, true),
    displayMedium = reading(42, 47, FontWeight.Bold, true),
    displaySmall = reading(33, 39, FontWeight.Bold, true),
    headlineLarge = reading(34, 41, FontWeight.Bold),
    headlineMedium = reading(28, 34, FontWeight.Bold),
    headlineSmall = reading(22, 28, FontWeight.Bold),
    titleLarge = reading(20, 26, FontWeight.SemiBold),
    titleMedium = reading(18, 24, FontWeight.SemiBold),
    titleSmall = reading(15, 21, FontWeight.SemiBold),
    bodyLarge = reading(17, 25),
    bodyMedium = reading(16, 23),
    bodySmall = reading(14, 20),
    labelLarge = reading(15, 20, FontWeight.SemiBold),
    labelMedium = reading(13, 18, FontWeight.SemiBold),
    labelSmall = reading(12, 17, FontWeight.Medium)
)
