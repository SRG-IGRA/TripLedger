package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Leaderboard
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CategorySummary
import com.example.data.model.DailySpendingSummary
import com.example.data.model.ExpenseEntity
import com.example.data.model.ParticipantEntity
import com.example.data.model.PersonSpendingSummary
import com.example.data.model.TripEntity
import com.example.data.model.TripStatus
import com.example.ui.components.CategoryDonutChart
import com.example.ui.components.DailyTrendChart
import com.example.ui.components.ExpenseItemCard
import com.example.ui.components.FormatUtils
import com.example.ui.components.PersonBarChart
import com.example.ui.components.StatCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripDashboardScreen(
    trip: TripEntity,
    status: TripStatus,
    participants: List<ParticipantEntity>,
    expenses: List<ExpenseEntity>,
    totalSpent: Double,
    averagePerDay: Double,
    categorySummaries: List<CategorySummary>,
    personSpendingSummaries: List<PersonSpendingSummary>,
    dailySpendingSummaries: List<DailySpendingSummary>,
    onNavigateBack: () -> Unit,
    onNavigateToAddExpense: () -> Unit,
    onNavigateToEditExpense: (ExpenseEntity) -> Unit,
    onDeleteExpense: (ExpenseEntity) -> Unit,
    onNavigateToDaily: () -> Unit,
    onNavigateToCategories: () -> Unit,
    onNavigateToPeople: () -> Unit,
    onNavigateToSettlement: () -> Unit,
    onNavigateToAllExpenses: () -> Unit,
    onCategoryFilterSelected: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expenseToDelete by remember { mutableStateOf<ExpenseEntity?>(null) }

    val highestExpense = expenses.maxByOrNull { it.amount }
    val topPayer = personSpendingSummaries.maxByOrNull { it.totalPaid }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = trip.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(12.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = trip.destination,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("dashboard_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    val statusText = when (status) {
                        TripStatus.UPCOMING -> "Upcoming"
                        TripStatus.ONGOING -> "Ongoing"
                        TripStatus.COMPLETED -> "Completed"
                    }
                    val statusBg = when (status) {
                        TripStatus.UPCOMING -> Color(0xFFFEF3C7)
                        TripStatus.ONGOING -> Color(0xFFD1FAE5)
                        TripStatus.COMPLETED -> Color(0xFFF1F5F9)
                    }
                    val statusFg = when (status) {
                        TripStatus.UPCOMING -> Color(0xFFB45309)
                        TripStatus.ONGOING -> Color(0xFF047857)
                        TripStatus.COMPLETED -> Color(0xFF475569)
                    }
                    Box(
                        modifier = Modifier
                            .padding(end = 12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(statusBg)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusFg,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onNavigateToAddExpense,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("dashboard_add_expense_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Expense")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                // Quick Navigation Chips / Bar
                QuickNavigationTabs(
                    onDailyClick = onNavigateToDaily,
                    onCategoriesClick = onNavigateToCategories,
                    onPeopleClick = onNavigateToPeople,
                    onSettlementClick = onNavigateToSettlement,
                    onAllExpensesClick = onNavigateToAllExpenses
                )
            }

            // Summary Cards Grid (Total, Count, People, Avg/Day, Highest, Top Payer)
            item {
                Text(
                    text = "Trip Overview",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        title = "Total Spent",
                        value = FormatUtils.formatCurrency(totalSpent, trip.currencySymbol),
                        icon = Icons.Default.AccountBalanceWallet,
                        accentColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Expenses",
                        value = "${expenses.size} bills",
                        icon = Icons.Default.Receipt,
                        accentColor = Color(0xFF0D9488),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        title = "Participants",
                        value = "${participants.size} travelers",
                        icon = Icons.Default.Group,
                        accentColor = Color(0xFF7C3AED),
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Avg / Day",
                        value = FormatUtils.formatCurrency(averagePerDay, trip.currencySymbol),
                        icon = Icons.Default.Today,
                        accentColor = Color(0xFFEA580C),
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatCard(
                        title = "Highest Expense",
                        value = if (highestExpense != null) FormatUtils.formatCurrency(highestExpense.amount, trip.currencySymbol) else "—",
                        subtitle = highestExpense?.title ?: "None yet",
                        icon = Icons.Default.Star,
                        accentColor = Color(0xFFD97706),
                        modifier = Modifier.weight(1f)
                    )
                    StatCard(
                        title = "Top Payer",
                        value = if (topPayer != null && topPayer.totalPaid > 0) topPayer.participantName else "—",
                        subtitle = if (topPayer != null && topPayer.totalPaid > 0) FormatUtils.formatCurrency(topPayer.totalPaid, trip.currencySymbol) else "None",
                        icon = Icons.Default.Leaderboard,
                        accentColor = Color(0xFF2563EB),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Category Donut Chart
            item {
                CategoryDonutChart(
                    categories = categorySummaries,
                    totalAmount = totalSpent,
                    currencySymbol = trip.currencySymbol,
                    onCategoryClick = { categoryName ->
                        onCategoryFilterSelected(categoryName)
                        onNavigateToAllExpenses()
                    }
                )
            }

            // Spending by Person
            item {
                PersonBarChart(
                    persons = personSpendingSummaries,
                    totalSpent = totalSpent,
                    currencySymbol = trip.currencySymbol,
                    onPersonClick = { onNavigateToPeople() }
                )
            }

            // Daily Spending Trend
            if (dailySpendingSummaries.isNotEmpty()) {
                item {
                    DailyTrendChart(
                        dailyList = dailySpendingSummaries,
                        currencySymbol = trip.currencySymbol,
                        onDayClick = { onNavigateToDaily() }
                    )
                }
            }

            // Recent Expenses Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Recent Expenses",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onNavigateToAllExpenses, modifier = Modifier.testTag("view_all_expenses_btn")) {
                        Text("View All (${expenses.size})")
                    }
                }
            }

            if (expenses.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No expenses recorded yet. Tap + to add the first bill!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                val recent = expenses.take(5)
                items(recent, key = { it.id }) { expense ->
                    ExpenseItemCard(
                        expense = expense,
                        currencySymbol = trip.currencySymbol,
                        onEdit = { onNavigateToEditExpense(expense) },
                        onDelete = { expenseToDelete = expense }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }

    expenseToDelete?.let { expense ->
        AlertDialog(
            onDismissRequest = { expenseToDelete = null },
            title = { Text("Delete Expense?") },
            text = { Text("Are you sure you want to delete \"${expense.title}\" (${trip.currencySymbol}${expense.amount})? This will update all totals.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteExpense(expense)
                        expenseToDelete = null
                    },
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error
                    ),
                    modifier = Modifier.testTag("confirm_delete_expense_button")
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

@Composable
private fun QuickNavigationTabs(
    onDailyClick: () -> Unit,
    onCategoriesClick: () -> Unit,
    onPeopleClick: () -> Unit,
    onSettlementClick: () -> Unit,
    onAllExpensesClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            QuickTabItem(
                icon = Icons.Default.CalendarToday,
                label = "Daily",
                onClick = onDailyClick,
                tag = "tab_daily"
            )
            QuickTabItem(
                icon = Icons.Default.PieChart,
                label = "Categories",
                onClick = onCategoriesClick,
                tag = "tab_categories"
            )
            QuickTabItem(
                icon = Icons.Default.Group,
                label = "People",
                onClick = onPeopleClick,
                tag = "tab_people"
            )
            QuickTabItem(
                icon = Icons.Default.Handshake,
                label = "Settle",
                onClick = onSettlementClick,
                tag = "tab_settle"
            )
            QuickTabItem(
                icon = Icons.Default.Receipt,
                label = "All Bills",
                onClick = onAllExpensesClick,
                tag = "tab_all_bills"
            )
        }
    }
}

@Composable
private fun QuickTabItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    tag: String
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(tag)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Medium
        )
    }
}
