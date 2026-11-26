package com.example.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MachineEntity
import com.example.data.SalaryRecordEntity
import com.example.util.DateUtils
import com.example.util.FormatUtils

@Composable
fun RecordEditDialog(
    record: SalaryRecordEntity,
    machines: List<MachineEntity>,
    onDismiss: () -> Unit,
    onSave: (
        machineId: Long,
        machineName: String,
        ratePerLakh: Double,
        stitches: Long,
        dateIso: String,
        note: String
    ) -> Unit
) {
    var selectedMachineId by remember(record) { mutableLongStateOf(record.machineId) }
    var machineName by remember(record) { mutableStateOf(record.machineName) }
    var rateText by remember(record) {
        mutableStateOf(
            if (record.ratePerLakh % 1.0 == 0.0) {
                record.ratePerLakh.toLong().toString()
            } else {
                record.ratePerLakh.toString()
            }
        )
    }
    var stitchesText by remember(record) { mutableStateOf(record.stitches.toString()) }
    var dateIso by remember(record) { mutableStateOf(record.dateIso) }
    var note by remember(record) { mutableStateOf(record.note) }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val parsedStitches = stitchesText.toLongOrNull() ?: 0L
    val parsedRate = rateText.toDoubleOrNull() ?: 0.0
    val previewEarnings = FormatUtils.calculateEarnings(parsedStitches, parsedRate)

    if (showDatePicker) {
        HindiDatePickerDialog(
            initialDateIso = dateIso,
            onDateSelected = { dateIso = it },
            onDismiss = { showDatePicker = false }
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.records_edit_title),
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (machines.isNotEmpty()) {
                    Text(
                        text = stringResource(R.string.calc_select_machine),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        machines.forEach { machine ->
                            val selected = machine.id == selectedMachineId && machine.name == machineName
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedMachineId = machine.id
                                    machineName = machine.name
                                    rateText = if (machine.ratePerLakh % 1.0 == 0.0) {
                                        machine.ratePerLakh.toLong().toString()
                                    } else {
                                        machine.ratePerLakh.toString()
                                    }
                                    errorMsg = null
                                },
                                leadingIcon = { MachineColorDot(machine.colorIndex, size = 10.dp) },
                                label = { Text(machine.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = stitchesText,
                    onValueChange = { raw ->
                        stitchesText = raw.filter { it.isDigit() }.take(11)
                        errorMsg = null
                    },
                    label = { Text(stringResource(R.string.calc_stitches_label)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_record_stitches_input")
                )

                OutlinedTextField(
                    value = rateText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1) {
                            rateText = cleaned.take(8)
                            errorMsg = null
                        }
                    },
                    label = { Text(stringResource(R.string.machines_rate_label)) },
                    prefix = { Text("₹ ", fontWeight = FontWeight.Bold) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_record_rate_input")
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                        .testTag("edit_record_date_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = stringResource(R.string.calc_date_label),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.calc_date_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = DateUtils.formatHindiDate(dateIso),
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(60) },
                    label = { Text(stringResource(R.string.calc_note_label)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_record_note_input")
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "नई कमाई",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = FormatUtils.formatRupees(previewEarnings),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedStitches <= 0L || parsedRate <= 0.0) {
                        errorMsg = "कृपया सही Stitch संख्या और रेट डालें"
                    } else {
                        onSave(
                            selectedMachineId,
                            machineName,
                            parsedRate,
                            parsedStitches,
                            dateIso,
                            note
                        )
                    }
                },
                modifier = Modifier.testTag("edit_record_save_button")
            ) {
                Text(text = stringResource(R.string.action_update))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("edit_record_cancel_button")
            ) {
                Text(text = stringResource(R.string.action_cancel))
            }
        }
    )
}
