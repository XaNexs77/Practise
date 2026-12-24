package com.example.transactions

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.map
import com.example.finpulse.core.database.dao.AccountDao
import com.example.finpulse.core.database.dao.CategoryDao
import com.example.finpulse.core.database.dao.TransactionDao
import com.example.finpulse.core.database.entity.toDomain
import com.example.finpulse.core.model.Currency
import com.example.finpulse.core.model.Transaction
import com.example.finpulse.core.model.TransactionType
import com.example.finpulse.core.ui.CurrencyFormatter
import com.example.finpulse.core.ui.ExpenseRed
import com.example.finpulse.core.ui.IncomeGreen
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

@HiltViewModel
class TransactionsViewModel @Inject constructor(
    private val transactionDao: TransactionDao,
    categoryDao: CategoryDao,
    accountDao: AccountDao
) : ViewModel() {

    val searchQuery = MutableStateFlow("")

    val categoriesMap: StateFlow<Map<String, String>> = categoryDao.observeCategories()
        .map { list -> list.associate { it.id to it.title } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val accountsCurrencyMap: StateFlow<Map<String, Currency>> = accountDao.observeAccounts()
        .map { list -> list.associate { it.id to it.currency } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    @OptIn(ExperimentalCoroutinesApi::class)
    val transactionsPaging: Flow<PagingData<Transaction>> = searchQuery
        .flatMapLatest { query ->
            Pager(PagingConfig(pageSize = 20)) {
                transactionDao.pagingTransactions(query = query)
            }.flow.map { pagingData ->
                pagingData.map { it.toDomain() }
            }
        }
        .cachedIn(viewModelScope)
}

@Composable
fun TransactionsListScreen(
    viewModel: TransactionsViewModel = hiltViewModel()
) {
    val query by viewModel.searchQuery.collectAsState()
    val categories by viewModel.categoriesMap.collectAsState()
    val currencies by viewModel.accountsCurrencyMap.collectAsState()
    val lazyTransactions = viewModel.transactionsPaging.collectAsLazyPagingItems()
    val dateFormat = remember { SimpleDateFormat("dd MMM, HH:mm", Locale("ru")) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "История операций",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )

        OutlinedTextField(
            value = query,
            onValueChange = { viewModel.searchQuery.value = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = { Text("Поиск по заметке...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            shape = RoundedCornerShape(12.dp)
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(lazyTransactions.itemCount) { index ->
                val tx = lazyTransactions[index] ?: return@items
                val categoryTitle = categories[tx.categoryId] ?: "Категория"
                val currency = currencies[tx.accountId] ?: Currency.RUB
                val isIncome = tx.type == TransactionType.INCOME

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(text = categoryTitle, fontWeight = FontWeight.SemiBold)
                            if (tx.note.isNotBlank()) {
                                Text(
                                    text = tx.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = dateFormat.format(Date(tx.timestamp)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Text(
                            text = CurrencyFormatter.format(
                                amountMinor = if (isIncome) tx.amount else -tx.amount,
                                currency = currency,
                                showPlusSign = true
                            ),
                            fontWeight = FontWeight.Bold,
                            color = if (isIncome) IncomeGreen else ExpenseRed
                        )
                    }
                }
            }
        }
    }
}
