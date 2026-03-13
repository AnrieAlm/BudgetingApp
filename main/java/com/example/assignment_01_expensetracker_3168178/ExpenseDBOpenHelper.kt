package com.example.assignment_01_expensetracker_3168178

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class ExpenseDBOpenHelper(
    context: Context,
    name: String = DATABASE_NAME,
    factory: SQLiteDatabase.CursorFactory? = null,
    version: Int = DATABASE_VERSION
) : SQLiteOpenHelper(context, name, factory, version) {

    companion object {
        const val DATABASE_NAME = "expenses.db"
        const val DATABASE_VERSION = 1

        // --- Monthly Sheets Table ---
        const val TABLE_SHEETS = "monthly_sheets"
        const val COLUMN_SHEET_ID = "sheet_id"
        const val COLUMN_MONTH = "month"
        const val COLUMN_YEAR = "year"
        const val COLUMN_INCOME = "income"

        // --- Expenses Table ---
        const val TABLE_EXPENSES = "expenses"
        const val COLUMN_EXPENSE_ID = "expense_id"
        const val COLUMN_ITEM_NAME = "item_name"
        const val COLUMN_ITEM_PRICE = "item_price"
        const val COLUMN_EXPENSE_DATE = "expense_date"
        const val COLUMN_FK_SHEET_ID = "sheet_id"
    }

    override fun onCreate(db: SQLiteDatabase?) {
        db?.execSQL(CREATE_SHEETS_TABLE)
        db?.execSQL(CREATE_EXPENSES_TABLE)
    }

    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {
        db?.execSQL("DROP TABLE IF EXISTS $TABLE_EXPENSES")
        db?.execSQL("DROP TABLE IF EXISTS $TABLE_SHEETS")
        onCreate(db)
    }

    // --- Table Creation Statements ---
    private val CREATE_SHEETS_TABLE = """
        CREATE TABLE $TABLE_SHEETS (
            $COLUMN_SHEET_ID INTEGER PRIMARY KEY AUTOINCREMENT,
            $COLUMN_MONTH INTEGER NOT NULL,
            $COLUMN_YEAR INTEGER NOT NULL,
            $COLUMN_INCOME REAL DEFAULT 0.0,
            UNIQUE($COLUMN_MONTH, $COLUMN_YEAR)
        )
    """.trimIndent()

    private val CREATE_EXPENSES_TABLE = """
        CREATE TABLE $TABLE_EXPENSES (
            $COLUMN_EXPENSE_ID INTEGER PRIMARY KEY AUTOINCREMENT,
            $COLUMN_FK_SHEET_ID INTEGER NOT NULL,
            $COLUMN_ITEM_NAME TEXT NOT NULL,
            $COLUMN_ITEM_PRICE REAL NOT NULL,
            $COLUMN_EXPENSE_DATE TEXT NOT NULL,
            FOREIGN KEY($COLUMN_FK_SHEET_ID) REFERENCES $TABLE_SHEETS($COLUMN_SHEET_ID) ON DELETE CASCADE
        )
    """.trimIndent()


    // Helper Functions for Sheets


    fun insertSheet(month: Int, year: Int, income: Double = 0.0): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_MONTH, month)
            put(COLUMN_YEAR, year)
            put(COLUMN_INCOME, income)
        }
        return db.insert(TABLE_SHEETS, null, values)
    }

    fun getAllSheets(): List<MonthlySheet> {
        val list = mutableListOf<MonthlySheet>()
        val db = readableDatabase
        val cursor: Cursor = db.rawQuery("SELECT * FROM $TABLE_SHEETS ORDER BY $COLUMN_YEAR DESC, $COLUMN_MONTH DESC", null)
        if (cursor.moveToFirst()) {
            do {
                val sheet = MonthlySheet(
                    id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_SHEET_ID)),
                    month = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_MONTH)),
                    year = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_YEAR)),
                    income = cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_INCOME))
                )
                list.add(sheet)
            } while (cursor.moveToNext())
        }
        cursor.close()
        return list
    }



    fun updateSheetIncome(sheetId: Int, newIncome: Double) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_INCOME, newIncome)
        }
        db.update(TABLE_SHEETS, values, "$COLUMN_SHEET_ID = ?", arrayOf(sheetId.toString()))
    }



    // Helper Functions for Expenses


    fun insertExpense(sheetId: Int, itemName: String, itemPrice: Double, expenseDate: String): Long {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_FK_SHEET_ID, sheetId)
            put(COLUMN_ITEM_NAME, itemName)
            put(COLUMN_ITEM_PRICE, itemPrice)
            put(COLUMN_EXPENSE_DATE, expenseDate)
        }
        return db.insert(TABLE_EXPENSES, null, values)
    }

    fun getExpensesForSheet(sheetId: Int): List<ExpenseItem> {
        val list = mutableListOf<ExpenseItem>()
        val db = readableDatabase
        val cursor = db.rawQuery(
            "SELECT * FROM $TABLE_EXPENSES WHERE $COLUMN_FK_SHEET_ID = ? ORDER BY $COLUMN_EXPENSE_DATE DESC",
            arrayOf(sheetId.toString())
        )
        if (cursor.moveToFirst()) {
            do {
                val item = ExpenseItem(
                    id = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_EXPENSE_ID)),
                    sheetId = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_FK_SHEET_ID)),
                    itemName = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_ITEM_NAME)),
                    itemPrice = cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_ITEM_PRICE)),
                    expenseDate = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_EXPENSE_DATE))
                )
                list.add(item)
            } while (cursor.moveToNext())
        }
        cursor.close()
        return list
    }


    //  to delete an expense
    fun deleteExpense(expenseId: Int): Int {
        val db = writableDatabase
        return db.delete(TABLE_EXPENSES, "$COLUMN_EXPENSE_ID = ?", arrayOf(expenseId.toString()))
    }

    //  function to update an expense
    fun updateExpense(expenseId: Int, itemName: String, itemPrice: Double, expenseDate: String): Int {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_ITEM_NAME, itemName)
            put(COLUMN_ITEM_PRICE, itemPrice)
            put(COLUMN_EXPENSE_DATE, expenseDate)
        }
        return db.update(TABLE_EXPENSES, values, "$COLUMN_EXPENSE_ID = ?", arrayOf(expenseId.toString()))
    }
}





data class MonthlySheet(
    val id: Int,
    val month: Int,
    val year: Int,
    val income: Double
)

data class ExpenseItem(
    val id: Int,
    val sheetId: Int,
    val itemName: String,
    val itemPrice: Double,
    val expenseDate: String
)