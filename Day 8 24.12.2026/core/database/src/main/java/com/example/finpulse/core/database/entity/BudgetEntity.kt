package com.example.finpulse.core.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.finpulse.core.model.Budget

@Entity(
    tableName = "budgets",
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["categoryId"]),
        Index(value = ["periodMonth"])
    ]
)
data class BudgetEntity(
    @PrimaryKey val id: String,
    val categoryId: String,
    val limitAmount: Long,
    val periodMonth: String,
    val notifyAtPercent: Int
)

fun BudgetEntity.toDomain() = Budget(
    id = id,
    categoryId = categoryId,
    limitAmount = limitAmount,
    periodMonth = periodMonth,
    notifyAtPercent = notifyAtPercent
)

fun Budget.toEntity() = BudgetEntity(
    id = id,
    categoryId = categoryId,
    limitAmount = limitAmount,
    periodMonth = periodMonth,
    notifyAtPercent = notifyAtPercent
)
