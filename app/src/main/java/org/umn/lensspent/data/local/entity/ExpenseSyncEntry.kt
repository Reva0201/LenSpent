package org.umn.lensspent.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "expense_sync")
data class ExpenseSyncEntry(
    @PrimaryKey val localId: Long,
    val remoteId: String,
    val revision: Long,
    val pending: Boolean
)

data class PendingExpense(
    val entry: ExpenseSyncEntry,
    val expense: TransactionEntity?
)
