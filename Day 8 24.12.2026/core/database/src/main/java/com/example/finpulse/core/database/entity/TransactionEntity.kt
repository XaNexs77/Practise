package com.example.finpulse.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.finpulse.core.model.SyncStatus
import com.example.finpulse.core.model.Transaction
import com.example.finpulse.core.model.TransactionType

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = AccountEntity::class,
            parentColumns = ["id"],
            childColumns = ["accountId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.RESTRICT
        )
    ],
    indices = [
        Index(value = ["accountId"]),
        Index(value = ["categoryId"]),
        Index(value = ["timestamp"])
    ]
)
data class TransactionEntity(
    @PrimaryKey val id: String,
    val accountId: String,
    val categoryId: String,
    val amount: Long,
    val type: TransactionType,
    val timestamp: Long,
    val note: String,
    val syncStatus: SyncStatus
)

fun TransactionEntity.toDomain() = Transaction(
    id = id,
    accountId = accountId,
    categoryId = categoryId,
    amount = amount,
    type = type,
    timestamp = timestamp,
    note = note,
    syncStatus = syncStatus
)

fun Transaction.toEntity() = TransactionEntity(
    id = id,
    accountId = accountId,
    categoryId = categoryId,
    amount = amount,
    type = type,
    timestamp = timestamp,
    note = note,
    syncStatus = syncStatus
)
