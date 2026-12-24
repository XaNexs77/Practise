package com.example.finpulse.core.model

import kotlinx.serialization.Serializable

@Serializable
data class Budget(
    val id: String,
    val categoryId: String,
    val limitAmount: Long, // В минимальных единицах (копейках/центах)
    val periodMonth: String, // Формат YYYY-MM
    val notifyAtPercent: Int = 80
)
