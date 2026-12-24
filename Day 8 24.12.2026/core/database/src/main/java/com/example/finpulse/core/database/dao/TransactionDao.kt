package com.example.finpulse.core.database.dao

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.example.finpulse.core.database.entity.TransactionEntity
import com.example.finpulse.core.model.SyncStatus
import com.example.finpulse.core.model.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE syncStatus != 'DELETED' ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecentTransactions(limit: Int = 5): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE syncStatus != 'DELETED' AND timestamp BETWEEN :startTime AND :endTime ORDER BY timestamp DESC")
    fun observeTransactionsInRange(startTime: Long, endTime: Long): Flow<List<TransactionEntity>>

    @Query(
        """
        SELECT * FROM transactions 
        WHERE syncStatus != 'DELETED'
        AND (:query = '' OR note LIKE '%' || :query || '%')
        AND (:accountId IS NULL OR accountId = :accountId)
        AND (:categoryId IS NULL OR categoryId = :categoryId)
        ORDER BY timestamp DESC
        """
    )
    fun pagingTransactions(
        query: String = "",
        accountId: String? = null,
        categoryId: String? = null
    ): PagingSource<Int, TransactionEntity>

    @Query("SELECT * FROM transactions WHERE syncStatus != 'SYNCED'")
    suspend fun getUnsyncedTransactions(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :transactionId")
    suspend fun getTransactionById(transactionId: String): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: TransactionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Query("UPDATE transactions SET syncStatus = :status WHERE id = :transactionId")
    suspend fun updateSyncStatus(transactionId: String, status: SyncStatus)

    @Query("UPDATE accounts SET balance = balance + :delta WHERE id = :accountId")
    suspend fun updateAccountBalance(accountId: String, delta: Long)

    @Transaction
    suspend fun addTransactionAndRecalculateBalance(transaction: TransactionEntity) {
        insertTransaction(transaction)
        val delta = when (transaction.type) {
            TransactionType.INCOME -> transaction.amount
            TransactionType.EXPENSE -> -transaction.amount
            TransactionType.TRANSFER -> -transaction.amount
        }
        updateAccountBalance(transaction.accountId, delta)
    }

    @Transaction
    suspend fun deleteTransactionAndRevertBalance(transaction: TransactionEntity) {
        updateSyncStatus(transaction.id, SyncStatus.DELETED)
        val revertDelta = when (transaction.type) {
            TransactionType.INCOME -> -transaction.amount
            TransactionType.EXPENSE -> transaction.amount
            TransactionType.TRANSFER -> transaction.amount
        }
        updateAccountBalance(transaction.accountId, revertDelta)
    }
}
