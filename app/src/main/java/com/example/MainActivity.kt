package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.PrecisionManufacturing
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.MachineEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.MachineEditorDialog
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.MachinesScreen
import com.example.ui.screens.RecordsScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.theme.EmbroiderySalaryTheme
import com.example.ui.viewmodel.AppTab
import com.example.ui.viewmodel.SalaryViewModel
import com.example.util.ReportExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EmbroiderySalaryTheme {
                EmbroiderySalaryApp()
            }
        }
    }
}

private data class NavDestination(
    val tab: AppTab,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val appDestinations = listOf(
    NavDestination(
        tab = AppTab.CALCULATOR,
        labelRes = R.string.nav_calculator,
        selectedIcon = Icons.Filled.Calculate,
        unselectedIcon = Icons.Outlined.Calculate,
        testTag = "nav_tab_calculator"
    ),
    NavDestination(
        tab = AppTab.RECORDS,
        labelRes = R.string.nav_records,
        selectedIcon = Icons.Filled.ReceiptLong,
        unselectedIcon = Icons.Outlined.ReceiptLong,
        testTag = "nav_tab_records"
    ),
    NavDestination(
        tab = AppTab.REPORT,
        labelRes = R.string.nav_report,
        selectedIcon = Icons.Filled.Assessment,
        unselectedIcon = Icons.Outlined.Assessment,
        testTag = "nav_tab_report"
    ),
    NavDestination(
        tab = AppTab.MACHINES,
        labelRes = R.string.nav_machines,
        selectedIcon = Icons.Filled.PrecisionManufacturing,
        unselectedIcon = Icons.Outlined.PrecisionManufacturing,
        testTag = "nav_tab_machines"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmbroiderySalaryApp(
    viewModel: SalaryViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(AppTab.CALCULATOR) }
    var showAddMachineDialog by remember { mutableStateOf(false) }
    var selectAddedMachineInCalc by remember { mutableStateOf(false) }
    var editingMachine by remember { mutableStateOf<MachineEntity?>(null) }
    var deletingMachine by remember { mutableStateOf<MachineEntity?>(null) }

    // Pre-resolved strings for callbacks
    val msgSavedRecord = stringResource(R.string.calc_saved_toast)
    val msgInvalidStitches = stringResource(R.string.calc_invalid_stitches)
    val msgRecordUpdated = stringResource(R.string.records_updated_toast)
    val msgRecordDeleted = stringResource(R.string.records_deleted_toast)
    val msgMachineSaved = stringResource(R.string.machines_saved_toast)
    val msgMachineDeleted = stringResource(R.string.machines_deleted_toast)
    val msgPdfSuccess = stringResource(R.string.report_export_success_pdf)
    val msgExcelSuccess = stringResource(R.string.report_export_success_excel)
    val msgExportError = stringResource(R.string.report_export_error)

    // Back navigation from secondary tabs returns to Calculator home tab
    BackHandler(enabled = currentTab != AppTab.CALCULATOR) {
        currentTab = AppTab.CALCULATOR
    }

    // Zero-permission SAF CreateDocument launchers for PDF & Excel backup
    val savePdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val reportSnapshot = uiState.reportSummary
            val recordsSnapshot = uiState.selectedMonthRecords
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            ReportExporter.writePdfReport(
                                context = context,
                                outputStream = stream,
                                report = reportSnapshot,
                                monthRecords = recordsSnapshot
                            )
                        } ?: error("Cannot open output stream")
                    }.isSuccess
                }
                snackbarHostState.showSnackbar(if (ok) msgPdfSuccess else msgExportError)
            }
        }
    }

    val saveExcelLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
        )
    ) { uri ->
        if (uri != null) {
            val reportSnapshot = uiState.reportSummary
            val recordsSnapshot = uiState.selectedMonthRecords
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { stream ->
                            ReportExporter.writeExcelXlsxReport(
                                outputStream = stream,
                                report = reportSnapshot,
                                monthRecords = recordsSnapshot
                            )
                        } ?: error("Cannot open output stream")
                    }.isSuccess
                }
                snackbarHostState.showSnackbar(if (ok) msgExcelSuccess else msgExportError)
            }
        }
    }

    fun sharePdf() {
        val reportSnapshot = uiState.reportSummary
        val recordsSnapshot = uiState.selectedMonthRecords
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    ReportExporter.createShareablePdfIntent(context, reportSnapshot, recordsSnapshot)
                }
            }
            result.onSuccess { shareIntent ->
                context.startActivity(Intent.createChooser(shareIntent, "PDF रिपोर्ट शेयर करें"))
            }.onFailure {
                snackbarHostState.showSnackbar(msgExportError)
            }
        }
    }

    fun shareExcel() {
        val reportSnapshot = uiState.reportSummary
        val recordsSnapshot = uiState.selectedMonthRecords
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    ReportExporter.createShareableExcelIntent(context, reportSnapshot, recordsSnapshot)
                }
            }
            result.onSuccess { shareIntent ->
                context.startActivity(Intent.createChooser(shareIntent, "Excel रिपोर्ट शेयर करें"))
            }.onFailure {
                snackbarHostState.showSnackbar(msgExportError)
            }
        }
    }

    // Machine Add / Edit Dialog
    if (showAddMachineDialog || editingMachine != null) {
        MachineEditorDialog(
            existingMachine = editingMachine,
            suggestedColorIndex = uiState.machines.size,
            onDismiss = {
                showAddMachineDialog = false
                editingMachine = null
            },
            onSave = { name, ratePerLakh, colorIndex ->
                val existing = editingMachine
                if (existing == null) {
                    viewModel.addMachine(
                        name = name,
                        ratePerLakh = ratePerLakh,
                        colorIndex = colorIndex,
                        selectInCalculator = selectAddedMachineInCalc
                    )
                } else {
                    viewModel.updateMachine(
                        existing.copy(
                            name = name,
                            ratePerLakh = ratePerLakh,
                            colorIndex = colorIndex
                        )
                    )
                }
                showAddMachineDialog = false
                editingMachine = null
                scope.launch { snackbarHostState.showSnackbar(msgMachineSaved) }
            }
        )
    }

    deletingMachine?.let { machine ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.machines_delete_title),
            message = stringResource(R.string.machines_delete_message),
            onConfirm = {
                viewModel.deleteMachine(machine)
                deletingMachine = null
                scope.launch { snackbarHostState.showSnackbar(msgMachineDeleted) }
            },
            onDismiss = { deletingMachine = null }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.app_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        appDestinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = dest.tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(dest.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        appDestinations.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = dest.tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes)
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                modifier = Modifier.testTag(dest.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 700.dp)
                            .fillMaxHeight()
                    ) {
                        when (currentTab) {
                            AppTab.CALCULATOR -> {
                                CalculatorScreen(
                                    uiState = uiState,
                                    onSelectMachine = viewModel::selectCalculatorMachine,
                                    onStitchInputChange = viewModel::updateStitchInput,
                                    onAddQuickStitches = viewModel::addQuickStitches,
                                    onClearInputs = viewModel::clearCalculatorInputs,
                                    onDateChange = viewModel::updateCalculatorDate,
                                    onNoteChange = viewModel::updateCalculatorNote,
                                    onCalculateClick = {
                                        if (uiState.calculator.calculatedStitches <= 0L) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar(msgInvalidStitches)
                                            }
                                        } else {
                                            viewModel.triggerExplicitCalculate()
                                        }
                                    },
                                    onSaveRecordClick = {
                                        viewModel.saveCalculatedRecord { success ->
                                            scope.launch {
                                                snackbarHostState.showSnackbar(
                                                    if (success) msgSavedRecord else msgInvalidStitches
                                                )
                                            }
                                        }
                                    },
                                    onAddMachineClick = {
                                        selectAddedMachineInCalc = true
                                        showAddMachineDialog = true
                                    },
                                    onOpenRecordsClick = { currentTab = AppTab.RECORDS }
                                )
                            }

                            AppTab.RECORDS -> {
                                RecordsScreen(
                                    uiState = uiState,
                                    onDateFilterChange = viewModel::setDateFilter,
                                    onMachineFilterChange = viewModel::setMachineFilter,
                                    onUpdateRecord = { original, mId, mName, rate, stitches, dateIso, note ->
                                        viewModel.updateRecord(
                                            original = original,
                                            machineId = mId,
                                            machineName = mName,
                                            ratePerLakh = rate,
                                            stitches = stitches,
                                            dateIso = dateIso,
                                            note = note
                                        )
                                        scope.launch {
                                            snackbarHostState.showSnackbar(msgRecordUpdated)
                                        }
                                    },
                                    onDeleteRecord = { rec ->
                                        viewModel.deleteRecord(rec)
                                        scope.launch {
                                            snackbarHostState.showSnackbar(msgRecordDeleted)
                                        }
                                    },
                                    onGoToCalculator = { currentTab = AppTab.CALCULATOR }
                                )
                            }

                            AppTab.REPORT -> {
                                ReportScreen(
                                    uiState = uiState,
                                    onPreviousMonth = { viewModel.shiftReportMonth(-1) },
                                    onNextMonth = { viewModel.shiftReportMonth(1) },
                                    onResetCurrentMonth = viewModel::resetReportToCurrentMonth,
                                    onSavePdfClick = {
                                        savePdfLauncher.launch(
                                            ReportExporter.buildPdfFileName(uiState.selectedReportMonth)
                                        )
                                    },
                                    onSharePdfClick = ::sharePdf,
                                    onSaveExcelClick = {
                                        saveExcelLauncher.launch(
                                            ReportExporter.buildExcelFileName(uiState.selectedReportMonth)
                                        )
                                    },
                                    onShareExcelClick = ::shareExcel
                                )
                            }

                            AppTab.MACHINES -> {
                                MachinesScreen(
                                    machines = uiState.machines,
                                    onAddMachineClick = {
                                        selectAddedMachineInCalc = false
                                        showAddMachineDialog = true
                                    },
                                    onEditMachineClick = { editingMachine = it },
                                    onDeleteMachineClick = { deletingMachine = it }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
