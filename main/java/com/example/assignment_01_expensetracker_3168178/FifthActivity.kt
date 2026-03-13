package com.example.assignment_01_expensetracker_3168178

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import kotlin.apply
import kotlin.ranges.coerceIn
import kotlin.ranges.until
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack


class FifthActivity : ComponentActivity() {

    private lateinit var dbHelper: ExpenseDBOpenHelper
    private val sheets = mutableStateListOf<MonthlySheet>()
    private val currentIndex = mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        dbHelper = ExpenseDBOpenHelper(
            this,
            "expenses.db",
            null,
            1
        )

        setContent {
            MonthlySheetViewer()
        }
    }

    override fun onResume() {
        super.onResume()
        loadAllData()
    }

    override fun onStop() {
        super.onStop()
        // No data to save here - just viewing
    }

    private fun loadAllData() {
        sheets.clear()
        val allSheets = dbHelper.getAllSheets()
        for (sheet in allSheets) {
            sheets.add(sheet)
        }

        if (sheets.size > 0) {
            if (currentIndex.value >= sheets.size) {
                currentIndex.value = 0
            }
        }
    }


    @Composable
    fun HorizontalScrollableSheets() {
        val scrollState = rememberScrollState()
        val configuration = LocalConfiguration.current
        val screenWidth = configuration.screenWidthDp.dp
        val screenWidthPx = with(LocalDensity.current) { screenWidth.toPx() }

        // Update current index based on scroll position
        LaunchedEffect(scrollState.value) {
            val newIndex = (scrollState.value / screenWidthPx).toInt()
                .coerceIn(0, sheets.size - 1)
            if (newIndex != currentIndex.value) {
                currentIndex.value = newIndex
            }
        }

        Column(modifier = Modifier.fillMaxSize()) {

            // Horizontally scrollable content
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .horizontalScroll(scrollState)
            ) {
                for (i in 0 until sheets.size) {
                    Box(
                        modifier = Modifier
                            .width(screenWidth)
                            .fillMaxHeight()
                    ) {
                        SingleSheetView(sheetIndex = i)
                    }
                }
            }
        }
    }


    @Composable
    fun SingleSheetView(sheetIndex: Int) {
        val sheet = sheets[sheetIndex]

        // Load expenses for this specific sheet
        val sheetExpenses = remember(sheetIndex) {
            mutableStateListOf<ExpenseItem>().apply {
                val expenseList = dbHelper.getExpensesForSheet(sheet.id)
                for (expense in expenseList) {
                    add(expense)
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp)
        ) {
            // Sheet details card
            SheetDetailsCard(sheet = sheet, expenses = sheetExpenses)

            Spacer(modifier = Modifier.height(16.dp))

            // Expenses list
            ExpensesList(expenses = sheetExpenses)
        }
    }


    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun MonthlySheetViewer() {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Monthly Sheets") },
                    navigationIcon = {
                        IconButton(onClick = { finish() }) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (sheets.isEmpty()) {
                    NoSheetsMessage()
                } else {
                    HorizontalScrollableSheets()
                }
            }
        }
    }
}