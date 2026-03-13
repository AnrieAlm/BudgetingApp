package com.example.assignment_01_expensetracker_3168178



import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.collections.map
import kotlin.text.split
import kotlin.text.toInt


class FourthActivity : ComponentActivity() {

    private lateinit var dbHelper: ExpenseDBOpenHelper
    // Use mutable states directly for better integration with lifecycleScope
    private var sheetId by mutableIntStateOf(-1)
    private var month by mutableIntStateOf(0)
    private var year by mutableIntStateOf(0)
    private var income by mutableDoubleStateOf(0.0)
    private var expensesList by mutableStateOf(listOf<ExpenseItem>())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dbHelper = ExpenseDBOpenHelper(this)

        // Get the sheetId from the intent
        sheetId = intent.getIntExtra("sheet_id", -1)

        // If no sheetId is provided via intent, it means we came from SecondActivity
        // create or find a sheet based on the date passed from SecondActivity
        if (sheetId == -1) {
            val selectedDate = intent.getStringExtra("selected_date") ?: "2025-01-01"
            val (y, m, d) = selectedDate.split("-").map { it.toInt() }
            month = m
            year = y

            lifecycleScope.launch {
                // Find or create the sheet for the given month/year
                val existingSheets = withContext(Dispatchers.IO) { dbHelper.getAllSheets() }
                val matchingSheet = existingSheets.find { it.month == month && it.year == year }
                sheetId = matchingSheet?.id ?: withContext(Dispatchers.IO) { dbHelper.insertSheet(month, year).toInt() }

                // load the details for the correct sheetId
                loadSheetDetailsAndExpenses()
            }
        } else {
            // If sheetId was provided, load its details directly
            lifecycleScope.launch {
                loadSheetDetailsAndExpenses()
            }
        }

        setContent {
            ExpensePage(
                dbHelper = dbHelper,
                initialDate = intent.getStringExtra("selected_date") ?: "${year}-${month}-01", // Use date from intent or construct from loaded sheet
                month = month,
                year = year,
                providedSheetId = sheetId,
                initialExpenses = expensesList,
                initialIncome = income,
                onExpensesUpdated = { updatedList ->
                    expensesList = updatedList
                },
                onIncomeUpdated = { newIncome ->
                    income = newIncome
                    lifecycleScope.launch {
                        updateIncomeInDB(sheetId, newIncome)
                    }
                },
                onSaveAndExit = {
                    // All data is already saved in real-time, just finish the activity
                    finish()
                }
            )
        }
    }

    override fun onResume() {
        super.onResume()
        // Reload expenses when returning to this activity (e.g., after editing)
        if (sheetId != -1) {
            lifecycleScope.launch {
                loadSheetDetailsAndExpenses()
            }
        }
    }

    private suspend fun loadSheetDetailsAndExpenses() {
        // Load sheet details (income, month, year)
        val sheet = withContext(Dispatchers.IO) {
            dbHelper.getAllSheets().find { it.id == sheetId }
        }
        if (sheet != null) {
            month = sheet.month
            year = sheet.year
            income = sheet.income
            // Load expenses for the sheet
            expensesList = withContext(Dispatchers.IO) {
                dbHelper.getExpensesForSheet(sheetId)
            }
        }
    }

    private suspend fun updateIncomeInDB(sheetId: Int, newIncome: Double) = withContext(Dispatchers.IO) {
        dbHelper.updateSheetIncome(sheetId, newIncome) // Use the helper method
    }
}
