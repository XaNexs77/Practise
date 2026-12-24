package com.example.finpulse.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class Currency(val code: String, val symbol: String) {
    RUB("RUB", "₽"),
    USD("USD", "$"),
    EUR("EUR", "€")
}
