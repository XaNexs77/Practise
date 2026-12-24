package com.example.finpulse.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class TransactionType {
    INCOME,
    EXPENSE,
    TRANSFER
}

@Serializable
enum class SyncStatus {
    SYNCED,
    PENDING,
    DELETED
}

@Serializable
data class Transaction(
    val id: String,
    val accountId: String,
    val categoryId: String,
    val amount: Long, // В минимальных единицах (копейках/центах)
    val type: TransactionType,
    val timestamp: Long,
    val note: String = "",
    val syncStatus: SyncStatus = SyncStatus.PENDING
)
