package com.example.assignment_01_expensetracker_3168178

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Text



class MainActivity : ComponentActivity() {

    private lateinit var dbHelper: ExpenseDBOpenHelper
    private var sheetList by mutableStateOf(listOf<MonthlySheet>())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dbHelper = ExpenseDBOpenHelper(this)

        setContent {
            MainScreen()
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            sheetList = DatabaseHelper.loadSheetsFromDB(dbHelper) // Call helper
        }
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun MainScreen() {
        val snackbarHostState = remember { SnackbarHostState() }
        val scope = rememberCoroutineScope()

        // State variables for dialogs
        var showEditDialog by remember { mutableStateOf(false) }
        var editingSheet by remember { mutableStateOf<MonthlySheet?>(null) }
        var showDeleteConfirmDialog by remember { mutableStateOf(false) }
        var sheetToDelete by remember { mutableStateOf<MonthlySheet?>(null) }


        Scaffold(
            topBar = { AppTopBar("Monthly Expense Sheets") },
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState)
            },
            bottomBar = {
                BottomBar(
                    onAction = { action ->
                        when (action) {
                            "delete" -> {
                                scope.launch {
                                    DatabaseHelper.clearAllExpenseSheets(dbHelper)
                                    sheetList = DatabaseHelper.loadSheetsFromDB(dbHelper)
                                    snackbarHostState.showSnackbar("All expense sheets cleared")
                                }
                            }

                            "check" -> {
                                scope.launch {
                                    sheetList = DatabaseHelper.loadSheetsFromDB(dbHelper)
                                    snackbarHostState.showSnackbar("Refreshed expense sheets")
                                }
                            }

                            "edit" -> {
                                // Navigate to FifthActivity
                                startActivity(Intent(this@MainActivity, FifthActivity::class.java))
                            }
                            "graph" -> {
                                // Navigate to FifthActivity
                                startActivity(Intent(this@MainActivity, GraphActivity::class.java))
                            }
                        }
                    },
                    onMonthSelected = { month ->
                        // Launch MonthFilteredActivity with the selected month
                        val intent = Intent(this@MainActivity, MonthFilteredActivity::class.java)
                        intent.putExtra("selected_month", month)
                        startActivity(intent)
                    }
                )
            },
            floatingActionButton = {
                AddNewSheetButton {
                    startActivity(Intent(this@MainActivity, SecondActivity::class.java))
                }
            }
        ) { padding ->
            Column(modifier = Modifier.padding(padding)) {
                if (sheetList.isEmpty()) {
                    // Empty state
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                Icons.Filled.DateRange,
                                contentDescription = "No sheets",
                                modifier = Modifier.size(64.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "No Sheets",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Tap + to create your first expense sheet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(sheetList) { sheet ->
                            SheetCardWithActions(
                                sheet = sheet,
                                onClick = {
                                    val intent =
                                        Intent(this@MainActivity, FourthActivity::class.java)
                                    intent.putExtra("sheet_id", sheet.id)
                                    startActivity(intent)
                                },
                                onEdit = {
                                    editingSheet = sheet
                                    showEditDialog = true
                                },
                                onDelete = {
                                    sheetToDelete = sheet
                                    showDeleteConfirmDialog = true
                                }
                            )
                        }
                    }
                }
            }
        }

        // shared dialog from helpers
        if (showEditDialog && editingSheet != null) {
            EditSheetDialog(
                sheet = editingSheet!!,
                onDismiss = { showEditDialog = false },
                onSave = { updatedSheet ->
                    scope.launch {
                        DatabaseHelper.updateSheet(dbHelper, updatedSheet) // Call helper
                        sheetList = DatabaseHelper.loadSheetsFromDB(dbHelper)
                        snackbarHostState.showSnackbar("Sheet updated")
                        showEditDialog = false
                    }
                }
            )
        }

        // Delete Confirmation Dialog
        if (showDeleteConfirmDialog && sheetToDelete != null) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirmDialog = false },
                title = { Text("Delete Sheet") },
                text = {
                    Text("Are you sure you want to delete ${getMonthName(sheetToDelete!!.month)}/${sheetToDelete!!.year}? This will also delete all expenses for this month.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            scope.launch {
                                DatabaseHelper.deleteSheet(
                                    dbHelper,
                                    sheetToDelete!!.id
                                ) // Call helper
                                sheetList = DatabaseHelper.loadSheetsFromDB(dbHelper)
                                snackbarHostState.showSnackbar("Sheet deleted")
                                showDeleteConfirmDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text("Delete")
                    }
                },
                dismissButton = {
                    Button(onClick = { showDeleteConfirmDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}
