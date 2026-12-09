package org.umn.lensspent.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import org.umn.lensspent.data.local.entity.ExpenseSyncEntry
import org.umn.lensspent.data.local.entity.PendingExpense
import org.umn.lensspent.data.local.entity.TransactionEntity
import java.util.UUID

/**
 * Transaction queries.
 *
 * Every read is a [Flow] so the dashboard, the charts and the history list all repaint themselves the
 * moment a row changes - including while a capture is still being confirmed.
 */
@Dao
abstract class TransactionDao {

    @Query("SELECT * FROM transactions ORDER BY occurredAt DESC, id DESC LIMIT :limit")
    abstract fun observeRecent(limit: Int): Flow<List<TransactionEntity>>

    @Query(
        "SELECT * FROM transactions WHERE occurredAt >= :from AND occurredAt < :to " +
            "ORDER BY occurredAt DESC, id DESC"
    )
    abstract fun observeBetween(from: Long, to: Long): Flow<List<TransactionEntity>>

    @Query(
        "SELECT COALESCE(SUM(amount), 0) FROM transactions " +
            "WHERE occurredAt >= :from AND occurredAt < :to"
    )
    abstract fun observeSumBetween(from: Long, to: Long): Flow<Long>

    @Insert
    protected abstract suspend fun insert(entity: TransactionEntity): Long

    @Insert
    protected abstract suspend fun insertSyncEntry(entry: ExpenseSyncEntry)

    @Transaction
    open suspend fun addExpense(entity: TransactionEntity, queueForSync: Boolean): Long {
        val id = insert(entity)
        if (queueForSync) {
            insertSyncEntry(ExpenseSyncEntry(id, UUID.randomUUID().toString(), 1, pending = true))
        }
        return id
    }

    /**
     * Updates only the user-editable columns on purpose: rewriting the whole row would reset
     * `createdAt` to "now" and quietly destroy the audit trail of when the expense was recorded.
     */
    @Query(
        "UPDATE transactions SET merchant = :merchant, amount = :amount, categoryId = :categoryId, " +
            "occurredAt = :occurredAt, note = :note WHERE id = :id"
    )
    protected abstract suspend fun updateFields(
        id: Long,
        merchant: String,
        amount: Long,
        categoryId: Long,
        occurredAt: Long,
        note: String?
    ): Int

    @Transaction
    open suspend fun editExpense(
        id: Long,
        merchant: String,
        amount: Long,
        categoryId: Long,
        occurredAt: Long,
        note: String?
    ) {
        if (updateFields(id, merchant, amount, categoryId, occurredAt, note) > 0) markPending(id)
    }

    @Query("DELETE FROM transactions WHERE id = :id")
    protected abstract suspend fun deleteById(id: Long): Int

    @Transaction
    open suspend fun deleteExpense(id: Long) {
        if (deleteById(id) > 0) markPending(id)
    }

    @Query("UPDATE expense_sync SET revision = revision + 1, pending = 1 WHERE localId = :id")
    protected abstract suspend fun markPending(id: Long)

    @Query("SELECT COUNT(*) FROM expense_sync WHERE pending = 1")
    abstract fun observePendingCount(): Flow<Int>

    @Query("SELECT localId FROM expense_sync WHERE pending = 1")
    abstract fun observePendingIds(): Flow<List<Long>>

    @Query("SELECT * FROM expense_sync WHERE pending = 1 ORDER BY localId LIMIT 1")
    protected abstract suspend fun firstPendingEntry(): ExpenseSyncEntry?

    @Transaction
    open suspend fun nextPendingExpense(): PendingExpense? {
        val entry = firstPendingEntry() ?: return null
        return PendingExpense(entry, findById(entry.localId))
    }

    @Query("UPDATE expense_sync SET pending = 0 WHERE localId = :id AND revision = :revision")
    abstract suspend fun acknowledgeExpense(id: Long, revision: Long)

    @Query("SELECT * FROM expense_sync WHERE remoteId = :remoteId LIMIT 1")
    protected abstract suspend fun findSyncEntry(remoteId: String): ExpenseSyncEntry?

    @Update
    protected abstract suspend fun updateSyncEntry(entry: ExpenseSyncEntry)

    @Query("SELECT id FROM categories WHERE id = :requestedId OR iconKey = 'other' ORDER BY id = :requestedId DESC LIMIT 1")
    protected abstract suspend fun resolveRemoteCategory(requestedId: Long): Long?

    @Transaction
    open suspend fun mergeRemoteExpense(remoteId: String, revision: Long, expense: TransactionEntity?) {
        val entry = findSyncEntry(remoteId)
        if (entry != null && (entry.pending || entry.revision > revision)) return

        if (expense == null) {
            if (entry != null) {
                deleteById(entry.localId)
                if (entry.revision < revision) updateSyncEntry(entry.copy(revision = revision))
            }
            return
        }

        val categoryId = checkNotNull(resolveRemoteCategory(expense.categoryId))
        val current = entry?.let { findById(it.localId) }
        if (current == null) {
            val id = insert(expense.copy(id = entry?.localId ?: 0L, categoryId = categoryId))
            if (entry == null) insertSyncEntry(ExpenseSyncEntry(id, remoteId, revision, pending = false))
        } else {
            val merged = current.copy(
                merchant = expense.merchant, amount = expense.amount, categoryId = categoryId,
                occurredAt = expense.occurredAt, note = expense.note
            )
            if (merged != current) {
                updateFields(current.id, merged.merchant, merged.amount, merged.categoryId, merged.occurredAt, merged.note)
            }
        }
        if (entry != null && entry.revision < revision) updateSyncEntry(entry.copy(revision = revision))
    }

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    abstract suspend fun findById(id: Long): TransactionEntity?

    /**
     * Every row with [amount] on the day described by [dayStart] and [dayEnd].
     *
     * A list rather than one row because the merchant comparison is left to Kotlin: names are stored as
     * typed, and SQLite's `NOCASE` only folds ASCII. The set here is tiny - one price on one day - so
     * the cost of comparing a few names is nothing next to an expression index.
     *
     * Newest first, so a genuine repeat purchase warns about the most recent one.
     */
    @Query(
        "SELECT * FROM transactions " +
            "WHERE amount = :amount AND occurredAt >= :dayStart AND occurredAt < :dayEnd " +
            "ORDER BY occurredAt DESC, id DESC"
    )
    abstract suspend fun findSameAmountThatDay(
        amount: Long,
        dayStart: Long,
        dayEnd: Long
    ): List<TransactionEntity>


    /** How many rows still reference a capture; used before deleting the capture row. */
    @Query("SELECT COUNT(*) FROM transactions WHERE captureId = :captureId")
    abstract suspend fun countForCapture(captureId: Long): Int

    /** Detaches every row from its capture, for the "remove receipt data" action. */
    @Query("UPDATE transactions SET captureId = NULL")
    abstract suspend fun clearCaptureLinks()

    /**
     * One row, observed.
     *
     * Emits null once the row is deleted, which is what lets the detail screen tell "still loading" from
     * "no longer here" instead of showing a stale copy of an expense the user just removed.
     */
    @Query("SELECT * FROM transactions WHERE id = :id")
    abstract fun observeById(id: Long): Flow<TransactionEntity?>
}
