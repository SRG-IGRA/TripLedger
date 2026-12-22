package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ExpenseEntity
import com.example.data.model.ExpenseFilterState
import com.example.data.model.ExpenseSortOrder
import com.example.data.model.ParticipantEntity
import com.example.data.model.TripEntity
import com.example.ui.components.ExpenseItemCard
import com.example.ui.components.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AllExpensesFilterScreen(
    trip: TripEntity,
    participants: List<ParticipantEntity>,
    filteredExpenses: List<ExpenseEntity>,
    fullExpenses: List<ExpenseEntity>,
    filterState: ExpenseFilterState,
    onFilterChange: (ExpenseFilterState) -> Unit,
    onResetFilter: () -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onExportCsv: () -> String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var expenseToDelete by remember { mutableStateOf<ExpenseEntity?>(null) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var showCsvDialog by remember { mutableStateOf(false) }
    var generatedCsvContent by remember { mutableStateOf("") }

    val filteredSum = remember(filteredExpenses) { filteredExpenses.sumOf { it.amount } }
    val fullSum = remember(fullExpenses) { fullExpenses.sumOf { it.amount } }

    val availableCategories = remember(fullExpenses) {
        fullExpenses.map { it.category }.distinct().sorted()
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text("Expenses & Filter", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("filter_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            generatedCsvContent = onExportCsv()
                            showCsvDialog = true
                        },
                        modifier = Modifier.testTag("export_csv_btn")
                    ) {
                        Icon(Icons.Default.FileDownload, contentDescription = "Export CSV")
                    }
                    Box {
                        IconButton(
                            onClick = { sortMenuExpanded = true },
                            modifier = Modifier.testTag("sort_expenses_btn")
                        ) {
                            Icon(Icons.Default.Sort, contentDescription = "Sort")
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Date (Newest first)") },
                                onClick = {
                                    onFilterChange(filterState.copy(sortOrder = ExpenseSortOrder.DATE_DESC))
                                    sortMenuExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Date (Oldest first)") },
                                onClick = {
                                    onFilterChange(filterState.copy(sortOrder = ExpenseSortOrder.DATE_ASC))
                                    sortMenuExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Amount (Highest first)") },
                                onClick = {
                                    onFilterChange(filterState.copy(sortOrder = ExpenseSortOrder.AMOUNT_DESC))
                                    sortMenuExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Amount (Lowest first)") },
                                onClick = {
                                    onFilterChange(filterState.copy(sortOrder = ExpenseSortOrder.AMOUNT_ASC))
                                    sortMenuExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Category (A-Z)") },
                                onClick = {
                                    onFilterChange(filterState.copy(sortOrder = ExpenseSortOrder.CATEGORY_ASC))
                                    sortMenuExpanded = false
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Payer (A-Z)") },
                                onClick = {
                                    onFilterChange(filterState.copy(sortOrder = ExpenseSortOrder.PAYER_ASC))
                                    sortMenuExpanded = false
                                }
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                // Search Input
                OutlinedTextField(
                    value = filterState.searchQuery,
                    onValueChange = { onFilterChange(filterState.copy(searchQuery = it)) },
                    placeholder = { Text("Search description, notes, category...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (filterState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onFilterChange(filterState.copy(searchQuery = "")) }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().testTag("search_expenses_input"),
                    singleLine = true
                )
            }

            // Category Chips Filter
            item {
                Column {
                    Text(
                        text = "Filter by Category",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = filterState.category == null,
                                onClick = { onFilterChange(filterState.copy(category = null)) },
                                label = { Text("All Categories") }
                            )
                        }
                        items(availableCategories) { cat ->
                            FilterChip(
                                selected = filterState.category == cat,
                                onClick = {
                                    val newCat = if (filterState.category == cat) null else cat
                                    onFilterChange(filterState.copy(category = newCat))
                                },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            }

            // Payer Chips Filter
            item {
                Column {
                    Text(
                        text = "Filter by Payer",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            FilterChip(
                                selected = filterState.payerId == null,
                                onClick = { onFilterChange(filterState.copy(payerId = null)) },
                                label = { Text("All Payers") }
                            )
                        }
                        items(participants) { part ->
                            FilterChip(
                                selected = filterState.payerId == part.id,
                                onClick = {
                                    val newPayer = if (filterState.payerId == part.id) null else part.id
                                    onFilterChange(filterState.copy(payerId = newPayer))
                                },
                                label = { Text(part.name) }
                            )
                        }
                    }
                }
            }

            // Totals Banner: Distinguish filtered results vs full trip total
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            val isFiltered = filterState.searchQuery.isNotBlank() ||
                                    filterState.category != null ||
                                    filterState.payerId != null ||
                                    filterState.startDate != null ||
                                    filterState.endDate != null

                            Text(
                                text = if (isFiltered) "Filtered: ${filteredExpenses.size} of ${fullExpenses.size} bills"
                                else "All Expenses (${fullExpenses.size} bills)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Filtered: ${FormatUtils.formatCurrency(filteredSum, trip.currencySymbol)}  •  Full Trip: ${FormatUtils.formatCurrency(fullSum, trip.currencySymbol)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        val hasActiveFilters = filterState.searchQuery.isNotBlank() ||
                                filterState.category != null ||
                                filterState.payerId != null
                        if (hasActiveFilters) {
                            TextButton(onClick = onResetFilter, modifier = Modifier.testTag("reset_filters_btn")) {
                                Text("Reset")
                            }
                        }
                    }
                }
            }

            if (filteredExpenses.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No expenses match the current filter criteria.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(filteredExpenses, key = { it.id }) { expense ->
                    ExpenseItemCard(
                        expense = expense,
                        currencySymbol = trip.currencySymbol,
                        onEdit = { onEditExpense(expense) },
                        onDelete = { expenseToDelete = expense }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }

    if (showCsvDialog) {
        AlertDialog(
            onDismissRequest = { showCsvDialog = false },
            title = { Text("CSV Export Preview") },
            text = {
                Column {
                    Text(
                        text = "Trip expense records exported with dates, titles, categories, payers, and splits.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = generatedCsvContent,
                        onValueChange = {},
                        readOnly = true,
                        maxLines = 8,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("TripLedger CSV", generatedCsvContent)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "CSV copied to clipboard!", Toast.LENGTH_SHORT).show()
                        showCsvDialog = false
                    },
                    modifier = Modifier.testTag("copy_csv_button")
                ) {
                    Text("Copy CSV")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCsvDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    expenseToDelete?.let { expense ->
        AlertDialog(
            onDismissRequest = { expenseToDelete = null },
            title = { Text("Delete Expense?") },
            text = { Text("Are you sure you want to delete \"${expense.title}\"?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteExpense(expense)
                        expenseToDelete = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { expenseToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
