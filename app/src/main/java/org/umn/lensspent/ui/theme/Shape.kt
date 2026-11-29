package org.umn.lensspent.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Clipped fields are readouts. Rounded surfaces group related controls. Capsules can be operated. */
object LensShape {
    val panel = CutCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 24.dp, bottomStart = 24.dp)
    val field = RoundedCornerShape(20.dp)
    val sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val capsule = CircleShape
}

val LensSpentShapes = Shapes(
    extraSmall = LensShape.field, small = LensShape.field, medium = LensShape.field,
    large = LensShape.panel, extraLarge = LensShape.sheet
)
