package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

class SalaryRepository(
    private val machineDao: MachineDao,
    private val salaryRecordDao: SalaryRecordDao,
    private val appContext: Context
) {
    val allMachines: Flow<List<MachineEntity>> = machineDao.getAllMachines()
    val allRecords: Flow<List<SalaryRecordEntity>> = salaryRecordDao.getAllRecords()

    suspend fun ensureStarterMachinesSeeded() {
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_STARTER_SEEDED, false)) {
            if (machineDao.getMachineCount() == 0) {
                val now = System.currentTimeMillis()
                machineDao.insertMachines(
                    listOf(
                        MachineEntity(name = "मशीन 1", ratePerLakh = 190.0, colorIndex = 0, createdAt = now),
                        MachineEntity(name = "मशीन 2", ratePerLakh = 200.0, colorIndex = 1, createdAt = now + 1),
                        MachineEntity(name = "मशीन 3", ratePerLakh = 180.0, colorIndex = 2, createdAt = now + 2)
                    )
                )
            }
            prefs.edit().putBoolean(KEY_STARTER_SEEDED, true).apply()
        }
    }

    suspend fun addMachine(name: String, ratePerLakh: Double, colorIndex: Int): Long {
        return machineDao.insertMachine(
            MachineEntity(
                name = name.trim(),
                ratePerLakh = ratePerLakh,
                colorIndex = colorIndex
            )
        )
    }

    suspend fun updateMachine(machine: MachineEntity) {
        machineDao.updateMachine(machine.copy(name = machine.name.trim()))
    }

    suspend fun deleteMachine(machine: MachineEntity) {
        machineDao.deleteMachine(machine)
    }

    suspend fun addRecord(record: SalaryRecordEntity): Long {
        return salaryRecordDao.insertRecord(record)
    }

    suspend fun updateRecord(record: SalaryRecordEntity) {
        salaryRecordDao.updateRecord(record)
    }

    suspend fun deleteRecord(record: SalaryRecordEntity) {
        salaryRecordDao.deleteRecord(record)
    }

    companion object {
        private const val PREFS_NAME = "embroidery_salary_prefs"
        private const val KEY_STARTER_SEEDED = "starter_machines_seeded_v1"
    }
}
