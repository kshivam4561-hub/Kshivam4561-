package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SalaryRecordEntity
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.MachineColorDot
import com.example.ui.components.RecordEditDialog
import com.example.ui.components.machineAccentColor
import com.example.ui.viewmodel.DailyRecordGroup
import com.example.ui.viewmodel.RecordDateFilter
import com.example.ui.viewmodel.SalaryUiState
import com.example.util.DateUtils
import com.example.util.FormatUtils

@Composable
fun RecordsScreen(
    uiState: SalaryUiState,
    onDateFilterChange: (RecordDateFilter) -> Unit,
    onMachineFilterChange: (String?) -> Unit,
    onUpdateRecord: (
        original: SalaryRecordEntity,
        machineId: Long,
        machineName: String,
        ratePerLakh: Double,
        stitches: Long,
        dateIso: String,
        note: String
    ) -> Unit,
    onDeleteRecord: (SalaryRecordEntity) -> Unit,
    onGoToCalculator: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingRecord by remember { mutableStateOf<SalaryRecordEntity?>(null) }
    var deletingRecord by remember { mutableStateOf<SalaryRecordEntity?>(null) }

    val machineColorMap = remember(uiState.machines) {
        uiState.machines.associate { it.name to it.colorIndex }
    }
    val allMachineNamesInData = remember(uiState.machines, uiState.allRecords) {
        (uiState.machines.map { it.name } + uiState.allRecords.map { it.machineName }).distinct()
    }

    editingRecord?.let { rec ->
        RecordEditDialog(
            record = rec,
            machines = uiState.machines,
            onDismiss = { editingRecord = null },
            onSave = { mId, mName, rate, stitches, dateIso, note ->
                onUpdateRecord(rec, mId, mName, rate, stitches, dateIso, note)
                editingRecord = null
            }
        )
    }

    deletingRecord?.let { rec ->
        ConfirmDeleteDialog(
            title = stringResource(R.string.records_delete_title),
            message = stringResource(R.string.records_delete_message),
            onConfirm = {
                onDeleteRecord(rec)
                deletingRecord = null
            },
            onDismiss = { deletingRecord = null }
        )
    }

    Column(modifier = modifier.fillMaxSize()) {
        // Filter Header Section
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Summary Strip for active filter
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.records_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${FormatUtils.formatIndianInteger(uiState.filteredTotalStitches)} Stitch",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text(
                            text = FormatUtils.formatRupees(uiState.filteredTotalEarnings),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }

                // Date Filter Chips
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val filters = listOf(
                        RecordDateFilter.ALL to R.string.records_filter_all,
                        RecordDateFilter.TODAY to R.string.records_filter_today,
                        RecordDateFilter.YESTERDAY to R.string.records_filter_yesterday,
                        RecordDateFilter.THIS_WEEK to R.string.records_filter_week,
                        RecordDateFilter.THIS_MONTH to R.string.records_filter_month
                    )
                    items(filters) { (filter, labelRes) ->
                        FilterChip(
                            selected = uiState.dateFilter == filter,
                            onClick = { onDateFilterChange(filter) },
                            label = { Text(stringResource(labelRes)) },
                            modifier = Modifier.testTag("records_filter_${filter.name.lowercase()}")
                        )
                    }
                }

                // Machine Filter Chips
                if (allMachineNamesInData.isNotEmpty()) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = uiState.machineFilterName == null,
                                onClick = { onMachineFilterChange(null) },
                                label = { Text(stringResource(R.string.records_all_machines)) },
                                modifier = Modifier.testTag("machine_filter_all")
                            )
                        }
                        items(allMachineNamesInData) { name ->
                            val colorIdx = machineColorMap[name] ?: 0
                            FilterChip(
                                selected = uiState.machineFilterName == name,
                                onClick = {
                                    onMachineFilterChange(if (uiState.machineFilterName == name) null else name)
                                },
                                leadingIcon = { MachineColorDot(colorIdx, size = 10.dp) },
                                label = { Text(name) },
                                modifier = Modifier.testTag("machine_filter_$name")
                            )
                        }
                    }
                }
            }
        }

        if (uiState.filteredRecordGroups.isEmpty()) {
            RecordsEmptyState(
                hasAnyRecordsAtAll = uiState.allRecords.isNotEmpty(),
                onGoToCalculator = onGoToCalculator,
                onResetFilters = {
                    onDateFilterChange(RecordDateFilter.ALL)
                    onMachineFilterChange(null)
                }
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                uiState.filteredRecordGroups.forEach { group ->
                    item(key = "header_${group.dateIso}") {
                        DayGroupHeader(group = group)
                    }
                    items(group.records, key = { it.id }) { record ->
                        val colorIdx = machineColorMap[record.machineName] ?: (record.machineId.toInt())
                        SalaryRecordCard(
                            record = record,
                            colorIndex = colorIdx,
                            onEditClick = { editingRecord = record },
                            onDeleteClick = { deletingRecord = record }
                        )
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun DayGroupHeader(group: DailyRecordGroup) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = DateUtils.formatHindiDate(group.dateIso),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "${group.records.size} एंट्री • ${FormatUtils.formatIndianInteger(group.totalStitches)} Stitch",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Surface(
            color = MaterialTheme.colorScheme.primaryContainer,
            shape = RoundedCornerShape(999.dp)
        ) {
            Text(
                text = FormatUtils.formatRupees(group.totalEarnings),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun SalaryRecordCard(
    record: SalaryRecordEntity,
    colorIndex: Int,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val accent = machineAccentColor(colorIndex)

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("salary_record_card_${record.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left colored thread bar
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(92.dp)
                    .background(accent)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = record.machineName,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "${FormatUtils.formatRate(record.ratePerLakh)}/लाख",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Text(
                    text = "${FormatUtils.formatIndianInteger(record.stitches)} Stitch",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (record.note.isNotBlank()) {
                    Text(
                        text = record.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                Text(
                    text = FormatUtils.formatRupees(record.earnings),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Row {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier.testTag("edit_record_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = stringResource(R.string.action_edit),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.testTag("delete_record_${record.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.action_delete),
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RecordsEmptyState(
    hasAnyRecordsAtAll: Boolean,
    onGoToCalculator: () -> Unit,
    onResetFilters: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_ledger),
            contentDescription = stringResource(R.string.records_empty_title),
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(width = 220.dp, height = 165.dp)
                .clip(RoundedCornerShape(20.dp))
        )
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = if (hasAnyRecordsAtAll) {
                "इस फ़िल्टर में कोई रिकॉर्ड नहीं मिला"
            } else {
                stringResource(R.string.records_empty_title)
            },
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (hasAnyRecordsAtAll) {
                "अन्य तारीख या मशीन चुनकर अपने रिकॉर्ड देखें।"
            } else {
                stringResource(R.string.records_empty_desc)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(18.dp))
        Button(
            onClick = if (hasAnyRecordsAtAll) onResetFilters else onGoToCalculator,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .height(50.dp)
                .testTag("records_empty_cta_button")
        ) {
            if (!hasAnyRecordsAtAll) {
                Icon(Icons.Default.Calculate, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = if (hasAnyRecordsAtAll) {
                    "सभी रिकॉर्ड दिखाएं"
                } else {
                    stringResource(R.string.records_go_calculator)
                }
            )
        }
    }
}
