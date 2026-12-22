package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "trips")
data class TripEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val destination: String,
    val startDate: Long,
    val endDate: Long,
    val description: String = "",
    val currencyCode: String = "INR",
    val currencySymbol: String = "₹",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "participants",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["tripId"])]
)
data class ParticipantEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val tripId: String,
    val name: String,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "expenses",
    foreignKeys = [
        ForeignKey(
            entity = TripEntity::class,
            parentColumns = ["id"],
            childColumns = ["tripId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["tripId"]), Index(value = ["date"])]
)
data class ExpenseEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val tripId: String,
    val title: String,
    val amount: Double,
    val date: Long,
    val category: String,
    val payerId: String,
    val payerName: String,
    val splitType: String = "EQUAL_ALL", // EQUAL_ALL, EQUAL_SELECTED, CUSTOM_AMOUNTS, PAYER_ONLY
    val notes: String = "",
    val receiptUri: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "expense_splits",
    foreignKeys = [
        ForeignKey(
            entity = ExpenseEntity::class,
            parentColumns = ["id"],
            childColumns = ["expenseId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["expenseId"]), Index(value = ["participantId"])]
)
data class ExpenseSplitEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val expenseId: String,
    val participantId: String,
    val participantName: String,
    val allocatedAmount: Double
)

@Entity(tableName = "custom_categories")
data class CustomCategoryEntity(
    @PrimaryKey
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val iconKey: String = "category",
    val colorHex: String = "#3B82F6"
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey
    val id: Int = 1,
    val defaultCurrencyCode: String = "INR",
    val defaultCurrencySymbol: String = "₹",
    val useIndianNumbering: Boolean = true,
    val dateFormatPattern: String = "dd MMM yyyy",
    val themeMode: String = "SYSTEM" // LIGHT, DARK, SYSTEM
)
