package com.example.app_donation_blood.data.repository

import com.example.app_donation_blood.data.model.Report
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.tasks.await

class ReportRepository(
    private val database: FirebaseDatabase = FirebaseDatabase.getInstance()
) {
    private val reportsRef = database.getReference("reports")

    suspend fun submitReport(report: Report): Result<String> {
        return try {
            val newRef = reportsRef.push()
            val reportId = newRef.key ?: return Result.failure(Exception("Failed to generate report ID"))
            val finalReport = report.copy(reportId = reportId)
            newRef.setValue(finalReport.toMap()).await()
            Result.success(reportId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

