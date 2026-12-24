package com.example.finpulse.core.model

import kotlinx.serialization.Serializable

@Serializable
data class Account(
    val id: String,
    val name: String,
    val balance: Long, // В минимальных единицах (копейках/центах)
    val currency: Currency,
    val colorHex: String
)
