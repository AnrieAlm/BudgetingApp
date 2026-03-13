package com.example.assignment_01_expensetracker_3168178

import android.app.DatePickerDialog
import android.widget.NumberPicker
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Calendar
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.collections.component3
import kotlin.math.max
import kotlin.text.split


// ---------- Utility ----------
fun getMonthName(month: Int): String = when (month) {
    1 -> "Jan"
    2 -> "Feb"
    3 -> "Mar"
    4 -> "Apr"
    5 -> "May"
    6 -> "Jun"
    7 -> "Jul"
    8 -> "Aug"
    9 -> "Sept"
    10 -> "Oct"
    11 -> "Nov"
    12 -> "Dec"
    else -> "Unknown"
}

// ---------- Composables ----------
@Composable
fun MonthYearPicker(
    selectedMonth: Int,
    selectedYear: Int,
    onMonthChanged: (Int) -> Unit,
    onYearChanged: (Int) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Month", style = MaterialTheme.typography.labelMedium)
            AndroidNumberPicker(
                value = selectedMonth,
                minValue = 1,
                maxValue = 12,
                onValueChanged = onMonthChanged
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Year", style = MaterialTheme.typography.labelMedium)
            AndroidNumberPicker(
                value = selectedYear,
                minValue = 2020,
                maxValue = 2050,
                onValueChanged = onYearChanged
            )
        }
    }
}



@Composable
fun SheetCardWithActions(
    sheet: MonthlySheet,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onClick)
            ) {
                Text(text = "${getMonthName(sheet.month)} ${sheet.year}", style = MaterialTheme.typography.titleLarge)
                Text(text = "Income: €${String.format("%.2f", sheet.income)}", style = MaterialTheme.typography.bodyMedium)
            }

            Row {
                IconButton(onClick = onEdit) {
                    Icon(Icons.Filled.Edit, contentDescription = "Edit Sheet", tint = MaterialTheme.colorScheme.primary)
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Filled.Delete,
                        contentDescription = "Delete Sheet",
                        tint = MaterialTheme.colorScheme.error
                    )
                }

            }
        }
    }
}


@Composable
fun ExpenseList(expenses: List<ExpenseItem>) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        items(expenses) { expense -> ExpenseItemRow(expense) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(title: String) {
    TopAppBar(
        title = { Text(title) },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    )
}

@Composable
fun AddNewSheetButton(onClick: () -> Unit) {
    FloatingActionButton(onClick = onClick, modifier = Modifier.padding(16.dp)) {
        Text("+", style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
fun EditSheetDialog(
    sheet: MonthlySheet,
    onDismiss: () -> Unit,
    onSave: (MonthlySheet) -> Unit
) {
    var editedMonth by remember { mutableIntStateOf(sheet.month) }
    var editedYear by remember { mutableIntStateOf(sheet.year) }
    var editedIncome by remember { mutableStateOf(sheet.income.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Monthly Sheet") },
        text = {
            Column {
                Text("Select Month and Year:")
                MonthYearPicker(
                    selectedMonth = editedMonth,
                    selectedYear = editedYear,
                    onMonthChanged = { editedMonth = it },
                    onYearChanged = { editedYear = it }
                )
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedTextField(
                    value = editedIncome,
                    onValueChange = { editedIncome = it },
                    label = { Text("Income (€)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    sheet.copy(
                        month = editedMonth,
                        year = editedYear,
                        income = editedIncome.toDoubleOrNull() ?: sheet.income
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = { Button(onClick = onDismiss) { Text("Cancel") } }
    )
}

// ---------- Database helper functions (kept separate from UI composables) ----------
object DatabaseHelper {

    suspend fun loadSheetsFromDB(dbHelper: ExpenseDBOpenHelper): List<MonthlySheet> =
        withContext(Dispatchers.IO) {
            val db = dbHelper.readableDatabase
            val cursor = db.rawQuery(
                "SELECT * FROM ${ExpenseDBOpenHelper.TABLE_SHEETS} ORDER BY ${ExpenseDBOpenHelper.COLUMN_YEAR} DESC, ${ExpenseDBOpenHelper.COLUMN_MONTH} DESC",
                null
            )
            val list = mutableListOf<MonthlySheet>()
            while (cursor.moveToNext()) {
                list.add(
                    MonthlySheet(
                        id = cursor.getInt(cursor.getColumnIndexOrThrow(ExpenseDBOpenHelper.COLUMN_SHEET_ID)),
                        month = cursor.getInt(cursor.getColumnIndexOrThrow(ExpenseDBOpenHelper.COLUMN_MONTH)),
                        year = cursor.getInt(cursor.getColumnIndexOrThrow(ExpenseDBOpenHelper.COLUMN_YEAR)),
                        income = cursor.getDouble(cursor.getColumnIndexOrThrow(ExpenseDBOpenHelper.COLUMN_INCOME))
                    )
                )
            }
            cursor.close()
            list
        }

    suspend fun deleteSheet(dbHelper: ExpenseDBOpenHelper, sheetId: Int) =
        withContext(Dispatchers.IO) {
            val db = dbHelper.writableDatabase
            db.execSQL(
                "DELETE FROM ${ExpenseDBOpenHelper.TABLE_EXPENSES} WHERE ${ExpenseDBOpenHelper.COLUMN_FK_SHEET_ID}=?",
                arrayOf(sheetId)
            )
            db.execSQL(
                "DELETE FROM ${ExpenseDBOpenHelper.TABLE_SHEETS} WHERE ${ExpenseDBOpenHelper.COLUMN_SHEET_ID}=?",
                arrayOf(sheetId)
            )
        }

    suspend fun updateSheet(dbHelper: ExpenseDBOpenHelper, sheet: MonthlySheet) =
        withContext(Dispatchers.IO) {
            val db = dbHelper.writableDatabase
            db.execSQL(
                "UPDATE ${ExpenseDBOpenHelper.TABLE_SHEETS} SET ${ExpenseDBOpenHelper.COLUMN_MONTH}=?, ${ExpenseDBOpenHelper.COLUMN_YEAR}=?, ${ExpenseDBOpenHelper.COLUMN_INCOME}=? WHERE ${ExpenseDBOpenHelper.COLUMN_SHEET_ID}=?",
                arrayOf(sheet.month, sheet.year, sheet.income, sheet.id)
            )
        }

    suspend fun clearAllExpenseSheets(dbHelper: ExpenseDBOpenHelper) =
        withContext(Dispatchers.IO) {
            val db = dbHelper.writableDatabase
            db.execSQL("DELETE FROM ${ExpenseDBOpenHelper.TABLE_EXPENSES}")
            db.execSQL("DELETE FROM ${ExpenseDBOpenHelper.TABLE_SHEETS}")
        }
}


// ---------- Composable from Main Activity ----------

@Composable
@OptIn(ExperimentalMaterial3Api::class)
fun BottomBar(
    onAction: (String) -> Unit,
    onMonthSelected: (Int) -> Unit
)  {

    var showMonthMenu by remember { mutableStateOf(false) }

    BottomAppBar(
        containerColor = MaterialTheme.colorScheme.primary,
        actions = {

            // REFRESH
            IconButton(onClick = {  onAction("check") }) {
                Icon(
                    Icons.Filled.Refresh,
                    contentDescription = "Refresh",
                    tint = Color.White
                )
            }

            // MONTH FILTER DROPDOWN
            Box {
                IconButton(onClick = { showMonthMenu = true }) {
                    Icon(
                        Icons.Filled.DateRange,
                        contentDescription = "Filter by Month",
                        tint = Color.White
                    )
                }

                DropdownMenu(
                    expanded = showMonthMenu,
                    onDismissRequest = { showMonthMenu = false }
                ) {
                    for (month in 1..12) {
                        DropdownMenuItem(
                            text = { Text(getMonthName(month)) },
                            onClick = {
                                showMonthMenu = false

                                onMonthSelected(month)
                            }
                        )
                    }
                }
            }

            // VIEW ALL SHEETS
            IconButton(onClick = {  onAction("edit") }) {
                Icon(
                    Icons.Filled.Check,
                    contentDescription = "View All Sheets",
                    tint = Color.White
                )
            }

            // DELETE ALL
            IconButton(onClick = {  onAction("delete") }) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Clear All",
                    tint = Color.White
                )
            }

            IconButton(onClick = {  onAction("graph") }) {
                Icon(
                    Icons.Filled.Star,
                    contentDescription = "Refresh",
                    tint = Color.White
                )
            }
        }
    )
}



// ---------- Composable from Second Activity ----------
@Composable
fun AndroidNumberPicker(
    value: Int,
    minValue: Int,
    maxValue: Int,
    onValueChanged: (Int) -> Unit
) {
    AndroidView(
        factory = { context ->
            NumberPicker(context).apply {
                this.minValue = minValue
                this.maxValue = maxValue
                this.value = value
                this.setOnValueChangedListener { _, _, newValue ->
                    onValueChanged(newValue)
                }
            }
        },
        update = { view ->
            view.value = value
        }
    )
}



// ---------- Composable from Fourth Activity ----------


@Composable
fun ExpensePage(
    dbHelper: ExpenseDBOpenHelper,
    initialDate: String,
    month: Int,
    year: Int,
    providedSheetId: Int?,
    initialExpenses: List<ExpenseItem>,
    initialIncome: Double,
    onExpensesUpdated: (List<ExpenseItem>) -> Unit,
    onIncomeUpdated: (Double) -> Unit,
    onSaveAndExit: () -> Unit
) {
    val context = LocalContext.current

    // --- State Variables ---
    var currentDate by remember {
        mutableStateOf(
            Calendar.getInstance().let { "${it.get(Calendar.YEAR)}-${it.get(Calendar.MONTH)+1}-${it.get(Calendar.DAY_OF_MONTH)}" }
        )
    }
    var itemName by remember { mutableStateOf("") }
    var itemPrice by remember { mutableStateOf(0.0) }
    var expenseList by remember { mutableStateOf(initialExpenses) }
    var income by remember { mutableStateOf(initialIncome) }
    var showEditDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<ExpenseItem?>(null) }
    var showDatePickerDialog by remember { mutableStateOf(false) }
    var showPricePickerDialog by remember { mutableStateOf(false) }
    var showIncomeDialog by remember { mutableStateOf(false) }
    var sheetId by remember { mutableStateOf(providedSheetId) }

    // Update expense list and income when initial values change
    LaunchedEffect(initialExpenses) {
        expenseList = initialExpenses
    }
    LaunchedEffect(initialIncome) {
        income = initialIncome
    }

    // Get or Create Sheet ID (only if not provided)
    LaunchedEffect(Unit) {
        if (sheetId == null || sheetId == -1) {
            val existingSheets = dbHelper.getAllSheets()
            val matchingSheet = existingSheets.find { it.month == month && it.year == year }
            sheetId = matchingSheet?.id ?: dbHelper.insertSheet(month, year).toInt()
        }
    }

    // Load Expenses when Sheet ID available
    LaunchedEffect(sheetId) {
        if (sheetId != null && sheetId != -1) {
            expenseList = dbHelper.getExpensesForSheet(sheetId!!)
            onExpensesUpdated(expenseList)
        }
    }

    // Date picker dialog
    if (showDatePickerDialog) {
        val (currentYear, currentMonth, currentDay) = currentDate.split("-").map { it.toInt() }

        DatePickerDialog(
            context,
            { _, year, month, day ->
                currentDate = "$year-${month + 1}-$day"
                showDatePickerDialog = false
            },
            currentYear,
            currentMonth - 1, // Month is 0-based
            currentDay
        ).show()
    }

    // Calculate total expenses and remaining balance
    val totalExpenses = expenseList.sumOf { it.itemPrice }
    val remainingBalance = income - totalExpenses

    // --- Page Layout with Scaffold and FAB ---
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = onSaveAndExit,
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Favorite, contentDescription = "Save and Exit")
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            PageHeader(month, year)

            // Income Display Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
                    .clickable { showIncomeDialog = true },
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "Monthly Income",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                "€${String.format("%.2f", income)}",
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = { showIncomeDialog = true }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit Income")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Divider()
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Total Expenses:")
                        Text(
                            "€${String.format("%.2f", totalExpenses)}",
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Remaining Balance:",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            "€${String.format("%.2f", remainingBalance)}",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (remainingBalance >= 0)
                                MaterialTheme.colorScheme.primary
                            else
                                MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            ExpenseInput(
                itemName = itemName,
                itemPrice = itemPrice,
                onNameChange = { itemName = it },
                onPriceChange = { itemPrice = it.toDoubleOrNull() ?: 0.0 }
            )

            AddExpenseButton(
                itemName = itemName,
                itemPrice = itemPrice,
                sheetId = sheetId,
                currentDate = currentDate,
                dbHelper = dbHelper
            ) { newExpense ->
                expenseList = expenseList + newExpense
                onExpensesUpdated(expenseList)
                itemName = ""
                itemPrice = 0.0
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                "Expenses",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            ExpenseList(
                expenses = expenseList,
                onEdit = { editingItem = it; showEditDialog = true },
                onDelete = {
                    dbHelper.deleteExpense(it.id)
                    expenseList = expenseList.filter { e -> e.id != it.id }
                    onExpensesUpdated(expenseList)
                }
            )
        }
    }

    // Income Edit Dialog
    if (showIncomeDialog) {
        var tempIncome by remember { mutableStateOf(income.toString()) }

        AlertDialog(
            onDismissRequest = { showIncomeDialog = false },
            title = { Text("Edit Monthly Income") },
            text = {
                OutlinedTextField(
                    value = tempIncome,
                    onValueChange = { tempIncome = it },
                    label = { Text("Income (€)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    val newIncome = tempIncome.toDoubleOrNull() ?: 0.0
                    income = newIncome
                    onIncomeUpdated(newIncome)
                    showIncomeDialog = false
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                Button(onClick = { showIncomeDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showEditDialog && editingItem != null) {
        EditExpenseDialog(
            expense = editingItem!!,
            onDismiss = { showEditDialog = false },
            onSave = { editedExpense ->
                dbHelper.updateExpense(
                    editedExpense.id,
                    editedExpense.itemName,
                    editedExpense.itemPrice,
                    editedExpense.expenseDate
                )
                expenseList = expenseList.map { if (it.id == editedExpense.id) editedExpense else it }
                onExpensesUpdated(expenseList)
                showEditDialog = false
            },
            showDatePickerDialog = showDatePickerDialog,
            setShowDatePickerDialog = { showDatePickerDialog = it },
            onDateChange = { newDate -> editingItem = editingItem!!.copy(expenseDate = newDate) }
        )
    }

    // --- Optional: Price Picker Dialog (Using Book's Pattern) ---
    if (showPricePickerDialog) {
        AndroidNumberPicker(
            value = itemPrice.toInt(),
            onStateChanged = { newValue ->
                itemPrice = newValue.toDouble()
                showPricePickerDialog = false
            }
        )
    }
}

// ------------------- Composables -------------------

@Composable
fun PageHeader(month: Int, year: Int) {
    Text(
        text = "${getMonthName(month)}/$year",
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.padding(bottom = 16.dp)
    )
}

@Composable
fun DatePickerButton(currentDate: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(8.dp)
    ) {
        Text("Date: $currentDate")
    }
}

@Composable
fun ExpenseInput(
    itemName: String,
    itemPrice: Double,
    onNameChange: (String) -> Unit,
    onPriceChange: (String) -> Unit
) {
    OutlinedTextField(
        value = itemName,
        onValueChange = onNameChange,
        label = { Text("Item Name") },
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
    )
    OutlinedTextField(
        value = if (itemPrice == 0.0) "" else itemPrice.toString(),
        onValueChange = onPriceChange,
        label = { Text("Price") },
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
    )
}

@Composable
fun AddExpenseButton(
    itemName: String,
    itemPrice: Double,
    sheetId: Int?,
    currentDate: String,
    dbHelper: ExpenseDBOpenHelper,
    onAdded: (ExpenseItem) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        Button(
            onClick = {
                if (sheetId != null && itemName.isNotEmpty() && itemPrice > 0) {
                    val expenseId = dbHelper.insertExpense(sheetId, itemName, itemPrice, currentDate)
                    onAdded(ExpenseItem(expenseId.toInt(), sheetId, itemName, itemPrice, currentDate))
                }
            }
        ) {
            Text("Add")
        }
    }
}

@Composable
fun ExpenseList(
    expenses: List<ExpenseItem>,
    onEdit: (ExpenseItem) -> Unit,
    onDelete: (ExpenseItem) -> Unit
) {
    LazyColumn {
        items(expenses) { expense ->
            Card(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(expense.itemName)
                        Text("€${expense.itemPrice}")
                        Text(expense.expenseDate)
                    }
                    Row {
                        IconButton(onClick = { onEdit(expense) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit")
                        }
                        IconButton(onClick = { onDelete(expense) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditExpenseDialog(
    expense: ExpenseItem,
    onDismiss: () -> Unit,
    onSave: (ExpenseItem) -> Unit,
    showDatePickerDialog: Boolean,
    setShowDatePickerDialog: (Boolean) -> Unit,
    onDateChange: (String) -> Unit
) {
    var editedName by remember { mutableStateOf(expense.itemName) }
    var editedPrice by remember { mutableStateOf(expense.itemPrice.toString()) }
    var editedDate by remember { mutableStateOf(expense.expenseDate) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Expense") },
        text = {
            Column {
                OutlinedTextField(
                    value = editedName,
                    onValueChange = { editedName = it },
                    label = { Text("Item Name") }
                )
                OutlinedTextField(
                    value = editedPrice,
                    onValueChange = { editedPrice = it },
                    label = { Text("Price") }
                )
                DatePickerButton(editedDate) { setShowDatePickerDialog(true) }

                // Date picker dialog
                if (showDatePickerDialog) {
                    val context = LocalContext.current
                    val (y, m, d) = editedDate.split("-").map { it.toInt() }
                    DatePickerDialog(
                        context,
                        { _, year, month, day ->
                            editedDate = "$year-${month + 1}-$day"
                            onDateChange(editedDate)
                            setShowDatePickerDialog(false)
                        },
                        y, m - 1, d
                    ).show()
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    expense.copy(
                        itemName = editedName,
                        itemPrice = editedPrice.toDoubleOrNull() ?: expense.itemPrice,
                        expenseDate = editedDate
                    )
                )
            }) { Text("Save") }
        },
        dismissButton = {
            Button(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

// --- second activity Number Picker Composable (25) ---
@Composable
fun AndroidNumberPicker(
    value: Int,
    onStateChanged: (Int) -> Unit
) {
    AndroidView(
        factory = { context ->
            NumberPicker(context).apply {
                // Configure the NumberPicker
                minValue = 0 // Set  desired minimum value
                maxValue = 10000 // Set  desired maximum value
                this.value = value // Set the initial value

                // Set the listener to handle value changes
                setOnValueChangedListener { _, _, newValue ->
                    onStateChanged(newValue) // Notify the Compose UI about the change
                }
            }
        },
        // The 'update' parameter updates the view when Compose state changes
        update = { view ->
            // This ensures the view reflects the Compose state 'value'
            // It's v imp for synchronizing Compose state with the View's state
            if (view.value != value) {
                view.value = value
            }
        }
    )
}



// ---------- Composable from Fifith Activity ----------



@Composable
fun NoSheetsMessage() {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("No monthly sheets found")
        Spacer(Modifier.height(12.dp))
        Text("Create a sheet first (use + on main page)")
    }
}



@Composable
fun SheetDetailsCard(sheet: MonthlySheet, expenses: List<ExpenseItem>) {
    // Calculate total expenses
    var totalExpenses = 0.0
    for (expense in expenses) {
        totalExpenses = totalExpenses + expense.itemPrice
    }

    val surplus = sheet.income - totalExpenses

    Card(modifier = Modifier.fillMaxWidth().padding(5.dp)) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "${getMonthName(sheet.month)} ${sheet.year}",
                style = MaterialTheme.typography.headlineSmall
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Income",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "€${String.format("%.2f", sheet.income)}",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Expenses",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "€${String.format("%.2f", totalExpenses)}",
                        style = MaterialTheme.typography.headlineSmall
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "Surplus / Deficit",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "€${String.format("%.2f", surplus)}",
                style = MaterialTheme.typography.headlineMedium,

                )
        }
    }
}

@Composable
fun ExpensesList(expenses: List<ExpenseItem>) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "  <-      Swipe     ->  ",
            style = MaterialTheme.typography.titleSmall
        )

        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Expenses for this month:",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (expenses.size == 0) {
            Text(
                text = "No expenses recorded",
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(expenses.size) { index ->
                    val expense = expenses[index]
                    ExpenseItemRow(expense = expense)
                }
            }
        }
    }
}

@Composable
fun ExpenseItemRow(expense: ExpenseItem) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = expense.itemName,
                style = MaterialTheme.typography.bodyLarge
            )
            Text(
                text = expense.expenseDate,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Text(
            text = "€${String.format("%.2f", expense.itemPrice)}",
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

// ---------- Composable from Graph Activity ----------

@Composable
fun PannableGraph(
    allData: List<MonthData>,
    viewportStart: Float,
    onViewportChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    if (allData.isEmpty()) return

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                // Similar to onScroll()
                detectHorizontalDragGestures { _, dragAmount ->
                    // Convert pixel offset to viewport offset
                    // (similar to: viewportOffsetX = distanceX * mCurrentViewport.width() / width())
                    val viewportWidth = 4f // show 4 months at a time
                    val pixelWidth = size.width.toFloat()
                    val viewportOffsetX = -dragAmount * viewportWidth / pixelWidth

                    // Update viewport (calls setViewportBottomLeft equivalent)
                    onViewportChange(viewportStart + viewportOffsetX)
                }
            }
    ) {
        // Extract visible 4-month window based on viewport
        val startIdx = viewportStart.toInt().coerceIn(0, (allData.size - 4).coerceAtLeast(0))
        val endIdx = minOf(startIdx + 4, allData.size)
        val visibleData = allData.subList(startIdx, endIdx)

        IncomeExpenseGraph(
            data = visibleData,
            modifier = Modifier.fillMaxSize()
        )
    }
}

@Composable
fun IncomeExpenseGraph(data: List<MonthData>, modifier: Modifier = Modifier) {
    if (data.isEmpty()) return

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = 80f

        val graphW = w - pad * 2
        val graphH = h - pad * 2

        val maxVal = max(data.maxOf { it.income }, data.maxOf { it.expenses }) * 1.2
        val xStep = graphW / (data.size - 1).coerceAtLeast(1)

        // X-axis
        drawLine(Color.Black, Offset(pad, h - pad), Offset(w - pad, h - pad), 3f)

        // Y-axis
        drawLine(Color.Black, Offset(pad, pad), Offset(pad, h - pad), 3f)

        // Income line (Green)
        val incomePath = Path()
        data.forEachIndexed { i, d ->
            val x = pad + xStep * i
            val y = h - pad - (graphH * (d.income / maxVal).toFloat())
            if (i == 0) incomePath.moveTo(x, y) else incomePath.lineTo(x, y)
            drawCircle(Color.Green, 6f, Offset(x, y))
        }
        drawPath(incomePath, Color.Green, style = Stroke(4f))

        // Expenses line (Red)
        val expensePath = Path()
        data.forEachIndexed { i, d ->
            val x = pad + xStep * i
            val y = h - pad - (graphH * (d.expenses / maxVal).toFloat())
            if (i == 0) expensePath.moveTo(x, y) else expensePath.lineTo(x, y)
            drawCircle(Color.Red, 6f, Offset(x, y))
        }
        drawPath(expensePath, Color.Red, style = Stroke(4f))
    }}
// ---------- Composable from Month Filter Activity ----------


// Screen Composable

// UI Components


@Composable
fun MonthSelectorDropdown(
    selectedMonth: Int,
    onMonthSelected: (Int) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Box {
        IconButton(onClick = { expanded = !expanded }) {
            Icon(
                Icons.Filled.KeyboardArrowUp,
                contentDescription = "Select Month",
                tint = Color.White
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            for (month in 1..12) {
                DropdownMenuItem(
                    text = {
                        Text(
                            getMonthName(month),
                            color = if (month == selectedMonth)
                                MaterialTheme.colorScheme.primary
                            else Color.Unspecified
                        )
                    },
                    onClick = {
                        onMonthSelected(month)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun SelectedMonthHeader(month: Int) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer
        )
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Showing: ${getMonthName(month)}",
                style = MaterialTheme.typography.titleLarge
            )
        }
    }
}