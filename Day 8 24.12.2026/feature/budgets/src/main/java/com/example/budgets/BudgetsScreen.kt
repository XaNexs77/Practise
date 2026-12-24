package com.example.budgets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finpulse.core.database.dao.BudgetDao
import com.example.finpulse.core.database.dao.CategoryDao
import com.example.finpulse.core.database.dao.TransactionDao
import com.example.finpulse.core.database.entity.BudgetEntity
import com.example.finpulse.core.database.entity.toDomain
import com.example.finpulse.core.model.Category
import com.example.finpulse.core.model.CategoryType
import com.example.finpulse.core.model.Currency
import com.example.finpulse.core.model.TransactionType
import com.example.finpulse.core.ui.CurrencyFormatter
import com.example.finpulse.core.ui.ExpenseRed
import com.example.finpulse.core.ui.IncomeGreen
import com.example.finpulse.core.ui.WarningAmber
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.inject.Inject

data class BudgetProgressItem(
    val id: String,
    val categoryTitle: String,
    val spentMinor: Long,
    val limitMinor: Long,
    val progress: Float,
    val notifyAtPercent: Int
)

data class BudgetsUiState(
    val items: List<BudgetProgressItem> = emptyList(),
    val expenseCategories: List<Category> = emptyList()
)

@HiltViewModel
class BudgetsViewModel @Inject constructor(
    private val budgetDao: BudgetDao,
    categoryDao: CategoryDao,
    transactionDao: TransactionDao
) : ViewModel() {

    private val currentMonthStr: String =
        SimpleDateFormat("yyyy-MM", Locale.US).format(Date())

    private val monthRange: Pair<Long, Long> = run {
        val cal = Calendar.getInstance()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        val start = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        start to cal.timeInMillis
    }

    val uiState: StateFlow<BudgetsUiState> = combine(
        budgetDao.observeBudgetsForMonth(currentMonthStr),
        categoryDao.observeCategoriesByType(CategoryType.EXPENSE),
        transactionDao.observeTransactionsInRange(monthRange.first, monthRange.second)
    ) { budgetEntities, categoryEntities, txEntities ->
        val categories = categoryEntities.map { it.toDomain() }
        val categoryMap = categories.associateBy { it.id }
        val spentByCategory = txEntities
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.categoryId }
            .mapValues { (_, list) -> list.sumOf { it.amount } }

        val items = budgetEntities.map { budget ->
            val spent = spentByCategory[budget.categoryId] ?: 0L
            val ratio = if (budget.limitAmount > 0L) {
                spent.toFloat() / budget.limitAmount.toFloat()
            } else 0f

            BudgetProgressItem(
                id = budget.id,
                categoryTitle = categoryMap[budget.categoryId]?.title ?: "Категория",
                spentMinor = spent,
                limitMinor = budget.limitAmount,
                progress = ratio,
                notifyAtPercent = budget.notifyAtPercent
            )
        }

        BudgetsUiState(items = items, expenseCategories = categories)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BudgetsUiState())

    fun addBudget(categoryId: String, limitRubles: Long) {
        if (limitRubles <= 0L) return
        viewModelScope.launch {
            budgetDao.insertBudget(
                BudgetEntity(
                    id = UUID.randomUUID().toString(),
                    categoryId = categoryId,
                    limitAmount = limitRubles * 100,
                    periodMonth = currentMonthStr,
                    notifyAtPercent = 80
                )
            )
        }
    }
}

@Composable
fun BudgetsScreen(
    viewModel: BudgetsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var showDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Бюджеты на месяц",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = { showDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Добавить лимит")
            }
        }

        if (state.items.isEmpty()) {
            Text(
                text = "Лимиты пока не заданы. Нажмите «+», чтобы установить бюджет на категорию.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(state.items) { item ->
                val percent = (item.progress * 100).toInt()
                val barColor = when {
                    percent >= 100 -> ExpenseRed
                    percent >= item.notifyAtPercent -> WarningAmber
                    else -> IncomeGreen
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = item.categoryTitle, fontWeight = FontWeight.Bold)
                            Text(text = "$percent%", fontWeight = FontWeight.Bold, color = barColor)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { item.progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(5.dp)),
                            color = barColor
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Потрачено: ${CurrencyFormatter.format(item.spentMinor, Currency.RUB)} из ${CurrencyFormatter.format(item.limitMinor, Currency.RUB)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }

    if (showDialog && state.expenseCategories.isNotEmpty()) {
        var selectedCatId by remember { mutableStateOf(state.expenseCategories.first().id) }
        var limitText by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Новый лимит на месяц") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(state.expenseCategories) { cat ->
                            FilterChip(
                                selected = cat.id == selectedCatId,
                                onClick = { selectedCatId = cat.id },
                                label = { Text(cat.title) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { limitText = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Лимит в рублях") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val rubles = limitText.toLongOrNull() ?: 0L
                        if (rubles > 0L) {
                            viewModel.addBudget(selectedCatId, rubles)
                            showDialog = false
                        }
                    }
                ) { Text("Сохранить") }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("Отмена") }
            }
        )
    }
}
