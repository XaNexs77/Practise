package com.example.finpulse.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.example.finpulse.core.database.dao.AccountDao
import com.example.finpulse.core.database.dao.BudgetDao
import com.example.finpulse.core.database.dao.CategoryDao
import com.example.finpulse.core.database.dao.TransactionDao
import com.example.finpulse.core.database.entity.AccountEntity
import com.example.finpulse.core.database.entity.BudgetEntity
import com.example.finpulse.core.database.entity.CategoryEntity
import com.example.finpulse.core.database.entity.Converters
import com.example.finpulse.core.database.entity.TransactionEntity

@Database(
    entities = [
        AccountEntity::class,
        CategoryEntity::class,
        TransactionEntity::class,
        BudgetEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class FinPulseDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetDao(): BudgetDao
}
