package com.student.budgettracker.features

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Environment
import androidx.core.content.FileProvider
import com.student.budgettracker.data.entity.Expense
import com.student.budgettracker.repository.BudgetRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.*

class ExportManager(private val context: Context) {
    
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    suspend fun exportToCSV(expenses: List<<Expense>, categories: Map<Long, String>): Uri? {
        return withContext(Dispatchers.IO) {
            try {
                val filename = "budget_export_${System.currentTimeMillis()}.csv"
                val file = File(context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), filename)
                
                FileWriter(file).use { writer ->
                    // Header
                    writer.append("Date,Start Time,End Time,Description,Category,Amount\n")
                    
                    // Data
                    expenses.forEach { expense ->
                        writer.append("${dateFormat.format(Date(expense.date))},")
                        writer.append("${expense.startTime},")
                        writer.append("${expense.endTime},")
                        writer.append("\"${expense.description}\",")
                        writer.append("${categories[expense.categoryId] ?: "Unknown"},")
                        writer.append("${expense.amount}\n")
                    }
                }

                FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
            } catch (e: Exception) {
                e.printStackTrace()
                null
            }
        }
    }

    fun shareExport(uri: Uri) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Budget Export")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Budget Export"))
    }
}