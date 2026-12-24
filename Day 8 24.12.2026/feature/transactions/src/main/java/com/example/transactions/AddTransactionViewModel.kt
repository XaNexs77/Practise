package com.example.transactions

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.finpulse.core.database.dao.AccountDao
import com.example.finpulse.core.database.dao.CategoryDao
import com.example.finpulse.core.database.entity.toDomain
import com.example.finpulse.core.model.Account
import com.example.finpulse.core.model.Category
import com.example.finpulse.core.model.CategoryType
import com.example.finpulse.core.model.TransactionType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AddTransactionUiState(
    val amountInput: String = "0",
    val type: TransactionType = TransactionType.EXPENSE,
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val selectedAccountId: String? = null,
    val selectedCategoryId: String? = null,
    val note: String = ""
)

@HiltViewModel
class AddTransactionViewModel @Inject constructor(
    accountDao: AccountDao,
    categoryDao: CategoryDao,
    private val addTransactionUseCase: AddTransactionUseCase
) : ViewModel() {

    private val _formState = MutableStateFlow(AddTransactionUiState())

    val uiState: StateFlow<AddTransactionUiState> = combine(
        _formState,
        accountDao.observeAccounts(),
        categoryDao.observeCategories()
    ) { form, accountEntities, categoryEntities ->
        val accounts = accountEntities.map { it.toDomain() }
        val targetCatType = if (form.type == TransactionType.INCOME) CategoryType.INCOME else CategoryType.EXPENSE
        val categories = categoryEntities.map { it.toDomain() }.filter { it.type == targetCatType }

        val validAccountId = form.selectedAccountId?.takeIf { id -> accounts.any { it.id == id } }
            ?: accounts.firstOrNull()?.id
        val validCategoryId = form.selectedCategoryId?.takeIf { id -> categories.any { it.id == id } }
            ?: categories.firstOrNull()?.id

        form.copy(
            accounts = accounts,
            categories = categories,
            selectedAccountId = validAccountId,
            selectedCategoryId = validCategoryId
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AddTransactionUiState())

    fun onDigitClick(digit: String) {
        _formState.update { state ->
            val current = state.amountInput
            val parts = current.split(",")
            if (parts.size == 2 && parts[1].length >= 2) return@update state
            if (current.length >= 12) return@update state

            val next = if (current == "0") digit else current + digit
            state.copy(amountInput = next)
        }
    }

    fun onDecimalClick() {
        _formState.update { state ->
            if (state.amountInput.contains(",")) state
            else state.copy(amountInput = state.amountInput + ",")
        }
    }

    fun onBackspaceClick() {
        _formState.update { state ->
            val next = state.amountInput.dropLast(1).ifEmpty { "0" }
            state.copy(amountInput = next)
        }
    }

    fun onTypeChange(type: TransactionType) {
        _formState.update { it.copy(type = type, selectedCategoryId = null) }
    }

    fun onAccountSelect(accountId: String) {
        _formState.update { it.copy(selectedAccountId = accountId) }
    }

    fun onCategorySelect(categoryId: String) {
        _formState.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun onNoteChange(note: String) {
        _formState.update { it.copy(note = note) }
    }

    fun saveTransaction(onSaved: () -> Unit) {
        val current = uiState.value
        val accountId = current.selectedAccountId ?: return
        val categoryId = current.selectedCategoryId ?: return
        val amountMinor = parseAmountToMinor(current.amountInput)
        if (amountMinor <= 0L) return

        viewModelScope.launch {
            addTransactionUseCase(
                accountId = accountId,
                categoryId = categoryId,
                amountMinor = amountMinor,
                type = current.type,
                note = current.note
            )
            _formState.value = AddTransactionUiState()
            onSaved()
        }
    }

    private fun parseAmountToMinor(input: String): Long {
        val parts = input.split(",")
        val major = parts.getOrNull(0)?.toLongOrNull() ?: 0L
        val minorStr = parts.getOrNull(1)?.padEnd(2, '0')?.take(2) ?: "00"
        val minor = minorStr.toLongOrNull() ?: 0L
        return major * 100 + minor
    }
}
