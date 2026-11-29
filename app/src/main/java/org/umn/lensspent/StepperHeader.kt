package org.umn.lensspent

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import org.umn.lensspent.ui.components.LensIconButton
import org.umn.lensspent.ui.theme.LensType
import org.umn.lensspent.ui.theme.Spacing

private val DatePart = DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ENGLISH)
private val Weekday = DateTimeFormatter.ofPattern("EEEE", Locale.ENGLISH)

internal fun dayLabel(date: LocalDate): String = "${date.format(DatePart)} | ${date.format(Weekday)}"
internal fun dayName(date: LocalDate): String = date.format(Weekday)
internal fun dateRangeLabel(start: LocalDate, endInclusive: LocalDate): String =
    "${start.format(DatePart)} - ${endInclusive.format(DatePart)}"

/** Time is bracketed by two discrete destinations and can wrap at larger text sizes. */
@Composable
internal fun StepperHeader(label: String, nextEnabled: Boolean, onStep: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
        verticalAlignment = Alignment.CenterVertically) {
        LensIconButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous", { onStep(-1) })
        Text(label, Modifier.weight(1f), style = LensType.axis, textAlign = TextAlign.Center)
        LensIconButton(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next", { onStep(1) }, enabled = nextEnabled)
    }
}
