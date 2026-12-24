package com.example.finpulse.core.network

import com.example.finpulse.core.model.Transaction
import kotlinx.serialization.Serializable
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

@Serializable
data class SyncTransactionsRequest(
    val transactions: List<Transaction>
)

@Serializable
data class SyncTransactionsResponse(
    val syncedIds: List<String>,
    val updatedTransactions: List<Transaction> = emptyList()
)

@Serializable
data class CurrencyRatesResponse(
    val base: String,
    val rates: Map<String, Double>
)

interface FinPulseApi {

    @POST("api/v1/transactions/sync")
    suspend fun syncTransactions(
        @Body request: SyncTransactionsRequest
    ): SyncTransactionsResponse

    @GET("api/v1/rates")
    suspend fun getCurrencyRates(): CurrencyRatesResponse
}
