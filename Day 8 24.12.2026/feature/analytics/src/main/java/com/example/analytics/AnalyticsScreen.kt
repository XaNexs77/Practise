package com.example.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finpulse.core.database.dao.CategoryDao
import com.example.finpulse.core.database.dao.TransactionDao
import com.example.finpulse.core.model.Currency
import com.example.finpulse.core.model.TransactionType
import com.example.finpulse.core.ui.CurrencyFormatter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar
import javax.inject.Inject

data class AnalyticsUiState(
    val totalExpenseMinor: Long = 0L,
    val slices: List<PieSlice> = emptyList()
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    transactionDao: TransactionDao,
    categoryDao: CategoryDao
) : ViewModel() {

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

    val uiState: StateFlow<AnalyticsUiState> = combine(
        transactionDao.observeTransactionsInRange(monthRange.first, monthRange.second),
        categoryDao.observeCategories()
    ) { txEntities, catEntities ->
        val categories = catEntities.associateBy { it.id }
        val expenses = txEntities.filter { it.type == TransactionType.EXPENSE }
        val total = expenses.sumOf { it.amount }

        val grouped = expenses.groupBy { it.categoryId }
            .map { (catId, list) ->
                val sum = list.sumOf { it.amount }
                val cat = categories[catId]
                val color = runCatching { Color(cat?.colorHex?.toColorInt() ?: 0xFF2563EB.toInt()) }
                    .getOrDefault(Color(0xFF2563EB))
                PieSlice(
                    label = cat?.title ?: "Другое",
                    amountMinor = sum,
                    percentage = if (total > 0) sum.toFloat() / total.toFloat() else 0f,
                    color = color
                )
            }
            .sortedByDescending { it.amountMinor }

        AnalyticsUiState(totalExpenseMinor = total, slices = grouped)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalyticsUiState())
}

@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Аналитика расходов",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    PieChartCanvas(slices = state.slices)
                    Text(
                        text = "Всего за месяц: ${CurrencyFormatter.format(state.totalExpenseMinor, Currency.RUB)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        items(state.slices) { slice ->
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(slice.color)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "${slice.label} (${(slice.percentage * 100).toInt()}%)",
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Text(
                        text = CurrencyFormatter.format(slice.amountMinor, Currency.RUB),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
