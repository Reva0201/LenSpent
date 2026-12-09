package org.umn.lensspent.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import org.umn.lensspent.data.local.entity.MerchantCorrectionEntity

/**
 * Remembered OCR corrections.
 *
 * One row per normalized merchant name. [upsert] replaces rather than merging on purpose: when the user
 * corrects the same shop twice, the second answer is the one they mean, and a merge could leave a stale
 * corrected name paired with a fresh category.
 */
@Dao
interface MerchantCorrectionDao {

    /** The correction filed under [merchantKey], or null when this shop has never been corrected. */
    @Query("SELECT * FROM merchant_corrections WHERE merchantKey = :merchantKey LIMIT 1")
    suspend fun find(merchantKey: String): MerchantCorrectionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(correction: MerchantCorrectionEntity)

    @Query("DELETE FROM merchant_corrections WHERE merchantKey = :merchantKey")
    suspend fun delete(merchantKey: String)

    /** Every remembered correction, newest first, for the settings list. */
    @Query("SELECT * FROM merchant_corrections ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<MerchantCorrectionEntity>>
}
