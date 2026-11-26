package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "machines")
data class MachineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val ratePerLakh: Double,
    val colorIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)
