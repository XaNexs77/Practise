package com.example.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finpulse.core.database.dao.AccountDao
import com.example.finpulse.core.database.dao.CategoryDao
import com.example.finpulse.core.database.dao.TransactionDao
import com.example.finpulse.core.database.entity.toDomain
import com.example.finpulse.core.model.Account
import com.example.finpulse.core.model.Category
import com.example.finpulse.core.model.Transaction
import com.example.finpulse.core.model.TransactionType
import com.example.finpulse.core.network.NetworkMonitor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar
import javax.inject.Inject

data class DashboardUiState(
    val isOnline: Boolean = true,
    val totalBalanceMinor: Long = 0L,
    val accounts: List<Account> = emptyList(),
    val recentTransactions: List<Transaction> = emptyList(),
    val categoriesMap: Map<String, Category> = emptyMap(),
    val monthIncomeMinor: Long = 0L,
    val monthExpenseMinor: Long = 0L
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    accountDao: AccountDao,
    categoryDao: CategoryDao,
    transactionDao: TransactionDao,
    networkMonitor: NetworkMonitor
) : ViewModel() {

    private val monthRange: Pair<Long, Long> = run {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        val end = cal.timeInMillis
        start to end
    }

    val uiState: StateFlow<DashboardUiState> = combine(
        networkMonitor.isOnline,
        accountDao.observeAccounts(),
        categoryDao.observeCategories(),
        transactionDao.observeRecentTransactions(limit = 5),
        transactionDao.observeTransactionsInRange(monthRange.first, monthRange.second)
    ) { isOnline, accountEntities, categoryEntities, recentEntities, monthEntities ->
        val accounts = accountEntities.map { it.toDomain() }
        val categories = categoryEntities.map { it.toDomain() }.associateBy { it.id }
        val recent = recentEntities.map { it.toDomain() }
        val monthTxs = monthEntities.map { it.toDomain() }

        val income = monthTxs.filter { it.type == TransactionType.INCOME }.sumOf { it.amount }
        val expense = monthTxs.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amount }

        DashboardUiState(
            isOnline = isOnline,
            totalBalanceMinor = accounts.sumOf { it.balance },
            accounts = accounts,
            recentTransactions = recent,
            categoriesMap = categories,
            monthIncomeMinor = income,
            monthExpenseMinor = expense
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DashboardUiState())
}
