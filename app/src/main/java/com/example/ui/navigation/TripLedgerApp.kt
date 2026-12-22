package com.example.ui.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.ExpenseEntity
import com.example.ui.screens.AddEditExpenseScreen
import com.example.ui.screens.AllExpensesFilterScreen
import com.example.ui.screens.CategoriesReportScreen
import com.example.ui.screens.DailyExpensesScreen
import com.example.ui.screens.PeopleReportScreen
import com.example.ui.screens.SettlementScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TripDashboardScreen
import com.example.ui.screens.TripListScreen
import com.example.ui.theme.TripLedgerTheme
import com.example.ui.viewmodel.TripLedgerViewModel

enum class AppScreen {
    TRIP_LIST,
    TRIP_DASHBOARD,
    ADD_EDIT_EXPENSE,
    DAILY_EXPENSES,
    CATEGORIES_REPORT,
    PEOPLE_REPORT,
    SETTLEMENT,
    ALL_EXPENSES,
    SETTINGS
}

@Composable
fun TripLedgerApp(
    viewModel: TripLedgerViewModel = viewModel(),
    modifier: Modifier = Modifier
) {
    val trips by viewModel.trips.collectAsState()
    val selectedTrip by viewModel.selectedTrip.collectAsState()
    val participants by viewModel.participants.collectAsState()
    val expenses by viewModel.expenses.collectAsState()
    val splits by viewModel.splits.collectAsState()
    val filteredExpenses by viewModel.filteredExpenses.collectAsState()
    val filterState by viewModel.filterState.collectAsState()
    val appSettings by viewModel.appSettings.collectAsState()
    val customCategories by viewModel.customCategories.collectAsState()

    val totalSpent by viewModel.totalTripExpenses.collectAsState()
    val categorySummaries by viewModel.categorySummaries.collectAsState()
    val personSpendingSummaries by viewModel.personSpendingSummaries.collectAsState()
    val dailySpendingSummaries by viewModel.dailySpendingSummaries.collectAsState()
    val participantBalances by viewModel.participantBalances.collectAsState()
    val settlementTransfers by viewModel.settlementTransfers.collectAsState()

    var currentScreen by remember { mutableStateOf(AppScreen.TRIP_LIST) }
    var expenseToEdit by remember { mutableStateOf<ExpenseEntity?>(null) }
    var previousScreenBeforeExpense by remember { mutableStateOf(AppScreen.TRIP_DASHBOARD) }

    TripLedgerTheme(themePreference = appSettings.themeMode) {
        Surface(modifier = modifier.fillMaxSize()) {
            Crossfade(targetState = currentScreen, label = "ScreenTransition") { screen ->
                when (screen) {
                    AppScreen.TRIP_LIST -> {
                        TripListScreen(
                            trips = trips,
                            appSettings = appSettings,
                            onTripSelected = { tripId ->
                                viewModel.selectTrip(tripId)
                                currentScreen = AppScreen.TRIP_DASHBOARD
                            },
                            onNavigateToSettings = {
                                currentScreen = AppScreen.SETTINGS
                            },
                            onCreateTrip = { name, dest, start, end, desc, parts, code, sym ->
                                viewModel.createTrip(name, dest, start, end, desc, parts, code, sym) {
                                    currentScreen = AppScreen.TRIP_DASHBOARD
                                }
                            },
                            onUpdateTrip = { viewModel.updateTrip(it) },
                            onDeleteTrip = { viewModel.deleteTrip(it) {} },
                            onResetSampleData = { viewModel.resetToSampleData() }
                        )
                    }

                    AppScreen.TRIP_DASHBOARD -> {
                        BackHandler {
                            viewModel.selectTrip(null)
                            currentScreen = AppScreen.TRIP_LIST
                        }
                        selectedTrip?.let { currentTrip ->
                            TripDashboardScreen(
                                trip = currentTrip,
                                status = viewModel.getTripStatus(currentTrip),
                                participants = participants,
                                expenses = expenses,
                                totalSpent = totalSpent,
                                averagePerDay = viewModel.calculateAveragePerDay(currentTrip, totalSpent),
                                categorySummaries = categorySummaries,
                                personSpendingSummaries = personSpendingSummaries,
                                dailySpendingSummaries = dailySpendingSummaries,
                                onNavigateBack = {
                                    viewModel.selectTrip(null)
                                    currentScreen = AppScreen.TRIP_LIST
                                },
                                onNavigateToAddExpense = {
                                    expenseToEdit = null
                                    previousScreenBeforeExpense = AppScreen.TRIP_DASHBOARD
                                    currentScreen = AppScreen.ADD_EDIT_EXPENSE
                                },
                                onNavigateToEditExpense = { exp ->
                                    expenseToEdit = exp
                                    previousScreenBeforeExpense = AppScreen.TRIP_DASHBOARD
                                    currentScreen = AppScreen.ADD_EDIT_EXPENSE
                                },
                                onDeleteExpense = { viewModel.deleteExpense(it) },
                                onNavigateToDaily = { currentScreen = AppScreen.DAILY_EXPENSES },
                                onNavigateToCategories = { currentScreen = AppScreen.CATEGORIES_REPORT },
                                onNavigateToPeople = { currentScreen = AppScreen.PEOPLE_REPORT },
                                onNavigateToSettlement = { currentScreen = AppScreen.SETTLEMENT },
                                onNavigateToAllExpenses = { currentScreen = AppScreen.ALL_EXPENSES },
                                onCategoryFilterSelected = { cat ->
                                    viewModel.updateFilter(filterState.copy(category = cat))
                                }
                            )
                        } ?: run {
                            // If trip was deleted or unselected
                            currentScreen = AppScreen.TRIP_LIST
                        }
                    }

                    AppScreen.ADD_EDIT_EXPENSE -> {
                        BackHandler {
                            currentScreen = previousScreenBeforeExpense
                        }
                        selectedTrip?.let { currentTrip ->
                            val existingSplits = if (expenseToEdit != null) {
                                splits.filter { it.expenseId == expenseToEdit?.id }
                            } else emptyList()

                            AddEditExpenseScreen(
                                trip = currentTrip,
                                participants = participants,
                                customCategories = customCategories,
                                existingExpense = expenseToEdit,
                                existingSplits = existingSplits,
                                onSaveExpense = { exp, targetParticipantIds, customSplits ->
                                    viewModel.saveExpense(
                                        expense = exp,
                                        selectedParticipantIds = targetParticipantIds,
                                        customSplits = customSplits,
                                        onSaved = { currentScreen = previousScreenBeforeExpense }
                                    )
                                },
                                onAddCustomCategory = { viewModel.addCustomCategory(it) },
                                onNavigateBack = { currentScreen = previousScreenBeforeExpense }
                            )
                        } ?: run {
                            currentScreen = AppScreen.TRIP_LIST
                        }
                    }

                    AppScreen.DAILY_EXPENSES -> {
                        BackHandler {
                            currentScreen = AppScreen.TRIP_DASHBOARD
                        }
                        selectedTrip?.let { currentTrip ->
                            DailyExpensesScreen(
                                trip = currentTrip,
                                dailyList = dailySpendingSummaries,
                                onNavigateBack = { currentScreen = AppScreen.TRIP_DASHBOARD },
                                onNavigateToAddExpense = {
                                    expenseToEdit = null
                                    previousScreenBeforeExpense = AppScreen.DAILY_EXPENSES
                                    currentScreen = AppScreen.ADD_EDIT_EXPENSE
                                },
                                onNavigateToEditExpense = { exp ->
                                    expenseToEdit = exp
                                    previousScreenBeforeExpense = AppScreen.DAILY_EXPENSES
                                    currentScreen = AppScreen.ADD_EDIT_EXPENSE
                                },
                                onDeleteExpense = { viewModel.deleteExpense(it) }
                            )
                        } ?: run {
                            currentScreen = AppScreen.TRIP_LIST
                        }
                    }

                    AppScreen.CATEGORIES_REPORT -> {
                        BackHandler {
                            currentScreen = AppScreen.TRIP_DASHBOARD
                        }
                        selectedTrip?.let { currentTrip ->
                            CategoriesReportScreen(
                                trip = currentTrip,
                                categorySummaries = categorySummaries,
                                totalSpent = totalSpent,
                                onCategoryClick = { catName ->
                                    viewModel.updateFilter(filterState.copy(category = catName))
                                    currentScreen = AppScreen.ALL_EXPENSES
                                },
                                onNavigateBack = { currentScreen = AppScreen.TRIP_DASHBOARD }
                            )
                        } ?: run {
                            currentScreen = AppScreen.TRIP_LIST
                        }
                    }

                    AppScreen.PEOPLE_REPORT -> {
                        BackHandler {
                            currentScreen = AppScreen.TRIP_DASHBOARD
                        }
                        selectedTrip?.let { currentTrip ->
                            PeopleReportScreen(
                                trip = currentTrip,
                                participants = participants,
                                expenses = expenses,
                                personSummaries = personSpendingSummaries,
                                totalSpent = totalSpent,
                                onAddParticipant = { viewModel.addParticipant(currentTrip.id, it) },
                                onRemoveParticipant = { viewModel.removeParticipant(it) },
                                onEditExpense = { exp ->
                                    expenseToEdit = exp
                                    previousScreenBeforeExpense = AppScreen.PEOPLE_REPORT
                                    currentScreen = AppScreen.ADD_EDIT_EXPENSE
                                },
                                onDeleteExpense = { viewModel.deleteExpense(it) },
                                onNavigateBack = { currentScreen = AppScreen.TRIP_DASHBOARD }
                            )
                        } ?: run {
                            currentScreen = AppScreen.TRIP_LIST
                        }
                    }

                    AppScreen.SETTLEMENT -> {
                        BackHandler {
                            currentScreen = AppScreen.TRIP_DASHBOARD
                        }
                        selectedTrip?.let { currentTrip ->
                            SettlementScreen(
                                trip = currentTrip,
                                balances = participantBalances,
                                transfers = settlementTransfers,
                                onNavigateBack = { currentScreen = AppScreen.TRIP_DASHBOARD }
                            )
                        } ?: run {
                            currentScreen = AppScreen.TRIP_LIST
                        }
                    }

                    AppScreen.ALL_EXPENSES -> {
                        BackHandler {
                            currentScreen = AppScreen.TRIP_DASHBOARD
                        }
                        selectedTrip?.let { currentTrip ->
                            AllExpensesFilterScreen(
                                trip = currentTrip,
                                participants = participants,
                                filteredExpenses = filteredExpenses,
                                fullExpenses = expenses,
                                filterState = filterState,
                                onFilterChange = { viewModel.updateFilter(it) },
                                onResetFilter = { viewModel.resetFilter() },
                                onEditExpense = { exp ->
                                    expenseToEdit = exp
                                    previousScreenBeforeExpense = AppScreen.ALL_EXPENSES
                                    currentScreen = AppScreen.ADD_EDIT_EXPENSE
                                },
                                onDeleteExpense = { viewModel.deleteExpense(it) },
                                onExportCsv = { viewModel.exportCurrentTripCsv() },
                                onNavigateBack = { currentScreen = AppScreen.TRIP_DASHBOARD }
                            )
                        } ?: run {
                            currentScreen = AppScreen.TRIP_LIST
                        }
                    }

                    AppScreen.SETTINGS -> {
                        BackHandler {
                            currentScreen = if (selectedTrip != null) AppScreen.TRIP_DASHBOARD else AppScreen.TRIP_LIST
                        }
                        SettingsScreen(
                            settings = appSettings,
                            customCategories = customCategories,
                            onSaveSettings = { viewModel.saveSettings(it) },
                            onAddCustomCategory = { viewModel.addCustomCategory(it) },
                            onDeleteCustomCategory = { viewModel.deleteCustomCategory(it) },
                            onResetToSampleData = { viewModel.resetToSampleData() },
                            onClearAllData = { viewModel.clearAllData() },
                            onNavigateBack = {
                                currentScreen = if (selectedTrip != null) AppScreen.TRIP_DASHBOARD else AppScreen.TRIP_LIST
                            }
                        )
                    }
                }
            }
        }
    }
}
