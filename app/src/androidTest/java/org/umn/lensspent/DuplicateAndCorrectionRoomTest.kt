package org.umn.lensspent

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import android.content.Context
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.umn.lensspent.data.local.DefaultCategories
import org.umn.lensspent.data.local.LensSpentDatabase
import org.umn.lensspent.data.local.entity.MerchantCorrectionEntity
import org.umn.lensspent.data.local.entity.TransactionEntity
import org.umn.lensspent.data.repository.OfflineTransactionRepository

/**
 * Both new features against the real database.
 *
 * The unit tests pin the decisions; these pin the two things only SQLite can answer: that a duplicate
 * query actually finds the row it should on a real day boundary, and that the correction table survives
 * a migration from the version that shipped before it - which is what makes this non-destructive.
 */
@RunWith(AndroidJUnit4::class)
class DuplicateAndCorrectionRoomTest {

    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")

    private fun millis(date: LocalDate, hour: Int): Long =
        date.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun duplicateQueryFindsTheSameShopSamePriceSameDay() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, LensSpentDatabase::class.java).build()
        try {
            database.categoryDao().insertAll(DefaultCategories)
            val repository = repository(database)
            val day = LocalDate.of(2026, 12, 9)

            repository.addTransaction(
                merchant = "Alfamart Serpong",
                amount = 43_200L,
                categoryId = 1L,
                occurredAt = millis(day, 9)
            )

            // Same shop, different case and spacing: the key is what makes this a match.
            val match = repository.findPossibleDuplicate(
                merchant = "  ALFAMART   serpong ",
                amount = 43_200L,
                occurredAt = millis(day, 18)
            )

            assertNotNull(match)
            assertEquals(43_200L, match?.amount)
        } finally {
            database.close()
        }
    }

    @Test
    fun aDifferentPriceOrDayIsNotADuplicate() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, LensSpentDatabase::class.java).build()
        try {
            database.categoryDao().insertAll(DefaultCategories)
            val repository = repository(database)
            val day = LocalDate.of(2026, 12, 9)
            repository.addTransaction("Alfamart", 43_200L, 1L, millis(day, 9))

            assertNull(
                "another price is another purchase",
                repository.findPossibleDuplicate("Alfamart", 50_000L, millis(day, 9))
            )
            assertNull(
                "another day is another purchase",
                repository.findPossibleDuplicate("Alfamart", 43_200L, millis(day.plusDays(1), 9))
            )
            assertNull(
                "another shop is another purchase",
                repository.findPossibleDuplicate("Indomaret", 43_200L, millis(day, 9))
            )
        } finally {
            database.close()
        }
    }

    /** Midnight is the interesting boundary: two receipts either side of it are two different days. */
    @Test
    fun theDayWindowEndsAtLocalMidnight() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, LensSpentDatabase::class.java).build()
        try {
            database.categoryDao().insertAll(DefaultCategories)
            val repository = repository(database)
            val day = LocalDate.of(2026, 12, 9)
            repository.addTransaction("Alfamart", 43_200L, 1L, millis(day, 23))

            // 23:59 the same day still matches; 00:00 the next does not.
            assertNotNull(repository.findPossibleDuplicate("Alfamart", 43_200L, millis(day, 23)))
            assertNull(
                repository.findPossibleDuplicate("Alfamart", 43_200L, millis(day.plusDays(1), 0))
            )
        } finally {
            database.close()
        }
    }

    @Test
    fun aCorrectionRoundTripsAndCanBeForgotten() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, LensSpentDatabase::class.java).build()
        try {
            database.categoryDao().insertAll(DefaultCategories)
            val repository = repository(database)

            repository.rememberMerchantCorrection(
                merchant = "Alfamrt Serpong",
                correctedMerchant = "Alfamart Serpong",
                categoryId = 2L
            )

            val found = repository.findMerchantCorrection("alfamrt  serpong")
            assertEquals("Alfamart Serpong", found?.correctedMerchant)
            assertEquals(2L, found?.categoryId)

            // Re-filing replaces rather than duplicating: one row per shop.
            repository.rememberMerchantCorrection("Alfamrt Serpong", "Alfamart", 3L)
            assertEquals(1, repository.observeMerchantCorrections().first().size)
            assertEquals(3L, repository.findMerchantCorrection("Alfamrt Serpong")?.categoryId)

            repository.forgetMerchantCorrection("Alfamrt Serpong")
            assertNull(repository.findMerchantCorrection("Alfamrt Serpong"))
            assertTrue(repository.observeMerchantCorrections().first().isEmpty())
        } finally {
            database.close()
        }
    }

    /** A correction with neither a name nor a category would be a row that changes nothing. */
    @Test
    fun anEmptyCorrectionIsNotStored() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, LensSpentDatabase::class.java).build()
        try {
            database.categoryDao().insertAll(DefaultCategories)
            val repository = repository(database)

            repository.rememberMerchantCorrection("Alfamart", null, null)

            assertNull(repository.findMerchantCorrection("Alfamart"))
        } finally {
            database.close()
        }
    }

    /**
     * The migration the feature actually ships: a v2 ledger opens on v3 with its rows and its new table.
     *
     * The v2 fixture is made by letting Room create the current schema, then removing what this
     * migration adds and resetting the version - so every *other* table is exactly what Room expects,
     * and the only difference between the fixture and a real v2 install is the table under test. Hand-
     * writing the other DDL was the first attempt and it failed on schema details that had nothing to do
     * with this migration.
     */
    @Test
    fun migratingFromTwoKeepsTheLedgerAndAddsTheCorrectionTable() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "migration-test.db"
        context.deleteDatabase(name)

        // 1. A correct schema, built by Room, with one expense in it.
        val current = Room.databaseBuilder(context, LensSpentDatabase::class.java, name).build()
        runBlocking {
            current.categoryDao().insertAll(DefaultCategories)
            current.transactionDao().addExpense(
                TransactionEntity(merchant = "Alfamart", amount = 38_000L, categoryId = 1L, occurredAt = 1L),
                queueForSync = false
            )
        }
        current.close()

        // 2. Turn it into the shape a v2 install had: no correction table, and version 2.
        val file = context.getDatabasePath(name)
        val raw = android.database.sqlite.SQLiteDatabase.openDatabase(
            file.path, null, android.database.sqlite.SQLiteDatabase.OPEN_READWRITE
        )
        raw.execSQL("DROP TABLE IF EXISTS merchant_corrections")
        raw.execSQL("PRAGMA user_version = 2")
        raw.close()

        // 3. Open through Room, which runs the shipped migration on the way to version 3.
        val database = Room.databaseBuilder(context, LensSpentDatabase::class.java, name)
            .addMigrations(LensSpentDatabase.Migration1To2)
            .addMigrations(LensSpentDatabase.Migration2To3)
            .build()
        try {
            val existing = runBlocking { database.transactionDao().findById(1L) }
            assertEquals("the pre-existing expense survives the migration", "Alfamart", existing?.merchant)
            assertEquals(38_000L, existing?.amount)

            runBlocking {
                database.merchantCorrectionDao().upsert(
                    MerchantCorrectionEntity("alfamart", correctedMerchant = "Alfamart")
                )
                assertEquals(
                    "the new table is usable after the migration",
                    "Alfamart",
                    database.merchantCorrectionDao().find("alfamart")?.correctedMerchant
                )
            }
        } finally {
            database.close()
            context.deleteDatabase(name)
        }
    }

    private fun repository(database: LensSpentDatabase) = OfflineTransactionRepository(
        transactionDao = database.transactionDao(),
        categoryDao = database.categoryDao(),
        captureDao = database.captureDao(),
        correctionDao = database.merchantCorrectionDao(),
        zone = zone
    )
}
