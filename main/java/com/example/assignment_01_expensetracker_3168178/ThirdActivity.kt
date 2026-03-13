package com.example.assignment_01_expensetracker_3168178

import android.database.Cursor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ThirdActivity : ComponentActivity() {

    private lateinit var dbHelper: ExpenseDBOpenHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dbHelper = ExpenseDBOpenHelper(this)
        val sheetId = intent.getIntExtra("sheet_id", -1)

        setContent {
            var expenses by remember { mutableStateOf(listOf<ExpenseItem>()) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                expenses = loadExpenses(sheetId)
            }

            Scaffold { padding ->
                Column(modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)) {

                    Text(
                        "Expenses for Sheet #$sheetId",
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(16.dp)
                    )

                    LazyColumn {
                        items(expenses) { item ->
                            Card(modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp)) {
                                Row(
                                    modifier = Modifier
                                        .padding(16.dp)
                                        .fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(item.itemName)
                                    Text("€${item.itemPrice}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun loadExpenses(sheetId: Int): List<ExpenseItem> = withContext(Dispatchers.IO) {
        val db = dbHelper.readableDatabase
        val cursor: Cursor = db.rawQuery(
            "SELECT * FROM ${ExpenseDBOpenHelper.TABLE_EXPENSES} WHERE ${ExpenseDBOpenHelper.COLUMN_FK_SHEET_ID}=?",
            arrayOf(sheetId.toString())
        )
        val list = mutableListOf<ExpenseItem>()
        while (cursor.moveToNext()) {
            list.add(
                ExpenseItem(
                    id = cursor.getInt(cursor.getColumnIndexOrThrow(ExpenseDBOpenHelper.COLUMN_EXPENSE_ID)),
                    sheetId = cursor.getInt(cursor.getColumnIndexOrThrow(ExpenseDBOpenHelper.COLUMN_FK_SHEET_ID)),
                    itemName = cursor.getString(cursor.getColumnIndexOrThrow(ExpenseDBOpenHelper.COLUMN_ITEM_NAME)),
                    itemPrice = cursor.getDouble(cursor.getColumnIndexOrThrow(ExpenseDBOpenHelper.COLUMN_ITEM_PRICE)),
                    expenseDate = cursor.getString(cursor.getColumnIndexOrThrow(ExpenseDBOpenHelper.COLUMN_EXPENSE_DATE))
                )
            )
        }
        cursor.close()
        list
    }
}


