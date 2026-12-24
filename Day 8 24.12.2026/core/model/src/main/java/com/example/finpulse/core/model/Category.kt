package com.example.finpulse.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class CategoryType {
    INCOME,
    EXPENSE
}

@Serializable
data class Category(
    val id: String,
    val title: String,
    val type: CategoryType,
    val iconName: String,
    val colorHex: String
)