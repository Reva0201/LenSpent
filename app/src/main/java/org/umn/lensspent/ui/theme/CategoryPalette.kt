package org.umn.lensspent.ui.theme

import android.graphics.Color as AndroidColor
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import org.umn.lensspent.data.model.Category

/** Seeds define distinct hues. Existing custom colours remain on their own category rows. */
object CategoryPalette {
    val Groceries = Color(0xFF24734E)
    val Dining = Color(0xFF9F4E3C)
    val Transport = Color(0xFF286C9F)
    val Shopping = Color(0xFF8D4B7E)
    val Bills = Color(0xFF6153A2)
    val Health = Color(0xFFA44669)
    val Entertainment = Color(0xFF3D7780)
    val Education = Color(0xFF655A45)
    val Other = Color(0xFF59686C)

    private val seeds = mapOf(
        "groceries" to Triple(0xFF4E8C61, Groceries, Color(0xFF81D6A6)),
        "dining" to Triple(0xFFC2704F, Dining, Color(0xFFFFB296)),
        "transport" to Triple(0xFF4A7FA8, Transport, Color(0xFFA6D2F9)),
        "shopping" to Triple(0xFF8A5E9E, Shopping, Color(0xFFE7ACE0)),
        "bills" to Triple(0xFFC08A3E, Bills, Color(0xFFBCB1F9)),
        "health" to Triple(0xFFB65C5C, Health, Color(0xFFFAB1CC)),
        "entertainment" to Triple(0xFF3E8C8C, Entertainment, Color(0xFF9FD5DF)),
        "education" to Triple(0xFF6B6BA8, Education, Color(0xFFD6C5A9)),
        "other" to Triple(0xFF6E7F8C, Other, Color(0xFFB8CDD1))
    )

    fun forScheme(category: Category, dark: Boolean): Color {
        val raw = runCatching { Color(AndroidColor.parseColor(category.colorHex)) }.getOrNull()
        val seed = seeds[category.iconKey]
        return when {
            seed != null && (raw == null || raw == Color(seed.first) || raw == seed.second) ->
                if (dark) seed.third else seed.second
            raw != null -> forScheme(raw, dark)
            else -> forScheme(Other, dark)
        }
    }

    fun forScheme(color: Color, dark: Boolean): Color =
        if (dark) lerp(color, Color(0xFFEAF4F5), 0.32f) else color
}
