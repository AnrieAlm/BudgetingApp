package com.example.assignment_01_expensetracker_3168178


import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import java.util.Calendar

class SecondActivity : ComponentActivity() {

    private lateinit var dbHelper: ExpenseDBOpenHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dbHelper = ExpenseDBOpenHelper(this)

        setContent {
            val currentCalendar = Calendar.getInstance() // Get the current date/time
            var selectedMonth by remember { mutableStateOf(currentCalendar.get(Calendar.MONTH) + 1) } // Calendar.MONTH is 0-based (0=Jan), so add 1
            var selectedYear by remember { mutableStateOf(currentCalendar.get(Calendar.YEAR)) }
            Scaffold { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text("Create New Monthly Sheet", style = MaterialTheme.typography.headlineSmall)

                    Spacer(modifier = Modifier.height(20.dp))

                    Text("Select Month:")
                    AndroidNumberPicker(
                        value = selectedMonth,
                        minValue = 1,
                        maxValue = 12,
                        onValueChanged = { selectedMonth = it }
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    Text("Select Year:")
                    AndroidNumberPicker(
                        value = selectedYear,
                        minValue = 2020,
                        maxValue = 2030,
                        onValueChanged = { selectedYear = it }
                    )

                    Spacer(modifier = Modifier.height(30.dp))
                    // Today Button

                    Button(onClick = {
                        val today = Calendar.getInstance()
                        val currentMonth = today.get(Calendar.MONTH) + 1
                        val currentYear = today.get(Calendar.YEAR)

                        lifecycleScope.launch {
                            // Check if sheet already exists
                            val existingSheets = dbHelper.getAllSheets()
                            val matchingSheet = existingSheets.find {
                                it.month == currentMonth && it.year == currentYear
                            }

                            val sheetId: Int

                            if (matchingSheet != null) {
                                // Sheet already exists, use existing sheet ID
                                sheetId = matchingSheet.id
                                Toast.makeText(
                                    this@SecondActivity,
                                    "Sheet for ${getMonthName(currentMonth)}/$currentYear already exists. Opening it...",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                // Insert the new sheet into the DB
                                sheetId = dbHelper.insertSheet(currentMonth, currentYear).toInt()
                                Toast.makeText(
                                    this@SecondActivity,
                                    "New sheet created for ${getMonthName(currentMonth)}/$currentYear",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }

                            // Start FourthActivity with the sheet ID
                            val intent = Intent(this@SecondActivity, FourthActivity::class.java)
                            intent.putExtra("sheet_id", sheetId)
                            startActivity(intent)

                            // Close this activity
                            finish()
                        }
                    }) {
                        Text("Today")
                    }


                    Spacer(modifier = Modifier.height(20.dp))

                    Button(onClick = {
                        lifecycleScope.launch {
                            // Check if sheet already exists
                            val existingSheets = dbHelper.getAllSheets()
                            val matchingSheet = existingSheets.find {
                                it.month == selectedMonth && it.year == selectedYear
                            }

                            val sheetId: Int

                            if (matchingSheet != null) {
                                // Sheet already exists, use existing sheet ID
                                sheetId = matchingSheet.id
                                Toast.makeText(
                                    this@SecondActivity,
                                    "Sheet for ${getMonthName(selectedMonth)}/$selectedYear already exists. Opening it...",
                                    Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                // Insert the new sheet into the DB
                                sheetId = dbHelper.insertSheet(selectedMonth, selectedYear).toInt()
                                Toast.makeText(
                                    this@SecondActivity,
                                    "New sheet created for ${getMonthName(selectedMonth)}/$selectedYear",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }

                            // Start FourthActivity with the sheet ID (either new or existing)
                            val intent = Intent(this@SecondActivity, FourthActivity::class.java)
                            intent.putExtra("sheet_id", sheetId)
                            startActivity(intent)

                            // Close this activity so user doesn't go back to it
                            finish()
                        }
                    }) {
                        Text("Save Sheet")
                    }
                }
            }
        }
    }
}




