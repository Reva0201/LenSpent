package org.umn.lensspent.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.umn.lensspent.R

private val Barlow = FontFamily(
    Font(R.font.barlow_semi_condensed_regular, FontWeight.Normal),
    Font(R.font.barlow_semi_condensed_semibold, FontWeight.SemiBold),
    Font(R.font.barlow_semi_condensed_bold, FontWeight.Bold)
)

private val PlexMono = FontFamily(
    Font(R.font.ibm_plex_mono_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_mono_semibold, FontWeight.SemiBold)
)

private fun reading(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Barlow, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight)

private fun data(size: Int, line: Int, prominent: Boolean = false) = TextStyle(
    fontFamily = PlexMono,
    fontWeight = if (prominent) FontWeight.SemiBold else FontWeight.Normal,
    fontSize = size.sp,
    lineHeight = line.sp,
    letterSpacing = if (prominent) (-0.75).sp else 0.sp,
    fontFeatureSettings = "tnum, lnum"
)

/** The faces distinguish fast numeric inspection from text meant to be read. */
object LensType {
    val money = data(42, 48, true)
    val moneyShort = data(34, 40, true)
    val moneyCompact = data(26, 32, true)
    val screen = reading(34, 39, FontWeight.Bold)
    val section = reading(25, 30, FontWeight.SemiBold)
    val row = reading(18, 23, FontWeight.SemiBold)
    val body = reading(17, 23)
    val supporting = reading(15, 21)
    val action = reading(16, 21, FontWeight.SemiBold)
    val label = reading(14, 18, FontWeight.SemiBold)
    val value = data(14, 19)
    val axis = data(12, 16)
}

val LensSpentTypography = Typography(
    displayLarge = LensType.money, displayMedium = LensType.moneyShort,
    displaySmall = LensType.moneyCompact,
    headlineLarge = LensType.screen, headlineMedium = LensType.section, headlineSmall = LensType.section,
    titleLarge = LensType.section, titleMedium = LensType.row, titleSmall = LensType.row,
    bodyLarge = LensType.body, bodyMedium = LensType.body, bodySmall = LensType.supporting,
    labelLarge = LensType.action, labelMedium = LensType.label, labelSmall = LensType.axis
)
