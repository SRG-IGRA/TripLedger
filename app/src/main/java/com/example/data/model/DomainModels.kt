package com.example.data.model

data class ParticipantBalance(
    val participant: ParticipantEntity,
    val totalPaid: Double,
    val totalShare: Double,
    val netBalance: Double, // totalPaid - totalShare (>0 receivable, <0 owes)
    val billsCount: Int
)

data class SettlementTransfer(
    val fromParticipantId: String,
    val fromParticipantName: String,
    val toParticipantId: String,
    val toParticipantName: String,
    val amount: Double
)

data class CategorySummary(
    val categoryName: String,
    val totalAmount: Double,
    val transactionCount: Int,
    val percentageOfTotal: Double,
    val averagePerTransaction: Double
)

data class PersonSpendingSummary(
    val participantName: String,
    val participantId: String,
    val totalPaid: Double,
    val billsCount: Int,
    val percentageOfTotal: Double,
    val categoryBreakdown: Map<String, Double> = emptyMap(),
    val dailyBreakdown: Map<String, Double> = emptyMap()
)

data class DailySpendingSummary(
    val dateEpochMillis: Long,
    val formattedDate: String,
    val totalAmount: Double,
    val expenses: List<ExpenseWithSplits>
)

data class ExpenseWithSplits(
    val expense: ExpenseEntity,
    val splits: List<ExpenseSplitEntity>
)

enum class TripStatus {
    UPCOMING,
    ONGOING,
    COMPLETED
}

enum class ExpenseSortOrder {
    DATE_DESC,
    DATE_ASC,
    AMOUNT_DESC,
    AMOUNT_ASC,
    CATEGORY_ASC,
    PAYER_ASC
}

data class ExpenseFilterState(
    val searchQuery: String = "",
    val category: String? = null,
    val payerId: String? = null,
    val startDate: Long? = null,
    val endDate: Long? = null,
    val sortOrder: ExpenseSortOrder = ExpenseSortOrder.DATE_DESC
)
