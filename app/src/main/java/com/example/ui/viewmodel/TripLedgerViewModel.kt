package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.model.AppSettingsEntity
import com.example.data.model.CategorySummary
import com.example.data.model.CustomCategoryEntity
import com.example.data.model.DailySpendingSummary
import com.example.data.model.ExpenseEntity
import com.example.data.model.ExpenseFilterState
import com.example.data.model.ExpenseSplitEntity
import com.example.data.model.ParticipantBalance
import com.example.data.model.ParticipantEntity
import com.example.data.model.PersonSpendingSummary
import com.example.data.model.SettlementTransfer
import com.example.data.model.TripEntity
import com.example.data.model.TripStatus
import com.example.data.repository.TripLedgerRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.max

@OptIn(ExperimentalCoroutinesApi::class)
class TripLedgerViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: TripLedgerRepository

    init {
        val database = AppDatabase.getDatabase(application)
        repository = TripLedgerRepository(database)
        viewModelScope.launch {
            repository.checkAndSeedInitialData()
        }
    }

    val trips: StateFlow<List<TripEntity>> = repository.allTrips
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val appSettings: StateFlow<AppSettingsEntity> = repository.appSettings
        .combine(flowOf(Unit)) { s, _ -> s ?: AppSettingsEntity() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppSettingsEntity())

    val customCategories: StateFlow<List<CustomCategoryEntity>> = repository.customCategories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedTripId = MutableStateFlow<String?>(null)
    val selectedTripId: StateFlow<String?> = _selectedTripId.asStateFlow()

    fun selectTrip(tripId: String?) {
        _selectedTripId.value = tripId
        _filterState.value = ExpenseFilterState() // reset filters when switching trips
    }

    val selectedTrip: StateFlow<TripEntity?> = _selectedTripId.flatMapLatest { id ->
        if (id == null) flowOf(null) else repository.getTripById(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val participants: StateFlow<List<ParticipantEntity>> = _selectedTripId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.getParticipantsForTrip(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val expenses: StateFlow<List<ExpenseEntity>> = _selectedTripId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.getExpensesForTrip(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val splits: StateFlow<List<ExpenseSplitEntity>> = _selectedTripId.flatMapLatest { id ->
        if (id == null) flowOf(emptyList()) else repository.getSplitsForTrip(id)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _filterState = MutableStateFlow(ExpenseFilterState())
    val filterState: StateFlow<ExpenseFilterState> = _filterState.asStateFlow()

    fun updateFilter(filter: ExpenseFilterState) {
        _filterState.value = filter
    }

    fun resetFilter() {
        _filterState.value = ExpenseFilterState()
    }

    // Filtered expenses
    val filteredExpenses: StateFlow<List<ExpenseEntity>> = combine(
        expenses,
        _filterState
    ) { expList, filter ->
        repository.filterAndSortExpenses(expList, filter)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Aggregates & Dashboard metrics
    val totalTripExpenses: StateFlow<Double> = expenses.combine(flowOf(Unit)) { expList, _ ->
        expList.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val categorySummaries: StateFlow<List<CategorySummary>> = combine(
        expenses,
        totalTripExpenses
    ) { expList, total ->
        repository.calculateCategorySummaries(expList, total)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val personSpendingSummaries: StateFlow<List<PersonSpendingSummary>> = combine(
        expenses,
        participants,
        totalTripExpenses
    ) { expList, partList, total ->
        repository.calculatePersonSpending(expList, partList, total)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val dailySpendingSummaries: StateFlow<List<DailySpendingSummary>> = combine(
        expenses,
        splits,
        appSettings
    ) { expList, splitList, settings ->
        repository.calculateDailySpending(expList, splitList, settings.dateFormatPattern)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val participantBalances: StateFlow<List<ParticipantBalance>> = combine(
        expenses,
        splits,
        participants
    ) { expList, splitList, partList ->
        repository.calculateSettlementBalances(expList, splitList, partList)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val settlementTransfers: StateFlow<List<SettlementTransfer>> = participantBalances.combine(flowOf(Unit)) { balances, _ ->
        repository.calculateOptimalSettlements(balances)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Average expense per calendar day
    fun calculateAveragePerDay(trip: TripEntity?, total: Double): Double {
        if (trip == null || total <= 0.0) return 0.0
        val diffMillis = trip.endDate - trip.startDate
        val days = max(1L, TimeUnit.MILLISECONDS.toDays(diffMillis) + 1)
        return total / days
    }

    fun getTripStatus(trip: TripEntity): TripStatus {
        return repository.calculateTripStatus(trip.startDate, trip.endDate)
    }

    // Operations
    fun createTrip(
        name: String,
        destination: String,
        startDate: Long,
        endDate: Long,
        description: String,
        participants: List<String>,
        currencyCode: String = "INR",
        currencySymbol: String = "₹",
        onCreated: (String) -> Unit
    ) {
        viewModelScope.launch {
            val trip = TripEntity(
                name = name,
                destination = destination,
                startDate = startDate,
                endDate = endDate,
                description = description,
                currencyCode = currencyCode,
                currencySymbol = currencySymbol
            )
            val newId = repository.saveTrip(trip, participants)
            selectTrip(newId)
            onCreated(newId)
        }
    }

    fun updateTrip(trip: TripEntity) {
        viewModelScope.launch {
            repository.updateTrip(trip)
        }
    }

    fun deleteTrip(trip: TripEntity, onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.deleteTrip(trip)
            if (_selectedTripId.value == trip.id) {
                _selectedTripId.value = null
            }
            onDeleted()
        }
    }

    fun addParticipant(tripId: String, name: String) {
        viewModelScope.launch {
            repository.addParticipant(tripId, name)
        }
    }

    fun removeParticipant(participant: ParticipantEntity) {
        viewModelScope.launch {
            repository.removeParticipant(participant)
        }
    }

    fun saveExpense(
        expense: ExpenseEntity,
        selectedParticipantIds: List<String>,
        customSplits: Map<String, Double> = emptyMap(),
        onSaved: () -> Unit
    ) {
        viewModelScope.launch {
            repository.saveExpense(
                expense = expense,
                selectedParticipantIds = selectedParticipantIds,
                participants = participants.value,
                customSplits = customSplits
            )
            onSaved()
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            repository.deleteExpense(expense)
        }
    }

    fun addCustomCategory(name: String, colorHex: String = "#3B82F6") {
        viewModelScope.launch {
            repository.addCustomCategory(name, colorHex)
        }
    }

    fun deleteCustomCategory(category: CustomCategoryEntity) {
        viewModelScope.launch {
            repository.deleteCustomCategory(category)
        }
    }

    fun saveSettings(settings: AppSettingsEntity) {
        viewModelScope.launch {
            repository.saveSettings(settings)
        }
    }

    fun exportCurrentTripCsv(): String {
        val trip = selectedTrip.value ?: return ""
        return repository.exportExpensesToCsv(trip, expenses.value, splits.value)
    }

    fun resetToSampleData() {
        viewModelScope.launch {
            repository.clearAllData()
            repository.checkAndSeedInitialData()
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllData()
            _selectedTripId.value = null
        }
    }
}
