package org.umn.lensspent

import androidx.compose.ui.graphics.vector.ImageVector
import org.umn.lensspent.ui.components.lensGlyph

private val categoryIcons = mapOf(
    "groceries" to lensGlyph("Groceries") {
        moveTo(4f, 10f); lineTo(20f, 10f); lineTo(18f, 19f); lineTo(6f, 19f); close()
        moveTo(8f, 10f); lineTo(11f, 5f); moveTo(16f, 10f); lineTo(13f, 5f)
    },
    "dining" to lensGlyph("Dining") {
        moveTo(5f, 4f); lineTo(5f, 10f); lineTo(11f, 10f); lineTo(11f, 4f)
        moveTo(8f, 4f); lineTo(8f, 20f)
        moveTo(18f, 20f); lineTo(18f, 4f); lineTo(14f, 12f); lineTo(18f, 12f)
    },
    "transport" to lensGlyph("Transport") {
        moveTo(4f, 15f); lineTo(4f, 7f); lineTo(7f, 4f); lineTo(17f, 4f)
        lineTo(20f, 7f); lineTo(20f, 15f); lineTo(17f, 17f); lineTo(7f, 17f); close()
        moveTo(4f, 10f); lineTo(20f, 10f); moveTo(8f, 17f); lineTo(6f, 20f)
        moveTo(16f, 17f); lineTo(18f, 20f)
    },
    "shopping" to lensGlyph("Shopping") {
        moveTo(5f, 8f); lineTo(19f, 8f); lineTo(20f, 20f); lineTo(4f, 20f); close()
        moveTo(9f, 10f); lineTo(9f, 5f); lineTo(15f, 5f); lineTo(15f, 10f)
    },
    "bills" to lensGlyph("Bills") {
        moveTo(6f, 4f); lineTo(15f, 4f); lineTo(18f, 7f); lineTo(18f, 20f)
        lineTo(6f, 20f); close(); moveTo(9f, 11f); lineTo(15f, 11f)
        moveTo(9f, 15f); lineTo(15f, 15f)
    },
    "health" to lensGlyph("Health") {
        moveTo(9f, 4f); lineTo(15f, 4f); lineTo(15f, 9f); lineTo(20f, 9f)
        lineTo(20f, 15f); lineTo(15f, 15f); lineTo(15f, 20f); lineTo(9f, 20f)
        lineTo(9f, 15f); lineTo(4f, 15f); lineTo(4f, 9f); lineTo(9f, 9f); close()
    },
    "entertainment" to lensGlyph("Entertainment") {
        moveTo(5f, 5f); lineTo(19f, 5f); lineTo(19f, 19f); lineTo(5f, 19f); close()
        moveTo(10f, 9f); lineTo(15f, 12f); lineTo(10f, 15f); close()
    },
    "education" to lensGlyph("Education") {
        moveTo(3f, 8f); lineTo(12f, 4f); lineTo(21f, 8f); lineTo(12f, 12f); close()
        moveTo(7f, 10f); lineTo(7f, 17f); lineTo(12f, 20f); lineTo(17f, 17f); lineTo(17f, 10f)
    },
    "other" to lensGlyph("Other") {
        moveTo(12f, 4f); lineTo(20f, 12f); lineTo(12f, 20f); lineTo(4f, 12f); close()
        moveTo(10f, 12f); lineTo(14f, 12f)
    }
)

fun categoryIcon(iconKey: String): ImageVector = categoryIcons[iconKey] ?: categoryIcons.getValue("other")
