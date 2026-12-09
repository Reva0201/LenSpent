package org.umn.lensspent.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * A correction the user asked the app to remember for one merchant.
 *
 * Keyed by [merchantKey], the normalized OCR merchant name - not by the corrected name, because the
 * name is what changes and the key is how the next scan finds the row again. Re-scanning the same shop
 * produces the same OCR text far more reliably than it produces the same correction.
 *
 * Only the two things a user actually corrects are stored: the merchant they meant, and the category
 * they filed it under. Deliberately **not** the amount or the date: a shop's total changes every visit,
 * and applying last week's amount to this week's receipt would be inventing spending.
 *
 * [correctedMerchant] is nullable because a user can fix the category without touching the name, and
 * [categoryId] is nullable because the reverse is true. Both null is a no-op row, which the repository
 * never writes.
 */
@Entity(tableName = "merchant_corrections")
data class MerchantCorrectionEntity(
    @PrimaryKey val merchantKey: String,
    /** The merchant name the user typed, or null when only the category was corrected. */
    val correctedMerchant: String? = null,
    /** The category row the user chose, or null when only the name was corrected. */
    val categoryId: Long? = null,
    /** When the correction was last saved, so the newest answer wins if a merchant is corrected twice. */
    val updatedAt: Long = System.currentTimeMillis()
)
