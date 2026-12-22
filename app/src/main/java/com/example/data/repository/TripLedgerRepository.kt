package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.model.AppSettingsEntity
import com.example.data.model.CategorySummary
import com.example.data.model.CustomCategoryEntity
import com.example.data.model.DailySpendingSummary
import com.example.data.model.ExpenseEntity
import com.example.data.model.ExpenseFilterState
import com.example.data.model.ExpenseSortOrder
import com.example.data.model.ExpenseSplitEntity
import com.example.data.model.ExpenseWithSplits
import com.example.data.model.ParticipantBalance
import com.example.data.model.ParticipantEntity
import com.example.data.model.PersonSpendingSummary
import com.example.data.model.SettlementTransfer
import com.example.data.model.TripEntity
import com.example.data.model.TripStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

class TripLedgerRepository(private val database: AppDatabase) {

    private val tripDao = database.tripDao()
    private val participantDao = database.participantDao()
    private val expenseDao = database.expenseDao()
    private val settingsDao = database.settingsAndCategoryDao()

    val allTrips: Flow<List<TripEntity>> = tripDao.getAllTrips()
    val appSettings: Flow<AppSettingsEntity?> = settingsDao.getSettings()
    val customCategories: Flow<List<CustomCategoryEntity>> = settingsDao.getCustomCategories()

    fun getTripById(tripId: String): Flow<TripEntity?> = tripDao.getTripById(tripId)
    fun getParticipantsForTrip(tripId: String): Flow<List<ParticipantEntity>> = participantDao.getParticipantsByTrip(tripId)
    fun getExpensesForTrip(tripId: String): Flow<List<ExpenseEntity>> = expenseDao.getExpensesByTrip(tripId)
    fun getSplitsForTrip(tripId: String): Flow<List<ExpenseSplitEntity>> = expenseDao.getAllSplitsForTrip(tripId)

    suspend fun saveTrip(
        trip: TripEntity,
        initialParticipantNames: List<String>
    ): String = withContext(Dispatchers.IO) {
        tripDao.insertTrip(trip)
        if (initialParticipantNames.isNotEmpty()) {
            val participants = initialParticipantNames.map { name ->
                ParticipantEntity(
                    id = UUID.randomUUID().toString(),
                    tripId = trip.id,
                    name = name.trim()
                )
            }
            participantDao.insertParticipants(participants)
        }
        trip.id
    }

    suspend fun updateTrip(trip: TripEntity) = withContext(Dispatchers.IO) {
        tripDao.updateTrip(trip)
    }

    suspend fun deleteTrip(trip: TripEntity) = withContext(Dispatchers.IO) {
        tripDao.deleteTrip(trip)
    }

    suspend fun addParticipant(tripId: String, name: String) = withContext(Dispatchers.IO) {
        val participant = ParticipantEntity(
            id = UUID.randomUUID().toString(),
            tripId = tripId,
            name = name.trim()
        )
        participantDao.insertParticipant(participant)
    }

    suspend fun removeParticipant(participant: ParticipantEntity) = withContext(Dispatchers.IO) {
        // Soft delete / archive to preserve historical expense records
        participantDao.archiveParticipant(participant.id)
    }

    suspend fun saveExpense(
        expense: ExpenseEntity,
        selectedParticipantIds: List<String>,
        participants: List<ParticipantEntity>,
        customSplits: Map<String, Double> = emptyMap()
    ) = withContext(Dispatchers.IO) {
        expenseDao.insertExpense(expense)
        expenseDao.deleteSplitsByExpenseId(expense.id)

        val splits = mutableListOf<ExpenseSplitEntity>()
        when (expense.splitType) {
            "PAYER_ONLY" -> {
                splits.add(
                    ExpenseSplitEntity(
                        expenseId = expense.id,
                        participantId = expense.payerId,
                        participantName = expense.payerName,
                        allocatedAmount = expense.amount
                    )
                )
            }
            "CUSTOM_AMOUNTS" -> {
                customSplits.forEach { (pId, share) ->
                    val pName = participants.find { it.id == pId }?.name ?: "Unknown"
                    splits.add(
                        ExpenseSplitEntity(
                            expenseId = expense.id,
                            participantId = pId,
                            participantName = pName,
                            allocatedAmount = share
                        )
                    )
                }
            }
            "EQUAL_SELECTED" -> {
                val targets = if (selectedParticipantIds.isNotEmpty()) selectedParticipantIds else listOf(expense.payerId)
                val splitShare = (expense.amount / targets.size * 100.0).roundToInt() / 100.0
                targets.forEach { pId ->
                    val pName = participants.find { it.id == pId }?.name ?: "Unknown"
                    splits.add(
                        ExpenseSplitEntity(
                            expenseId = expense.id,
                            participantId = pId,
                            participantName = pName,
                            allocatedAmount = splitShare
                        )
                    )
                }
            }
            else -> { // "EQUAL_ALL"
                val activeParticipants = participants.filter { !it.isArchived }
                val count = if (activeParticipants.isNotEmpty()) activeParticipants.size else 1
                val splitShare = (expense.amount / count * 100.0).roundToInt() / 100.0
                activeParticipants.forEach { p ->
                    splits.add(
                        ExpenseSplitEntity(
                            expenseId = expense.id,
                            participantId = p.id,
                            participantName = p.name,
                            allocatedAmount = splitShare
                        )
                    )
                }
            }
        }
        expenseDao.insertSplits(splits)
    }

    suspend fun deleteExpense(expense: ExpenseEntity) = withContext(Dispatchers.IO) {
        expenseDao.deleteSplitsByExpenseId(expense.id)
        expenseDao.deleteExpense(expense)
    }

    suspend fun addCustomCategory(name: String, colorHex: String = "#3B82F6") = withContext(Dispatchers.IO) {
        settingsDao.insertCategory(
            CustomCategoryEntity(
                name = name.trim(),
                colorHex = colorHex
            )
        )
    }

    suspend fun deleteCustomCategory(category: CustomCategoryEntity) = withContext(Dispatchers.IO) {
        settingsDao.deleteCategory(category)
    }

    suspend fun saveSettings(settings: AppSettingsEntity) = withContext(Dispatchers.IO) {
        settingsDao.saveSettings(settings)
    }

    // Calculations
    fun calculateTripStatus(startDate: Long, endDate: Long): TripStatus {
        val now = System.currentTimeMillis()
        val calendar = Calendar.getInstance()
        calendar.timeInMillis = now
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val todayStart = calendar.timeInMillis

        calendar.timeInMillis = endDate
        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        val endDay = calendar.timeInMillis

        return when {
            todayStart < startDate -> TripStatus.UPCOMING
            todayStart > endDay -> TripStatus.COMPLETED
            else -> TripStatus.ONGOING
        }
    }

    fun calculateCategorySummaries(
        expenses: List<ExpenseEntity>,
        totalSpent: Double
    ): List<CategorySummary> {
        if (expenses.isEmpty() || totalSpent <= 0.0) return emptyList()

        return expenses.groupBy { it.category }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amount }
                val count = list.size
                val percentage = (sum / totalSpent) * 100.0
                val avg = sum / count
                CategorySummary(
                    categoryName = cat,
                    totalAmount = sum,
                    transactionCount = count,
                    percentageOfTotal = percentage,
                    averagePerTransaction = avg
                )
            }
            .sortedByDescending { it.totalAmount }
    }

    fun calculatePersonSpending(
        expenses: List<ExpenseEntity>,
        participants: List<ParticipantEntity>,
        totalSpent: Double
    ): List<PersonSpendingSummary> {
        val dateFormat = SimpleDateFormat("dd MMM", Locale.getDefault())

        return participants.map { p ->
            val paidBills = expenses.filter { it.payerId == p.id }
            val totalPaid = paidBills.sumOf { it.amount }
            val count = paidBills.size
            val percentage = if (totalSpent > 0) (totalPaid / totalSpent) * 100.0 else 0.0

            val catBreakdown = paidBills.groupBy { it.category }
                .mapValues { entry -> entry.value.sumOf { it.amount } }

            val dailyBreakdown = paidBills.groupBy { dateFormat.format(Date(it.date)) }
                .mapValues { entry -> entry.value.sumOf { it.amount } }

            PersonSpendingSummary(
                participantName = p.name,
                participantId = p.id,
                totalPaid = totalPaid,
                billsCount = count,
                percentageOfTotal = percentage,
                categoryBreakdown = catBreakdown,
                dailyBreakdown = dailyBreakdown
            )
        }.sortedByDescending { it.totalPaid }
    }

    fun calculateDailySpending(
        expenses: List<ExpenseEntity>,
        splits: List<ExpenseSplitEntity>,
        dateFormatPattern: String = "dd MMM yyyy"
    ): List<DailySpendingSummary> {
        val formatter = SimpleDateFormat(dateFormatPattern, Locale.getDefault())
        val cal = Calendar.getInstance()

        return expenses.groupBy { exp ->
            cal.timeInMillis = exp.date
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            cal.timeInMillis
        }.map { (dayEpoch, dayExpenses) ->
            val total = dayExpenses.sumOf { it.amount }
            val expenseItems = dayExpenses.map { exp ->
                ExpenseWithSplits(
                    expense = exp,
                    splits = splits.filter { it.expenseId == exp.id }
                )
            }
            DailySpendingSummary(
                dateEpochMillis = dayEpoch,
                formattedDate = formatter.format(Date(dayEpoch)),
                totalAmount = total,
                expenses = expenseItems
            )
        }.sortedBy { it.dateEpochMillis }
    }

    fun calculateSettlementBalances(
        expenses: List<ExpenseEntity>,
        splits: List<ExpenseSplitEntity>,
        participants: List<ParticipantEntity>
    ): List<ParticipantBalance> {
        return participants.map { p ->
            val totalPaid = expenses.filter { it.payerId == p.id }.sumOf { it.amount }
            val billsCount = expenses.count { it.payerId == p.id }
            val totalShare = splits.filter { it.participantId == p.id }.sumOf { it.allocatedAmount }
            val net = totalPaid - totalShare
            ParticipantBalance(
                participant = p,
                totalPaid = totalPaid,
                totalShare = totalShare,
                netBalance = net,
                billsCount = billsCount
            )
        }.sortedByDescending { it.netBalance }
    }

    /**
     * Minimum cash flow algorithm to simplify debt settlement among participants.
     */
    fun calculateOptimalSettlements(balances: List<ParticipantBalance>): List<SettlementTransfer> {
        val transfers = mutableListOf<SettlementTransfer>()

        // Separate debtors (net < 0) and creditors (net > 0)
        data class TempPerson(val id: String, val name: String, var amount: Double)

        val debtors = mutableListOf<TempPerson>()
        val creditors = mutableListOf<TempPerson>()

        balances.forEach { b ->
            val roundedNet = (b.netBalance * 100.0).roundToInt() / 100.0
            if (roundedNet < -0.01) {
                debtors.add(TempPerson(b.participant.id, b.participant.name, abs(roundedNet)))
            } else if (roundedNet > 0.01) {
                creditors.add(TempPerson(b.participant.id, b.participant.name, roundedNet))
            }
        }

        debtors.sortByDescending { it.amount }
        creditors.sortByDescending { it.amount }

        var dIdx = 0
        var cIdx = 0

        while (dIdx < debtors.size && cIdx < creditors.size) {
            val debtor = debtors[dIdx]
            val creditor = creditors[cIdx]

            val settleAmount = min(debtor.amount, creditor.amount)
            val roundedSettle = (settleAmount * 100.0).roundToInt() / 100.0

            if (roundedSettle > 0.01) {
                transfers.add(
                    SettlementTransfer(
                        fromParticipantId = debtor.id,
                        fromParticipantName = debtor.name,
                        toParticipantId = creditor.id,
                        toParticipantName = creditor.name,
                        amount = roundedSettle
                    )
                )
            }

            debtor.amount -= settleAmount
            creditor.amount -= settleAmount

            if (debtor.amount < 0.01) dIdx++
            if (creditor.amount < 0.01) cIdx++
        }

        return transfers
    }

    fun filterAndSortExpenses(
        expenses: List<ExpenseEntity>,
        filter: ExpenseFilterState
    ): List<ExpenseEntity> {
        return expenses.filter { exp ->
            val matchesQuery = filter.searchQuery.isBlank() ||
                    exp.title.contains(filter.searchQuery, ignoreCase = true) ||
                    exp.notes.contains(filter.searchQuery, ignoreCase = true) ||
                    exp.category.contains(filter.searchQuery, ignoreCase = true) ||
                    exp.payerName.contains(filter.searchQuery, ignoreCase = true)

            val matchesCategory = filter.category == null || exp.category.equals(filter.category, ignoreCase = true)
            val matchesPayer = filter.payerId == null || exp.payerId == filter.payerId

            val matchesDateRange = (filter.startDate == null || exp.date >= filter.startDate) &&
                    (filter.endDate == null || exp.date <= filter.endDate)

            matchesQuery && matchesCategory && matchesPayer && matchesDateRange
        }.sortedWith { a, b ->
            when (filter.sortOrder) {
                ExpenseSortOrder.DATE_DESC -> b.date.compareTo(a.date)
                ExpenseSortOrder.DATE_ASC -> a.date.compareTo(b.date)
                ExpenseSortOrder.AMOUNT_DESC -> b.amount.compareTo(a.amount)
                ExpenseSortOrder.AMOUNT_ASC -> a.amount.compareTo(b.amount)
                ExpenseSortOrder.CATEGORY_ASC -> a.category.compareTo(b.category)
                ExpenseSortOrder.PAYER_ASC -> a.payerName.compareTo(b.payerName)
            }
        }
    }

    fun exportExpensesToCsv(
        trip: TripEntity,
        expenses: List<ExpenseEntity>,
        splits: List<ExpenseSplitEntity>
    ): String {
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val sb = StringBuilder()
        sb.append("Date,Title,Category,Amount (${trip.currencySymbol}),Paid By,Split Details,Notes\n")

        expenses.forEach { exp ->
            val expSplits = splits.filter { it.expenseId == exp.id }
            val splitDetail = if (expSplits.isNotEmpty()) {
                expSplits.joinToString("; ") { "${it.participantName}: ${trip.currencySymbol}${it.allocatedAmount}" }
            } else {
                "Equal"
            }
            val titleEscaped = "\"${exp.title.replace("\"", "\"\"")}\""
            val notesEscaped = "\"${exp.notes.replace("\"", "\"\"")}\""
            val splitEscaped = "\"${splitDetail.replace("\"", "\"\"")}\""

            sb.append("${dateFormat.format(Date(exp.date))},")
            sb.append("$titleEscaped,")
            sb.append("\"${exp.category}\",")
            sb.append("${exp.amount},")
            sb.append("\"${exp.payerName}\",")
            sb.append("$splitEscaped,")
            sb.append("$notesEscaped\n")
        }
        return sb.toString()
    }

    suspend fun checkAndSeedInitialData() = withContext(Dispatchers.IO) {
        val existingTrips = tripDao.getAllTrips().first()
        val settings = settingsDao.getSettings().first()
        if (settings == null) {
            settingsDao.saveSettings(AppSettingsEntity())
        }

        if (existingTrips.isEmpty()) {
            val cal = Calendar.getInstance()
            // Sample Darjeeling Trip as requested in the user prompt!
            cal.set(2026, Calendar.OCTOBER, 10, 0, 0, 0)
            val start10Oct = cal.timeInMillis

            cal.set(2026, Calendar.OCTOBER, 14, 23, 59, 59)
            val end14Oct = cal.timeInMillis

            val tripId = UUID.randomUUID().toString()
            val sampleTrip = TripEntity(
                id = tripId,
                name = "Darjeeling Trip",
                destination = "Darjeeling, West Bengal",
                startDate = start10Oct,
                endDate = end14Oct,
                description = "Weekend mountain gateway with friends exploring tea gardens, sunrise at Tiger Hill, and heritage toy train.",
                currencyCode = "INR",
                currencySymbol = "₹"
            )
            tripDao.insertTrip(sampleTrip)

            val rahul = ParticipantEntity(id = UUID.randomUUID().toString(), tripId = tripId, name = "Rahul")
            val amit = ParticipantEntity(id = UUID.randomUUID().toString(), tripId = tripId, name = "Amit")
            val priya = ParticipantEntity(id = UUID.randomUUID().toString(), tripId = tripId, name = "Priya")
            participantDao.insertParticipants(listOf(rahul, amit, priya))

            val participants = listOf(rahul, amit, priya)

            // Seed sample records from prompt:
            // 1. 10 Oct 2026: Train tickets — Transportation — ₹2,400 — Rahul
            cal.set(2026, Calendar.OCTOBER, 10, 9, 30, 0)
            val exp1 = ExpenseEntity(
                tripId = tripId,
                title = "Train tickets",
                amount = 2400.0,
                date = cal.timeInMillis,
                category = "Transportation",
                payerId = rahul.id,
                payerName = rahul.name,
                splitType = "EQUAL_ALL",
                notes = "Darjeeling Himalayan Railway express reservation"
            )
            saveExpense(exp1, emptyList(), participants)

            // 2. 10 Oct 2026: Lunch — Food — ₹850 — Amit
            cal.set(2026, Calendar.OCTOBER, 10, 13, 15, 0)
            val exp2 = ExpenseEntity(
                tripId = tripId,
                title = "Lunch at Glenary's",
                amount = 850.0,
                date = cal.timeInMillis,
                category = "Food and restaurants",
                payerId = amit.id,
                payerName = amit.name,
                splitType = "EQUAL_ALL",
                notes = "Bakery treats and steaming momos"
            )
            saveExpense(exp2, emptyList(), participants)

            // 3. 11 Oct 2026: Hotel booking — Accommodation — ₹3,500 — Rahul
            cal.set(2026, Calendar.OCTOBER, 11, 11, 0, 0)
            val exp3 = ExpenseEntity(
                tripId = tripId,
                title = "Hotel booking",
                amount = 3500.0,
                date = cal.timeInMillis,
                category = "Hotel and accommodation",
                payerId = rahul.id,
                payerName = rahul.name,
                splitType = "EQUAL_ALL",
                notes = "Pine view resort - 2 rooms for 2 nights"
            )
            saveExpense(exp3, emptyList(), participants)

            // 4. 11 Oct 2026: Sightseeing tickets — Activities — ₹600 — Priya
            cal.set(2026, Calendar.OCTOBER, 11, 15, 45, 0)
            val exp4 = ExpenseEntity(
                tripId = tripId,
                title = "Sightseeing tickets",
                amount = 600.0,
                date = cal.timeInMillis,
                category = "Sightseeing and activities",
                payerId = priya.id,
                payerName = priya.name,
                splitType = "EQUAL_ALL",
                notes = "Himalayan Mountaineering Institute & Zoo entry"
            )
            saveExpense(exp4, emptyList(), participants)

            // 5. 11 Oct 2026: Taxi to Tiger Hill — Taxi and local transport — ₹1,200 — Rahul
            cal.set(2026, Calendar.OCTOBER, 11, 17, 30, 0)
            val exp5 = ExpenseEntity(
                tripId = tripId,
                title = "Taxi to Tiger Hill",
                amount = 1200.0,
                date = cal.timeInMillis,
                category = "Taxi and local transport",
                payerId = rahul.id,
                payerName = rahul.name,
                splitType = "EQUAL_ALL",
                notes = "Pre-booked early sunrise cab"
            )
            saveExpense(exp5, emptyList(), participants)

            // 6. 12 Oct 2026: Dinner & Snacks — Snacks and beverages — ₹950 — Amit
            cal.set(2026, Calendar.OCTOBER, 12, 20, 0, 0)
            val exp6 = ExpenseEntity(
                tripId = tripId,
                title = "Dinner & Snacks",
                amount = 950.0,
                date = cal.timeInMillis,
                category = "Snacks and beverages",
                payerId = amit.id,
                payerName = amit.name,
                splitType = "EQUAL_ALL",
                notes = "Chowrasta street food and hot chocolate"
            )
            saveExpense(exp6, emptyList(), participants)

            // 7. 12 Oct 2026: Souvenirs & Tea — Shopping — ₹1,800 — Priya
            cal.set(2026, Calendar.OCTOBER, 12, 16, 20, 0)
            val exp7 = ExpenseEntity(
                tripId = tripId,
                title = "Souvenirs & Darjeeling Tea",
                amount = 1800.0,
                date = cal.timeInMillis,
                category = "Shopping",
                payerId = priya.id,
                payerName = priya.name,
                splitType = "EQUAL_ALL",
                notes = "First flush Makaibari tea boxes"
            )
            saveExpense(exp7, emptyList(), participants)
        }
    }

    suspend fun clearAllData() = withContext(Dispatchers.IO) {
        tripDao.clearAllTrips()
    }
}
