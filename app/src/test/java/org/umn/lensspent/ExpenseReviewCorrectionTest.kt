package org.umn.lensspent

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.umn.lensspent.data.model.Category

/**
 * What the review sheet decides to remember, and what it offers to remember at all.
 *
 * The rule has three parts that are easy to get separately wrong: the offer must not appear when
 * nothing was corrected, the correction must be filed under what OCR read rather than what the user
 * typed, and the two halves - name and category - must be independently optional.
 */
class ExpenseReviewCorrectionTest {

    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")

    private val food = Category(id = 7L, name = "Food", iconKey = "dining", colorHex = "#FF7043")
    private val shopping = Category(id = 8L, name = "Shopping", iconKey = "shopping", colorHex = "#8A5E9E")

    private fun editing(
        merchant: String = "Alfamrt Serpong",
        ocrMerchant: String = "Alfamrt Serpong",
        selectedCategoryId: Long? = food.id,
        suggestedCategoryId: Long? = food.id,
        remember: Boolean = true
    ) = ExpenseReviewUiState.Editing(
        captureId = 1L,
        imageUri = "content://media/external/images/media/1",
        merchant = merchant,
        amountText = "43200",
        categories = listOf(food, shopping),
        selectedCategoryId = selectedCategoryId,
        occurredAt = LocalDate.of(2026, 12, 9).atTime(9, 0).atZone(zone).toInstant().toEpochMilli(),
        selectedDate = LocalDate.of(2026, 12, 9),
        today = LocalDate.of(2026, 12, 9),
        ocrMerchant = ocrMerchant,
        suggestedCategoryId = suggestedCategoryId,
        rememberCorrection = remember
    )

    @Test
    fun `an untouched draft offers no correction, because there is nothing to correct`() {
        val state = editing()

        assertFalse(state.hasCorrectedSomething)
    }

    @Test
    fun `fixing the merchant counts, and is filed under what OCR read`() {
        val state = editing(merchant = "Alfamart Serpong")

        assertTrue(state.hasCorrectedSomething)
        // The key is the OCR text, not the correction: that is the string the next scan will produce.
        assertEquals("alfamrt serpong", state.correctionKey)
        assertEquals("Alfamart Serpong", state.correctedMerchantOrNull)
        assertNull(state.correctedCategoryOrNull)
    }

    @Test
    fun `changing the category alone counts, and remembers no merchant`() {
        val state = editing(selectedCategoryId = shopping.id)

        assertTrue(state.hasCorrectedSomething)
        assertEquals(shopping.id, state.correctedCategoryOrNull)
        assertNull(state.correctedMerchantOrNull)
    }

    /**
     * Case and spacing are exactly what OCR gets wrong, so a "fix" that only changes those is not a
     * correction - remembering it would teach the app a name it already produces.
     */
    @Test
    fun `a change that is only case or spacing is not treated as a correction`() {
        val state = editing(merchant = "ALFAMRT   SERPONG")

        assertFalse(state.hasCorrectedSomething)
        assertNull(state.correctedMerchantOrNull)
    }

    @Test
    fun `both fields can be corrected together`() {
        val state = editing(merchant = "Alfamart Serpong", selectedCategoryId = shopping.id)

        assertEquals("Alfamart Serpong", state.correctedMerchantOrNull)
        assertEquals(shopping.id, state.correctedCategoryOrNull)
    }

    @Test
    fun `with no OCR merchant read there is nothing to file a correction under`() {
        val state = editing(merchant = "Typed By Hand", ocrMerchant = "")

        assertFalse(state.hasCorrectedSomething)
        assertEquals("", state.correctionKey)
    }

    /** The opt-in defaults to off: remembering is a choice the user makes, not one made for them. */
    @Test
    fun `remembering is off until the user turns it on`() {
        val fresh = ExpenseReviewUiState.Editing(
            captureId = 1L, imageUri = "x", merchant = "A", amountText = "1000",
            categories = listOf(food), selectedCategoryId = food.id,
            occurredAt = 0L, selectedDate = LocalDate.of(2026, 12, 9),
            today = LocalDate.of(2026, 12, 9),
            ocrMerchant = "A", suggestedCategoryId = food.id
        )

        assertFalse(fresh.rememberCorrection)
    }
}
