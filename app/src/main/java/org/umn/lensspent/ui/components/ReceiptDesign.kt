package org.umn.lensspent.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.umn.lensspent.R
import kotlin.math.roundToInt

/** A thermal receipt's torn edge, sized in dp so it stays fine on large displays. */
internal object ReceiptPaperShape : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val toothWidth = with(density) { 12.dp.toPx() }
        val toothDepth = with(density) { 5.dp.toPx() }.coerceAtMost(size.height)
        val toothCount = (size.width / toothWidth).roundToInt().coerceAtLeast(1)
        val pitch = size.width / toothCount
        val bottom = size.height - toothDepth
        return Outline.Generic(Path().apply {
            moveTo(0f, 0f)
            lineTo(0f, bottom)
            repeat(toothCount) { tooth ->
                lineTo(pitch * (tooth + 0.5f), size.height)
                lineTo(pitch * (tooth + 1), bottom)
            }
            lineTo(size.width, 0f)
            close()
        })
    }
}

@Composable
internal fun Perforation(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(1.dp)) {
        drawLine(
            color = color,
            start = Offset(0f, center.y),
            end = Offset(size.width, center.y),
            strokeWidth = size.height,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))
        )
    }
}

@Composable
internal fun ReceiptArtwork(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.receipt_scan_teal),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
    )
}
