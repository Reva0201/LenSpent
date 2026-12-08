package org.umn.lensspent

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

private fun outline(name: String, draw: PathBuilder.() -> Unit): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).path(
        stroke = SolidColor(Color.Black), strokeLineWidth = 1.8f,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round, pathBuilder = draw
    ).build()

private val basket = outline("Groceries") {
    moveTo(4f, 10f); horizontalLineTo(20f); lineTo(18f, 18f); horizontalLineTo(6f); close()
    moveTo(8f, 10f); lineTo(11f, 5f)
    moveTo(16f, 10f); lineTo(13f, 5f)
    moveTo(10f, 13f); verticalLineTo(16f); moveTo(14f, 13f); verticalLineTo(16f)
}
private val utensils = outline("Dining") {
    moveTo(5f, 4f); verticalLineTo(9f); quadTo(5f, 11f, 7f, 11f)
    horizontalLineTo(9f); quadTo(11f, 11f, 11f, 9f); verticalLineTo(4f)
    moveTo(8f, 4f); verticalLineTo(20f)
    moveTo(18f, 4f); quadTo(14f, 7f, 14f, 13f); horizontalLineTo(18f); verticalLineTo(20f)
    moveTo(18f, 4f); verticalLineTo(13f)
}
private val bus = outline("Transport") {
    moveTo(7f, 4f); horizontalLineTo(17f); quadTo(20f, 4f, 20f, 7f)
    verticalLineTo(15f); quadTo(20f, 17f, 18f, 17f); horizontalLineTo(6f)
    quadTo(4f, 17f, 4f, 15f); verticalLineTo(7f); quadTo(4f, 4f, 7f, 4f)
    moveTo(4f, 10f); horizontalLineTo(20f)
    moveTo(7f, 17f); verticalLineTo(20f); moveTo(17f, 17f); verticalLineTo(20f)
}
private val bag = outline("Shopping") {
    moveTo(5f, 8f); horizontalLineTo(19f); lineTo(20f, 19f)
    quadTo(20f, 20f, 18f, 20f); horizontalLineTo(6f); quadTo(4f, 20f, 4f, 19f); close()
    moveTo(9f, 10f); verticalLineTo(7f); quadTo(9f, 4f, 12f, 4f)
    quadTo(15f, 4f, 15f, 7f); verticalLineTo(10f)
}
private val bill = outline("Bills") {
    moveTo(6f, 4f); horizontalLineTo(15f); lineTo(18f, 7f); verticalLineTo(20f)
    horizontalLineTo(6f); close()
    moveTo(9f, 10f); horizontalLineTo(15f); moveTo(9f, 14f); horizontalLineTo(15f)
}
private val cross = outline("Health") {
    moveTo(9f, 4f); horizontalLineTo(15f); verticalLineTo(9f); horizontalLineTo(20f)
    verticalLineTo(15f); horizontalLineTo(15f); verticalLineTo(20f); horizontalLineTo(9f)
    verticalLineTo(15f); horizontalLineTo(4f); verticalLineTo(9f); horizontalLineTo(9f); close()
}
private val play = outline("Entertainment") {
    moveTo(7f, 5f); horizontalLineTo(17f); quadTo(20f, 5f, 20f, 8f)
    verticalLineTo(16f); quadTo(20f, 19f, 17f, 19f); horizontalLineTo(7f)
    quadTo(4f, 19f, 4f, 16f); verticalLineTo(8f); quadTo(4f, 5f, 7f, 5f)
    moveTo(10f, 9f); lineTo(15f, 12f); lineTo(10f, 15f); close()
}
private val cap = outline("Education") {
    moveTo(3f, 9f); lineTo(12f, 4f); lineTo(21f, 9f); lineTo(12f, 14f); close()
    moveTo(6f, 11f); verticalLineTo(16f); quadTo(12f, 21f, 18f, 16f); verticalLineTo(11f)
}
private val other = outline("Other") {
    moveTo(5f, 12f); horizontalLineTo(6f)
    moveTo(11.5f, 12f); horizontalLineTo(12.5f)
    moveTo(18f, 12f); horizontalLineTo(19f)
}

/** Stable category keys retain distinct silhouettes independently of their stored colour. */
fun categoryIcon(iconKey: String): ImageVector = when (iconKey) {
    "groceries" -> basket
    "dining" -> utensils
    "transport" -> bus
    "shopping" -> bag
    "bills" -> bill
    "health" -> cross
    "entertainment" -> play
    "education" -> cap
    else -> other
}
