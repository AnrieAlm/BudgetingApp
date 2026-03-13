package com.example.assignment_01_expensetracker_3168178


import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.collections.map
import kotlin.collections.reversed
import kotlin.collections.sumOf



data class MonthData(
    val month: Int,
    val year: Int,
    val income: Double,
    val expenses: Double
)

class GraphActivity : ComponentActivity() {
    private lateinit var dbHelper: ExpenseDBOpenHelper
    private var allMonthsData by mutableStateOf(listOf<MonthData>())


    private var viewportStartIndex by mutableStateOf(0f)

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dbHelper = ExpenseDBOpenHelper(this)

        setContent {
            MaterialTheme {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text("Income/Expenses") },
                            navigationIcon = {
                                IconButton(onClick = { finish() }) {
                                    Icon(
                                        imageVector = Icons.Filled.ArrowBack,
                                        contentDescription = "Back"
                                    )
                                }
                            }
                        )
                    }
                ) { padding ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(padding),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PannableGraph(
                            allData = allMonthsData,
                            viewportStart = viewportStartIndex,
                            onViewportChange = { newStart ->
                                // Constrain viewport (similar to setViewportBottomLeft in docs)
                                val maxStart = (allMonthsData.size - 4).coerceAtLeast(0).toFloat()
                                viewportStartIndex = newStart.coerceIn(0f, maxStart)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // Explanation text
                        Text(
                            text = "This graph shows your last 4 months of financial data.\n" +
                                    "Green line = Income | Red line = Expenses\n" +
                                    "X-axis shows months, Y-axis shows amounts in €",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            allMonthsData = loadAllMonthsData()
            viewportStartIndex = 0f
        }
    }

    private suspend fun loadAllMonthsData(): List<MonthData> {
        return withContext(Dispatchers.IO) {
            val sheets = dbHelper.getAllSheets().reversed() // Load ALL sheets, oldest to newest
            sheets.map { sheet ->
                val expenses = dbHelper.getExpensesForSheet(sheet.id)
                MonthData(sheet.month, sheet.year, sheet.income, expenses.sumOf { it.itemPrice })
            }
        }
    }
}

// map - https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.collections/map.html
//to int -https://kotlinlang.org/api/core/kotlin-stdlib/kotlin.text/to-int.html

