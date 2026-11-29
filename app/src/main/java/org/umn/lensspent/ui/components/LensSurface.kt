package org.umn.lensspent.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import org.umn.lensspent.ui.theme.*

/** Gives a significant reading a quiet, clipped field. */
@Composable
fun LensPanel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.clip(LensShape.panel).background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
        content = content
    )
}

/** Groups a screen title with its optional return affordance and supporting text. */
@Composable
fun LensHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        if (onBack != null) LensBack(onBack)
        Text(title, Modifier.semantics { heading() }, style = LensType.screen)
        if (subtitle != null) Text(subtitle, color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = LensType.supporting)
    }
}

/** Keeps a section name and related action in a reading order that also fits narrow phones. */
@Composable
fun LensSection(title: String, modifier: Modifier = Modifier, content: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
        Text(title, Modifier.weight(1f).semantics { heading() }, style = LensType.section)
        content?.invoke()
    }
}

/** Repeats the same detached viewfinder corners around the current subject. */
fun Modifier.registrationCorners(color: Color, sweep: () -> Float = { -1f }): Modifier =
    drawWithCache {
        val reach = Sizes.registration.toPx()
        val stroke = Sizes.stroke.toPx()
        val inset = stroke
        val corners = Path().apply {
            moveTo(inset, reach); lineTo(inset, reach / 2); lineTo(reach / 2, inset); lineTo(reach, inset)
            moveTo(size.width - reach, inset); lineTo(size.width - reach / 2, inset)
            lineTo(size.width - inset, reach / 2); lineTo(size.width - inset, reach)
            moveTo(size.width - inset, size.height - reach)
            lineTo(size.width - inset, size.height - reach / 2)
            lineTo(size.width - reach / 2, size.height - inset)
            lineTo(size.width - reach, size.height - inset)
            moveTo(reach, size.height - inset); lineTo(reach / 2, size.height - inset)
            lineTo(inset, size.height - reach / 2); lineTo(inset, size.height - reach)
        }
        onDrawWithContent {
            drawContent()
            drawPath(corners, color, style = Stroke(stroke))
            val progress = sweep()
            if (progress in 0f..<1f) {
                val y = size.height * progress
                drawLine(color, Offset(inset, y), Offset(size.width - inset, y), stroke)
            }
        }
    }

@Preview
@Composable
private fun SurfacePreview() {
    LensSpentTheme { LensPanel { LensHeader("November", subtitle = "Monthly spending") } }
}
