package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "salary_records")
data class SalaryRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val machineId: Long,
    val machineName: String,
    val ratePerLakh: Double,
    val stitches: Long,
    val earnings: Double,
    val dateIso: String, // YYYY-MM-DD
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
