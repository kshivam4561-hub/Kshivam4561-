package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.MachineEntity
import com.example.data.SalaryRecordEntity
import com.example.data.SalaryRepository
import com.example.ui.theme.MachineColorPalette
import com.example.util.DateUtils
import com.example.util.FormatUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SalaryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: SalaryRepository

    private val _calculatorState = MutableStateFlow(CalculatorState())
    private val _dateFilter = MutableStateFlow(RecordDateFilter.ALL)
    private val _machineFilterName = MutableStateFlow<String?>(null)
    private val _selectedReportMonth = MutableStateFlow(DateUtils.currentYearMonth())

    val uiState: StateFlow<SalaryUiState>

    init {
        val db = AppDatabase.getInstance(application)
        repository = SalaryRepository(db.machineDao(), db.salaryRecordDao(), application)

        viewModelScope.launch {
            repository.ensureStarterMachinesSeeded()
        }

        uiState = combine(
            repository.allMachines,
            repository.allRecords,
            _calculatorState,
            _dateFilter,
            _machineFilterName,
            _selectedReportMonth
        ) { values ->
            @Suppress("UNCHECKED_CAST")
            val machines = values[0] as List<MachineEntity>
            @Suppress("UNCHECKED_CAST")
            val records = values[1] as List<SalaryRecordEntity>
            val calcRaw = values[2] as CalculatorState
            val dateFilter = values[3] as RecordDateFilter
            val machineFilter = values[4] as String?
            val reportMonth = values[5] as String

            // Resolve active machine for calculator
            val activeMachine = machines.firstOrNull { it.id == calcRaw.selectedMachineId }
                ?: machines.firstOrNull()
            val parsedStitches = calcRaw.stitchInput.filter { it.isDigit() }.toLongOrNull() ?: 0L
            val activeRate = activeMachine?.ratePerLakh ?: 0.0
            val liveEarnings = FormatUtils.calculateEarnings(parsedStitches, activeRate)

            val resolvedCalc = calcRaw.copy(
                selectedMachineId = activeMachine?.id,
                calculatedStitches = parsedStitches,
                calculatedRate = activeRate,
                calculatedEarnings = liveEarnings
            )

            val today = DateUtils.todayIso()
            val yesterday = DateUtils.yesterdayIso()
            val weekStart = DateUtils.startOfCurrentWeekIso()
            val weekEnd = DateUtils.endOfCurrentWeekIso()
            val currentMonth = DateUtils.currentYearMonth()

            // Filter records for Daily Records tab
            val filtered = records.filter { rec ->
                val dateMatches = when (dateFilter) {
                    RecordDateFilter.ALL -> true
                    RecordDateFilter.TODAY -> rec.dateIso == today
                    RecordDateFilter.YESTERDAY -> rec.dateIso == yesterday
                    RecordDateFilter.THIS_WEEK -> rec.dateIso in weekStart..weekEnd
                    RecordDateFilter.THIS_MONTH -> DateUtils.yearMonthOf(rec.dateIso) == currentMonth
                }
                val machineMatches = machineFilter == null || rec.machineName == machineFilter
                dateMatches && machineMatches
            }

            val grouped = filtered
                .groupBy { it.dateIso }
                .entries
                .sortedByDescending { it.key }
                .map { (dateIso, dayRecords) ->
                    DailyRecordGroup(
                        dateIso = dateIso,
                        totalEarnings = dayRecords.sumOf { it.earnings },
                        totalStitches = dayRecords.sumOf { it.stitches },
                        records = dayRecords
                    )
                }

            // Build Monthly Report summary
            val todayRecs = records.filter { it.dateIso == today }
            val yesterdayRecs = records.filter { it.dateIso == yesterday }
            val weekRecs = records.filter { it.dateIso in weekStart..weekEnd }
            val monthRecs = records.filter { DateUtils.yearMonthOf(it.dateIso) == reportMonth }

            val monthTotalEarnings = monthRecs.sumOf { it.earnings }
            val monthTotalStitches = monthRecs.sumOf { it.stitches }

            val machineColorById = machines.associate { it.id to it.colorIndex }
            val machineColorByName = machines.associate { it.name to it.colorIndex }

            val breakdown = monthRecs
                .groupBy { it.machineName }
                .entries
                .mapIndexed { idx, (machineName, mRecs) ->
                    val mEarnings = mRecs.sumOf { it.earnings }
                    val mStitches = mRecs.sumOf { it.stitches }
                    val firstId = mRecs.first().machineId
                    val colorIdx = machineColorById[firstId]
                        ?: machineColorByName[machineName]
                        ?: (idx % MachineColorPalette.size)
                    val share = if (monthTotalEarnings > 0.0) {
                        (mEarnings / monthTotalEarnings).toFloat().coerceIn(0f, 1f)
                    } else 0f
                    MachineEarningsSummary(
                        machineKey = machineName,
                        machineId = firstId,
                        machineName = machineName,
                        colorIndex = colorIdx,
                        totalStitches = mStitches,
                        totalEarnings = mEarnings,
                        entryCount = mRecs.size,
                        shareFraction = share
                    )
                }
                .sortedByDescending { it.totalEarnings }

            val reportSummary = MonthlyReportSummary(
                selectedYearMonth = reportMonth,
                todayEarnings = todayRecs.sumOf { it.earnings },
                todayStitches = todayRecs.sumOf { it.stitches },
                todayEntryCount = todayRecs.size,
                yesterdayEarnings = yesterdayRecs.sumOf { it.earnings },
                yesterdayStitches = yesterdayRecs.sumOf { it.stitches },
                thisWeekEarnings = weekRecs.sumOf { it.earnings },
                thisWeekStitches = weekRecs.sumOf { it.stitches },
                selectedMonthEarnings = monthTotalEarnings,
                selectedMonthStitches = monthTotalStitches,
                selectedMonthEntryCount = monthRecs.size,
                allTimeEarnings = records.sumOf { it.earnings },
                allTimeStitches = records.sumOf { it.stitches },
                machineBreakdown = breakdown
            )

            SalaryUiState(
                machines = machines,
                allRecords = records,
                filteredRecordGroups = grouped,
                filteredTotalEarnings = filtered.sumOf { it.earnings },
                filteredTotalStitches = filtered.sumOf { it.stitches },
                dateFilter = dateFilter,
                machineFilterName = machineFilter,
                selectedReportMonth = reportMonth,
                reportSummary = reportSummary,
                selectedMonthRecords = monthRecs,
                calculator = resolvedCalc,
                isLoading = false
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = SalaryUiState()
        )
    }

    // --- Calculator Actions ---

    fun selectCalculatorMachine(machineId: Long) {
        _calculatorState.update { it.copy(selectedMachineId = machineId) }
    }

    fun updateStitchInput(raw: String) {
        val digitsOnly = raw.filter { it.isDigit() }.take(11)
        _calculatorState.update {
            it.copy(
                stitchInput = digitsOnly,
                hasExplicitCalculation = digitsOnly.isNotEmpty()
            )
        }
    }

    fun addQuickStitches(delta: Long) {
        val current = _calculatorState.value.stitchInput.toLongOrNull() ?: 0L
        val next = (current + delta).coerceAtMost(999_999_999L)
        _calculatorState.update {
            it.copy(
                stitchInput = next.toString(),
                hasExplicitCalculation = true
            )
        }
    }

    fun clearCalculatorInputs() {
        _calculatorState.update {
            it.copy(
                stitchInput = "",
                noteInput = "",
                hasExplicitCalculation = false
            )
        }
    }

    fun triggerExplicitCalculate() {
        _calculatorState.update { it.copy(hasExplicitCalculation = true) }
    }

    fun updateCalculatorDate(isoDate: String) {
        _calculatorState.update { it.copy(selectedDateIso = isoDate) }
    }

    fun updateCalculatorNote(note: String) {
        _calculatorState.update { it.copy(noteInput = note.take(60)) }
    }

    fun saveCalculatedRecord(onResult: (Boolean) -> Unit) {
        val state = uiState.value
        val calc = state.calculator
        val machine = state.machines.firstOrNull { it.id == calc.selectedMachineId }
        val stitches = calc.stitchInput.toLongOrNull() ?: 0L

        if (machine == null || stitches <= 0L) {
            onResult(false)
            return
        }

        val earnings = FormatUtils.calculateEarnings(stitches, machine.ratePerLakh)
        viewModelScope.launch {
            repository.addRecord(
                SalaryRecordEntity(
                    machineId = machine.id,
                    machineName = machine.name,
                    ratePerLakh = machine.ratePerLakh,
                    stitches = stitches,
                    earnings = earnings,
                    dateIso = calc.selectedDateIso,
                    note = calc.noteInput.trim()
                )
            )
            _calculatorState.update {
                it.copy(
                    stitchInput = "",
                    noteInput = "",
                    hasExplicitCalculation = false
                )
            }
            onResult(true)
        }
    }

    // --- Records Actions ---

    fun setDateFilter(filter: RecordDateFilter) {
        _dateFilter.value = filter
    }

    fun setMachineFilter(machineName: String?) {
        _machineFilterName.value = machineName
    }

    fun updateRecord(
        original: SalaryRecordEntity,
        machineId: Long,
        machineName: String,
        ratePerLakh: Double,
        stitches: Long,
        dateIso: String,
        note: String
    ) {
        val recalculated = FormatUtils.calculateEarnings(stitches, ratePerLakh)
        viewModelScope.launch {
            repository.updateRecord(
                original.copy(
                    machineId = machineId,
                    machineName = machineName.trim(),
                    ratePerLakh = ratePerLakh,
                    stitches = stitches,
                    earnings = recalculated,
                    dateIso = dateIso,
                    note = note.trim()
                )
            )
        }
    }

    fun deleteRecord(record: SalaryRecordEntity) {
        viewModelScope.launch {
            repository.deleteRecord(record)
        }
    }

    // --- Report Actions ---

    fun shiftReportMonth(delta: Int) {
        _selectedReportMonth.update { DateUtils.shiftYearMonth(it, delta) }
    }

    fun resetReportToCurrentMonth() {
        _selectedReportMonth.value = DateUtils.currentYearMonth()
    }

    // --- Machine CRUD Actions ---

    fun addMachine(name: String, ratePerLakh: Double, colorIndex: Int, selectInCalculator: Boolean = false) {
        viewModelScope.launch {
            val newId = repository.addMachine(name, ratePerLakh, colorIndex)
            if (selectInCalculator) {
                _calculatorState.update { it.copy(selectedMachineId = newId) }
            }
        }
    }

    fun updateMachine(machine: MachineEntity) {
        viewModelScope.launch {
            repository.updateMachine(machine)
        }
    }

    fun deleteMachine(machine: MachineEntity) {
        viewModelScope.launch {
            repository.deleteMachine(machine)
        }
    }
}
