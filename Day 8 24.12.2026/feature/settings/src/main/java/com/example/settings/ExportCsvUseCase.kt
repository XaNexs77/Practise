package com.example.settings

import android.content.Context
import com.example.finpulse.core.database.dao.AccountDao
import com.example.finpulse.core.database.dao.CategoryDao
import com.example.finpulse.core.database.dao.TransactionDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

class ExportCsvUseCase @Inject constructor(
    @ApplicationContext private val context: Context,
    private val transactionDao: TransactionDao,
    private val accountDao: AccountDao,
    private val categoryDao: CategoryDao
) {
    suspend operator fun invoke(): File {
        val accounts = accountDao.observeAccounts().first().associateBy { it.id }
        val categories = categoryDao.observeCategories().first().associateBy { it.id }
        val transactions = transactionDao.observeTransactionsInRange(0L, Long.MAX_VALUE).first()

        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val csvBuilder = StringBuilder()
        csvBuilder.appendLine("Дата;Тип;Счет;Категория;Сумма;Заметка")

        transactions.forEach { tx ->
            val dateStr = dateFormat.format(Date(tx.timestamp))
            val accName = accounts[tx.accountId]?.name ?: tx.accountId
            val catName = categories[tx.categoryId]?.title ?: tx.categoryId
            val amountMajor = tx.amount / 100.0
            val cleanNote = tx.note.replace(";", ",")
            csvBuilder.appendLine("$dateStr;${tx.type.name};$accName;$catName;$amountMajor;$cleanNote")
        }

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val file = File(exportDir, "finpulse_report_${System.currentTimeMillis()}.csv")
        file.writeText(csvBuilder.toString(), Charsets.UTF_8)
        return file
    }
}
