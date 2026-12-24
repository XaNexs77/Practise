package com.example.finpulse

import android.app.Application
import com.example.finpulse.core.database.dao.AccountDao
import com.example.finpulse.core.database.dao.CategoryDao
import com.example.finpulse.core.database.entity.AccountEntity
import com.example.finpulse.core.database.entity.CategoryEntity
import com.example.finpulse.core.model.CategoryType
import com.example.finpulse.core.model.Currency
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class FinPulseApp : Application() {

    @Inject lateinit var categoryDao: CategoryDao
    @Inject lateinit var accountDao: AccountDao

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        seedInitialData()
    }

    private fun seedInitialData() {
        appScope.launch {
            if (categoryDao.getCategoriesCount() == 0) {
                val defaultCategories = listOf(
                    CategoryEntity("cat_food", "Продукты", CategoryType.EXPENSE, "shopping_cart", "#EF4444"),
                    CategoryEntity("cat_cafe", "Кафе и рестораны", CategoryType.EXPENSE, "restaurant", "#F97316"),
                    CategoryEntity("cat_transport", "Транспорт", CategoryType.EXPENSE, "directions_car", "#3B82F6"),
                    CategoryEntity("cat_home", "Дом и ЖКХ", CategoryType.EXPENSE, "home", "#8B5CF6"),
                    CategoryEntity("cat_health", "Здоровье", CategoryType.EXPENSE, "favorite", "#EC4899"),
                    CategoryEntity("cat_salary", "Зарплата", CategoryType.INCOME, "payments", "#16A34A"),
                    CategoryEntity("cat_freelance", "Подработка", CategoryType.INCOME, "work", "#0D9488")
                )
                categoryDao.insertCategories(defaultCategories)

                val defaultAccounts = listOf(
                    AccountEntity("acc_main", "Основная карта", 50_000_00L, Currency.RUB, "#2563EB"),
                    AccountEntity("acc_cash", "Наличные", 10_000_00L, Currency.RUB, "#16A34A")
                )
                accountDao.insertAccounts(defaultAccounts)
            }
        }
    }
}
