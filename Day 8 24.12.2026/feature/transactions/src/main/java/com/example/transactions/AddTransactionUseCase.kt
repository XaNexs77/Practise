package com.example.transactions

import com.example.finpulse.core.database.dao.TransactionDao
import com.example.finpulse.core.database.entity.toEntity
import com.example.finpulse.core.model.SyncStatus
import com.example.finpulse.core.model.Transaction
import com.example.finpulse.core.model.TransactionType
import java.util.UUID
import javax.inject.Inject

class AddTransactionUseCase @Inject constructor(
    private val transactionDao: TransactionDao
) {
    suspend operator fun invoke(
        accountId: String,
        categoryId: String,
        amountMinor: Long,
        type: TransactionType,
        note: String,
        timestamp: Long = System.currentTimeMillis()
    ) {
        if (amountMinor <= 0L) return

        val transaction = Transaction(
            id = UUID.randomUUID().toString(),
            accountId = accountId,
            categoryId = categoryId,
            amount = amountMinor,
            type = type,
            timestamp = timestamp,
            note = note.trim(),
            syncStatus = SyncStatus.PENDING
        )
        transactionDao.addTransactionAndRecalculateBalance(transaction.toEntity())
    }
}
