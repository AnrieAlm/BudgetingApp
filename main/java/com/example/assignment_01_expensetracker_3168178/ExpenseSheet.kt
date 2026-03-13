package com.example.assignment_01_expensetracker_3168178



// Data class for expense sheets
data class ExpenseSheet(
    val sheetId: Long,
    val sheetDate: String,  // Format: "DD/MM/YYYY"
    val sheetName: String,
    val totalAmount: Double,
    val createdAt: String
)