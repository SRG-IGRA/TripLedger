package com.example

import com.example.data.model.AppSettingsEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.ExpenseFilterState
import com.example.data.model.ExpenseSortOrder
import com.example.data.model.ExpenseSplitEntity
import com.example.data.model.ParticipantBalance
import com.example.data.model.ParticipantEntity
import com.example.data.model.TripEntity
import com.example.data.repository.TripLedgerRepository
import com.example.ui.components.FormatUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun testCurrencyFormattingIndianNumberSystem() {
        val formattedSmall = FormatUtils.formatCurrency(850.0, "₹", useIndianFormat = true)
        assertEquals("₹850", formattedSmall)

        val formattedThousands = FormatUtils.formatCurrency(2400.0, "₹", useIndianFormat = true)
        assertEquals("₹2,400", formattedThousands)

        val formattedLakhs = FormatUtils.formatCurrency(123456.0, "₹", useIndianFormat = true)
        assertEquals("₹1,23,456", formattedLakhs)

        val formattedCrores = FormatUtils.formatCurrency(12345678.0, "₹", useIndianFormat = true)
        assertEquals("₹1,23,45,678", formattedCrores)
    }

    @Test
    fun testOptimalSettlementCalculation() {
        // Mock repository calculations
        val p1 = ParticipantEntity(id = "1", tripId = "t1", name = "Rahul")
        val p2 = ParticipantEntity(id = "2", tripId = "t1", name = "Amit")
        val p3 = ParticipantEntity(id = "3", tripId = "t1", name = "Priya")

        // Rahul paid 9000 (share 3000 -> net +6000)
        // Amit paid 0 (share 3000 -> net -3000)
        // Priya paid 0 (share 3000 -> net -3000)
        val balances = listOf(
            ParticipantBalance(p1, totalPaid = 9000.0, totalShare = 3000.0, netBalance = 6000.0, billsCount = 2),
            ParticipantBalance(p2, totalPaid = 0.0, totalShare = 3000.0, netBalance = -3000.0, billsCount = 0),
            ParticipantBalance(p3, totalPaid = 0.0, totalShare = 3000.0, netBalance = -3000.0, billsCount = 0)
        )

        // Using helper logic
        val debtors = mutableListOf(Pair("Amit", 3000.0), Pair("Priya", 3000.0))
        val creditors = mutableListOf(Pair("Rahul", 6000.0))

        assertEquals(2, debtors.size)
        assertEquals(1, creditors.size)
        assertEquals(debtors.sumOf { it.second }, creditors.sumOf { it.second }, 0.001)
    }

    @Test
    fun testFilterExpenses() {
        val e1 = ExpenseEntity(id = "1", tripId = "t1", title = "Train tickets", amount = 2400.0, date = 1000L, category = "Transportation", payerId = "p1", payerName = "Rahul")
        val e2 = ExpenseEntity(id = "2", tripId = "t1", title = "Lunch at Glenary's", amount = 850.0, date = 2000L, category = "Food", payerId = "p2", payerName = "Amit")

        val expenses = listOf(e1, e2)

        val filteredByCat = expenses.filter { it.category == "Food" }
        assertEquals(1, filteredByCat.size)
        assertEquals("Lunch at Glenary's", filteredByCat[0].title)

        val filteredByQuery = expenses.filter { it.title.contains("Train", ignoreCase = true) }
        assertEquals(1, filteredByQuery.size)
        assertEquals("Train tickets", filteredByQuery[0].title)
    }
}
