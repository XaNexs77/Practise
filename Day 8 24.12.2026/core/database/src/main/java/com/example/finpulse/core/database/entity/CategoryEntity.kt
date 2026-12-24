package com.example.finpulse.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.finpulse.core.model.Category
import com.example.finpulse.core.model.CategoryType

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey val id: String,
    val title: String,
    val type: CategoryType,
    val iconName: String,
    val colorHex: String
)

fun CategoryEntity.toDomain() = Category(
    id = id,
    title = title,
    type = type,
    iconName = iconName,
    colorHex = colorHex
)

fun Category.toEntity() = CategoryEntity(
    id = id,
    title = title,
    type = type,
    iconName = iconName,
    colorHex = colorHex
)
