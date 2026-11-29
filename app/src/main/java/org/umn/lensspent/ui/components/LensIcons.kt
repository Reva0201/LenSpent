package org.umn.lensspent.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** A uniform etched stroke links capture, navigation and category symbols. */
internal fun lensGlyph(name: String, draw: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f)
        .path(stroke = SolidColor(Color.Black), strokeLineWidth = 2f, strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round, pathBuilder = draw)
        .build()

internal object LensIcons {
    val Scan = lensGlyph("Scan") {
        moveTo(3f, 8f); lineTo(3f, 5f); lineTo(5f, 3f); lineTo(8f, 3f)
        moveTo(16f, 3f); lineTo(19f, 3f); lineTo(21f, 5f); lineTo(21f, 8f)
        moveTo(21f, 16f); lineTo(21f, 19f); lineTo(19f, 21f); lineTo(16f, 21f)
        moveTo(8f, 21f); lineTo(5f, 21f); lineTo(3f, 19f); lineTo(3f, 16f)
        moveTo(7f, 12f); lineTo(17f, 12f)
    }
    val Add = lensGlyph("Add") { moveTo(12f, 5f); lineTo(12f, 19f); moveTo(5f, 12f); lineTo(19f, 12f) }
    val Trends = lensGlyph("Trends") {
        moveTo(3f, 19f); lineTo(21f, 19f)
        moveTo(6f, 15f); lineTo(6f, 11f); moveTo(12f, 15f); lineTo(12f, 6f)
        moveTo(18f, 15f); lineTo(18f, 9f)
    }
    val Settings = lensGlyph("Settings") {
        moveTo(4f, 6f); lineTo(20f, 6f); moveTo(4f, 12f); lineTo(20f, 12f); moveTo(4f, 18f); lineTo(20f, 18f)
        moveTo(8f, 4f); lineTo(8f, 8f); moveTo(16f, 10f); lineTo(16f, 14f); moveTo(11f, 16f); lineTo(11f, 20f)
    }
    val Insights = lensGlyph("Insights") {
        moveTo(12f, 3f); lineTo(14.5f, 9.5f); lineTo(21f, 12f)
        lineTo(14.5f, 14.5f); lineTo(12f, 21f); lineTo(9.5f, 14.5f)
        lineTo(3f, 12f); lineTo(9.5f, 9.5f); close()
    }
    val Gallery = lensGlyph("Gallery") {
        moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 19f); lineTo(4f, 19f); close()
        moveTo(5f, 16f); lineTo(10f, 11f); lineTo(13f, 14f); lineTo(16f, 12f); lineTo(19f, 15f)
    }
    val Lens = lensGlyph("Switch lens") {
        moveTo(5f, 9f); lineTo(8f, 6f); lineTo(16f, 6f); lineTo(19f, 9f)
        moveTo(15f, 9f); lineTo(19f, 9f); lineTo(19f, 5f)
        moveTo(19f, 15f); lineTo(16f, 18f); lineTo(8f, 18f); lineTo(5f, 15f)
        moveTo(9f, 15f); lineTo(5f, 15f); lineTo(5f, 19f)
    }
    val Check = lensGlyph("Confirmed") { moveTo(5f, 12f); lineTo(10f, 17f); lineTo(19f, 7f) }
}
