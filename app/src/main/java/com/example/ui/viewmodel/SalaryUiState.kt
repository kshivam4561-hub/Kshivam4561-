package com.example.ui.viewmodel

import com.example.data.MachineEntity
import com.example.data.SalaryRecordEntity
import com.example.util.DateUtils

enum class AppTab {
    CALCULATOR,
    RECORDS,
    REPORT,
    MACHINES
}

enum class RecordDateFilter {
    ALL,
    TODAY,
    YESTERDAY,
    THIS_WEEK,
    THIS_MONTH
}

data class DailyRecordGroup(
    val dateIso: String,
    val totalEarnings: Double,
    val totalStitches: Long,
    val records: List<SalaryRecordEntity>
)

data class MachineEarningsSummary(
    val machineKey: String,
    val machineId: Long,
    val machineName: String,
    val colorIndex: Int,
    val totalStitches: Long,
    val totalEarnings: Double,
    val entryCount: Int,
    val shareFraction: Float
)

data class MonthlyReportSummary(
    val selectedYearMonth: String = DateUtils.currentYearMonth(),
    val todayEarnings: Double = 0.0,
    val todayStitches: Long = 0L,
    val todayEntryCount: Int = 0,
    val yesterdayEarnings: Double = 0.0,
    val yesterdayStitches: Long = 0L,
    val thisWeekEarnings: Double = 0.0,
    val thisWeekStitches: Long = 0L,
    val selectedMonthEarnings: Double = 0.0,
    val selectedMonthStitches: Long = 0L,
    val selectedMonthEntryCount: Int = 0,
    val allTimeEarnings: Double = 0.0,
    val allTimeStitches: Long = 0L,
    val machineBreakdown: List<MachineEarningsSummary> = emptyList()
)

data class CalculatorState(
    val selectedMachineId: Long? = null,
    val stitchInput: String = "",
    val selectedDateIso: String = DateUtils.todayIso(),
    val noteInput: String = "",
    val calculatedEarnings: Double = 0.0,
    val calculatedStitches: Long = 0L,
    val calculatedRate: Double = 0.0,
    val hasExplicitCalculation: Boolean = false
)

data class SalaryUiState(
    val machines: List<MachineEntity> = emptyList(),
    val allRecords: List<SalaryRecordEntity> = emptyList(),
    val filteredRecordGroups: List<DailyRecordGroup> = emptyList(),
    val filteredTotalEarnings: Double = 0.0,
    val filteredTotalStitches: Long = 0L,
    val dateFilter: RecordDateFilter = RecordDateFilter.ALL,
    val machineFilterName: String? = null,
    val selectedReportMonth: String = DateUtils.currentYearMonth(),
    val reportSummary: MonthlyReportSummary = MonthlyReportSummary(),
    val selectedMonthRecords: List<SalaryRecordEntity> = emptyList(),
    val calculator: CalculatorState = CalculatorState(),
    val isLoading: Boolean = true
)
