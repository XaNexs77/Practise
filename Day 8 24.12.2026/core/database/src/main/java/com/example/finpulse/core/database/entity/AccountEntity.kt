package com.example.finpulse.core.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.finpulse.core.model.Account
import com.example.finpulse.core.model.Currency

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey val id: String,
    val name: String,
    val balance: Long,
    val currency: Currency,
    val colorHex: String
)

fun AccountEntity.toDomain() = Account(
    id = id,
    name = name,
    balance = balance,
    currency = currency,
    colorHex = colorHex
)

fun Account.toEntity() = AccountEntity(
    id = id,
    name = name,
    balance = balance,
    currency = currency,
    colorHex = colorHex
)
