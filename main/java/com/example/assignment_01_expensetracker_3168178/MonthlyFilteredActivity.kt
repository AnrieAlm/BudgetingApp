package com.example.assignment_01_expensetracker_3168178


import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.collections.filter

class MonthFilteredActivity : ComponentActivity() {

    private lateinit var dbHelper: ExpenseDBOpenHelper
    private var sheetList by mutableStateOf(listOf<MonthlySheet>())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        dbHelper = ExpenseDBOpenHelper(this)

        //  Read month from MainActivity
        val startMonth = intent.getIntExtra("selected_month", 1)

        setContent {
            MonthFilteredScreen(startMonth)
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            sheetList = loadSheetsFromDB()
        }
    }


    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun MonthFilteredScreen(initialMonth: Int) {

        var selectedMonth by remember { mutableIntStateOf(initialMonth) }
        val snackbar = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()

        Scaffold(
            topBar = { AppTopBar("Filtered by Month") },

            snackbarHost = { SnackbarHost(hostState = snackbar) },

            bottomBar = {
                BottomAppBar(
                    containerColor = MaterialTheme.colorScheme.primary,
                    actions = {

                        //  MONTH DROPDOWN MENU
                        MonthSelectorDropdown(
                            selectedMonth = selectedMonth,
                            onMonthSelected = { month ->
                                selectedMonth = month
                                scope.launch {
                                    snackbar.showSnackbar("Showing: ${getMonthName(month)}")
                                }
                            }
                        )

                        // BACK BUTTON
                        IconButton(onClick = {finish() }) {
                            Icon(Icons.Filled.ArrowBack, "Back", tint = Color.White)
                        }
                    }
                )
            }
        ) { padding ->

            Column(modifier = Modifier.padding(padding)) {

                // big Card showing current selection
                SelectedMonthHeader(selectedMonth)

                //  Filter list based on chosen month
                val filtered = sheetList.filter { it.month == selectedMonth }

                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(filtered) { sheet ->

                        // Reuse your SharedComposable
                        SheetCardWithActions(
                            sheet = sheet,
                            onClick = { },
                            onEdit = { },
                            onDelete = { }
                        )
                    }
                }
            }
        }
    }

    // Database Helper


    private suspend fun loadSheetsFromDB(): List<MonthlySheet> = withContext(Dispatchers.IO) {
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
}
