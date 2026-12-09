package org.umn.lensspent.data.model

/**
 * A correction the user asked the app to remember for one merchant.
 *
 * A domain type rather than the Room entity so the review screen never sees a table row. [merchantKey]
 * is the normalized OCR name the correction is filed under; [correctedMerchant] and [categoryId] are
 * the two things the user can correct, and either may be absent if only the other was changed.
 */
data class MerchantCorrection(
    val merchantKey: String,
    /** What the merchant should be called, or null when only the category was corrected. */
    val correctedMerchant: String? = null,
    /** The category row the user chose, or null when only the name was corrected. */
    val categoryId: Long? = null
) {
    /** True when this row would actually change something; a correction with neither field is not one. */
    val isMeaningful: Boolean get() = correctedMerchant != null || categoryId != null
}
