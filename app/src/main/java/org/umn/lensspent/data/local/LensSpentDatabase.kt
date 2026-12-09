package org.umn.lensspent.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import org.umn.lensspent.data.local.entity.CaptureEntity
import org.umn.lensspent.data.local.entity.CategoryEntity
import org.umn.lensspent.data.local.entity.TransactionEntity
import org.umn.lensspent.data.local.entity.ExpenseSyncEntry
import org.umn.lensspent.data.local.entity.MerchantCorrectionEntity

/**
 * The app's only source of truth. Everything runs offline against this file; nothing here depends on
 * the network, which is what lets the capture -> confirm -> save loop work in airplane mode.
 *
 * Schemas are exported to `app/schemas` so every future version bump is reviewable.
 */
@Database(
    entities = [
        CategoryEntity::class,
        TransactionEntity::class,
        CaptureEntity::class,
        ExpenseSyncEntry::class,
        MerchantCorrectionEntity::class
    ],
    version = 3,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class LensSpentDatabase : RoomDatabase() {

    abstract fun transactionDao(): TransactionDao

    abstract fun categoryDao(): CategoryDao

    abstract fun captureDao(): CaptureDao

    abstract fun merchantCorrectionDao(): MerchantCorrectionDao

    companion object {
        const val Name = "lensspent.db"

        val Migration1To2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS expense_sync (" +
                        "localId INTEGER NOT NULL PRIMARY KEY, remoteId TEXT NOT NULL, " +
                        "revision INTEGER NOT NULL, pending INTEGER NOT NULL)"
                )
            }
        }

        /**
         * Adds remembered OCR corrections. Additive only: no existing table is touched, so a ledger
         * written before this migration keeps every row, and a correction is simply absent until the
         * user opts into one.
         */
        val Migration2To3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS merchant_corrections (" +
                        "merchantKey TEXT NOT NULL PRIMARY KEY, " +
                        "correctedMerchant TEXT, " +
                        "categoryId INTEGER, " +
                        "updatedAt INTEGER NOT NULL)"
                )
            }
        }
    }
}
