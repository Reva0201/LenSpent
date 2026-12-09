package org.umn.lensspent

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.umn.lensspent.data.local.DefaultCategories
import org.umn.lensspent.data.local.LensSpentDatabase
import org.umn.lensspent.data.local.entity.TransactionEntity

@RunWith(AndroidJUnit4::class)
class ExpenseSyncRoomTest {
    @Test
    fun retriesPreservePendingEditsAndPullAppliesTheServerRevision() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = Room.inMemoryDatabaseBuilder(context, LensSpentDatabase::class.java).build()
        try {
            database.categoryDao().insertAll(DefaultCategories)
            val dao = database.transactionDao()
            val sample = TransactionEntity(merchant = "Test", amount = 12_000, categoryId = 1, occurredAt = 66)
            val id = dao.addExpense(sample, queueForSync = true)
            val first = checkNotNull(dao.nextPendingExpense()).entry
            dao.editExpense(id, "Edited offline", 13_000, 1, 66, null)
            dao.acknowledgeExpense(id, first.revision)
            dao.mergeRemoteExpense(first.remoteId, first.revision, sample)
            val edited = checkNotNull(dao.nextPendingExpense())
            assertEquals(first.remoteId, edited.entry.remoteId)
            assertEquals(2L, edited.entry.revision)
            assertEquals("Edited offline", edited.expense?.merchant)

            dao.acknowledgeExpense(id, edited.entry.revision)
            dao.mergeRemoteExpense(first.remoteId, 2, sample.copy(merchant = "Accepted by server"))
            assertEquals("Accepted by server", dao.findById(id)?.merchant)

            dao.deleteExpense(id)
            val deletion = checkNotNull(dao.nextPendingExpense())
            assertNull(deletion.expense)
            assertEquals(3L, deletion.entry.revision)
            dao.acknowledgeExpense(id, deletion.entry.revision)
            dao.mergeRemoteExpense(first.remoteId, 2, sample)
            assertNull(dao.findById(id))

            val received = UUID.randomUUID().toString()
            dao.mergeRemoteExpense(received, 1, sample)
            dao.mergeRemoteExpense(received, 1, sample)
            assertEquals(1, dao.observeRecent(10).first().size)
            dao.mergeRemoteExpense(received, 2, null)
            assertEquals(0, dao.observeRecent(10).first().size)
            assertEquals(0, dao.observePendingCount().first())
        } finally {
            database.close()
        }
    }
}
