package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SalaryRecordDao {
    @Query("SELECT * FROM salary_records ORDER BY dateIso DESC, createdAt DESC, id DESC")
    fun getAllRecords(): Flow<List<SalaryRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecord(record: SalaryRecordEntity): Long

    @Update
    suspend fun updateRecord(record: SalaryRecordEntity)

    @Delete
    suspend fun deleteRecord(record: SalaryRecordEntity)
}
