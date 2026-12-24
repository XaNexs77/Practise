package com.example.finpulse.core.database.di

import android.content.Context
import androidx.room.Room
import com.example.finpulse.core.database.FinPulseDatabase
import com.example.finpulse.core.database.dao.AccountDao
import com.example.finpulse.core.database.dao.BudgetDao
import com.example.finpulse.core.database.dao.CategoryDao
import com.example.finpulse.core.database.dao.TransactionDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideFinPulseDatabase(
        @ApplicationContext context: Context
    ): FinPulseDatabase {
        return Room.databaseBuilder(
            context,
            FinPulseDatabase::class.java,
            "finpulse.db"
        ).build()
    }

    @Provides
    fun provideAccountDao(database: FinPulseDatabase): AccountDao = database.accountDao()

    @Provides
    fun provideCategoryDao(database: FinPulseDatabase): CategoryDao = database.categoryDao()

    @Provides
    fun provideTransactionDao(database: FinPulseDatabase): TransactionDao = database.transactionDao()

    @Provides
    fun provideBudgetDao(database: FinPulseDatabase): BudgetDao = database.budgetDao()
}
