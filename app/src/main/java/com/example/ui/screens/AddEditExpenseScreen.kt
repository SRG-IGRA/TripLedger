package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.CustomCategoryEntity
import com.example.data.model.ExpenseEntity
import com.example.data.model.ExpenseSplitEntity
import com.example.data.model.ParticipantEntity
import com.example.data.model.TripEntity
import com.example.ui.components.FormatUtils
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditExpenseScreen(
    trip: TripEntity,
    participants: List<ParticipantEntity>,
    customCategories: List<CustomCategoryEntity>,
    existingExpense: ExpenseEntity?,
    existingSplits: List<ExpenseSplitEntity>,
    onSaveExpense: (ExpenseEntity, List<String>, Map<String, Double>) -> Unit,
    onAddCustomCategory: (String) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var title by remember { mutableStateOf(existingExpense?.title ?: "") }
    var amountText by remember {
        mutableStateOf(if (existingExpense != null) existingExpense.amount.toString() else "")
    }
    var selectedDate by remember {
        mutableLongStateOf(existingExpense?.date ?: System.currentTimeMillis())
    }
    var selectedCategory by remember {
        mutableStateOf(existingExpense?.category ?: "Food and restaurants")
    }

    val activeParticipants = participants.filter { !it.isArchived }
    var selectedPayer by remember {
        mutableStateOf(
            activeParticipants.find { it.id == existingExpense?.payerId }
                ?: activeParticipants.firstOrNull()
        )
    }

    var notes by remember { mutableStateOf(existingExpense?.notes ?: "") }
    var splitType by remember {
        mutableStateOf(existingExpense?.splitType ?: "EQUAL_ALL")
    }

    // Split state
    val selectedParticipantIds = remember {
        val initialSelected = if (existingExpense != null && existingSplits.isNotEmpty()) {
            existingSplits.map { it.participantId }
        } else {
            activeParticipants.map { it.id }
        }
        mutableStateOf(initialSelected.toSet())
    }

    val customSplitAmounts = remember {
        val map = mutableStateMapOf<String, String>()
        if (existingSplits.isNotEmpty() && existingExpense?.splitType == "CUSTOM_AMOUNTS") {
            existingSplits.forEach { map[it.participantId] = it.allocatedAmount.toString() }
        } else {
            activeParticipants.forEach { map[it.id] = "" }
        }
        map
    }

    var isSubmitting by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryInput by remember { mutableStateOf("") }
    var payerDropdownExpanded by remember { mutableStateOf(false) }

    val allCategories = remember(customCategories) {
        val list = FormatUtils.STANDARD_CATEGORIES.toMutableList()
        customCategories.forEach { if (!list.contains(it.name)) list.add(it.name) }
        list
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (existingExpense == null) "Add Expense" else "Edit Expense",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack, modifier = Modifier.testTag("back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                // Amount Input
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Amount *",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = trip.currencySymbol,
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            OutlinedTextField(
                                value = amountText,
                                onValueChange = { amountText = it },
                                placeholder = { Text("0.00") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth().testTag("expense_amount_input"),
                                textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }

            item {
                // Title
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Expense Title / Purpose *") },
                    placeholder = { Text("e.g. Lunch, Train tickets, Taxi") },
                    modifier = Modifier.fillMaxWidth().testTag("expense_title_input"),
                    singleLine = true
                )
            }

            item {
                // Date & Time
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { showDatePicker = true },
                        modifier = Modifier.weight(1f).testTag("select_expense_date_btn")
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Date: ${FormatUtils.formatDate(selectedDate, "dd MMM yyyy")}")
                    }
                }
            }

            item {
                // Payer selection
                Text(
                    text = "Paid By *",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))

                ExposedDropdownMenuBox(
                    expanded = payerDropdownExpanded,
                    onExpandedChange = { payerDropdownExpanded = !payerDropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedPayer?.name ?: "Select Payer",
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = payerDropdownExpanded) },
                        leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                            .testTag("payer_dropdown")
                    )
                    ExposedDropdownMenu(
                        expanded = payerDropdownExpanded,
                        onDismissRequest = { payerDropdownExpanded = false }
                    ) {
                        activeParticipants.forEach { p ->
                            DropdownMenuItem(
                                text = { Text(p.name) },
                                onClick = {
                                    selectedPayer = p
                                    payerDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            item {
                // Category Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Category *",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = { showNewCategoryDialog = true },
                        modifier = Modifier.testTag("add_custom_category_btn")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Custom Category")
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    allCategories.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            leadingIcon = {
                                Icon(
                                    imageVector = FormatUtils.getCategoryIcon(cat),
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (isSelected) MaterialTheme.colorScheme.primary else FormatUtils.getCategoryColor(cat)
                                )
                            },
                            modifier = Modifier.testTag("category_chip_$cat")
                        )
                    }
                }
            }

            item {
                // Split Configuration
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "Split & Share Among Group",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val modes = listOf(
                                "EQUAL_ALL" to "Split Equally",
                                "EQUAL_SELECTED" to "Select Friends",
                                "CUSTOM_AMOUNTS" to "Custom Share",
                                "PAYER_ONLY" to "No Split"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    modes.forEach { (typeKey, label) ->
                                        val isChosen = splitType == typeKey
                                        FilterChip(
                                            selected = isChosen,
                                            onClick = { splitType = typeKey },
                                            label = { Text(label) },
                                            leadingIcon = if (isChosen) {
                                                { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                            } else null
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        when (splitType) {
                            "EQUAL_ALL" -> {
                                val parsed = amountText.toDoubleOrNull() ?: 0.0
                                val shareStr = if (activeParticipants.isNotEmpty()) String.format("%.2f", parsed / activeParticipants.size) else "0.00"
                                Text(
                                    text = "Split equally among all ${activeParticipants.size} participants (${trip.currencySymbol}$shareStr each).",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            "EQUAL_SELECTED" -> {
                                Text(
                                    text = "Select who shares this bill:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                activeParticipants.forEach { p ->
                                    val isChecked = selectedParticipantIds.value.contains(p.id)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val current = selectedParticipantIds.value.toMutableSet()
                                                if (isChecked) current.remove(p.id) else current.add(p.id)
                                                selectedParticipantIds.value = current
                                            }
                                            .padding(vertical = 4.dp)
                                    ) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { check ->
                                                val current = selectedParticipantIds.value.toMutableSet()
                                                if (check) current.add(p.id) else current.remove(p.id)
                                                selectedParticipantIds.value = current
                                            }
                                        )
                                        Text(p.name, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                            "CUSTOM_AMOUNTS" -> {
                                Text(
                                    text = "Specify exact amount for each participant:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                activeParticipants.forEach { p ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
                                    ) {
                                        Text(p.name, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                                        OutlinedTextField(
                                            value = customSplitAmounts[p.id] ?: "",
                                            onValueChange = { customSplitAmounts[p.id] = it },
                                            placeholder = { Text("0.00") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                            singleLine = true,
                                            modifier = Modifier.width(120.dp)
                                        )
                                    }
                                }
                            }
                            "PAYER_ONLY" -> {
                                Text(
                                    text = "Personal expense. Only ${selectedPayer?.name ?: "payer"} is responsible for this cost.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            item {
                // Notes
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Optional Notes or Location") },
                    placeholder = { Text("e.g. Receipt #1234, Glenary's cafe table 4") },
                    modifier = Modifier.fillMaxWidth().testTag("expense_notes_input"),
                    maxLines = 3
                )
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = {
                        if (isSubmitting) return@Button
                        val amt = amountText.toDoubleOrNull()
                        if (amt == null || amt <= 0.0) {
                            Toast.makeText(context, "Please enter a valid amount greater than zero", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        if (title.isBlank()) {
                            Toast.makeText(context, "Please enter an expense title", Toast.LENGTH_SHORT).show()
                            return@Button
                        }
                        val payer = selectedPayer
                        if (payer == null) {
                            Toast.makeText(context, "Please select who paid this bill", Toast.LENGTH_SHORT).show()
                            return@Button
                        }

                        val parsedCustomSplits = mutableMapOf<String, Double>()
                        if (splitType == "CUSTOM_AMOUNTS") {
                            activeParticipants.forEach { p ->
                                val share = customSplitAmounts[p.id]?.toDoubleOrNull() ?: 0.0
                                parsedCustomSplits[p.id] = share
                            }
                        }

                        isSubmitting = true
                        val expenseToSave = ExpenseEntity(
                            id = existingExpense?.id ?: UUID.randomUUID().toString(),
                            tripId = trip.id,
                            title = title.trim(),
                            amount = amt,
                            date = selectedDate,
                            category = selectedCategory,
                            payerId = payer.id,
                            payerName = payer.name,
                            splitType = splitType,
                            notes = notes.trim()
                        )

                        onSaveExpense(
                            expenseToSave,
                            selectedParticipantIds.value.toList(),
                            parsedCustomSplits
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_expense_button"),
                    enabled = !isSubmitting
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (existingExpense == null) "Save Expense" else "Update Expense",
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDate)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { selectedDate = it }
                        showDatePicker = false
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showNewCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showNewCategoryDialog = false },
            title = { Text("Add Custom Category") },
            text = {
                OutlinedTextField(
                    value = newCategoryInput,
                    onValueChange = { newCategoryInput = it },
                    label = { Text("Category Name") },
                    placeholder = { Text("e.g. Scuba diving, Souvenirs") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("new_category_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmed = newCategoryInput.trim()
                        if (trimmed.isNotEmpty()) {
                            onAddCustomCategory(trimmed)
                            selectedCategory = trimmed
                            newCategoryInput = ""
                            showNewCategoryDialog = false
                        }
                    },
                    modifier = Modifier.testTag("save_new_category_button")
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategoryDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
