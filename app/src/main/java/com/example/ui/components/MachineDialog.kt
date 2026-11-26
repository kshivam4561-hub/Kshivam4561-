package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MachineEntity
import com.example.ui.theme.MachineColorPalette
import com.example.util.FormatUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MachineEditorDialog(
    existingMachine: MachineEntity?,
    suggestedColorIndex: Int,
    onDismiss: () -> Unit,
    onSave: (name: String, ratePerLakh: Double, colorIndex: Int) -> Unit
) {
    var name by remember(existingMachine) { mutableStateOf(existingMachine?.name ?: "") }
    var rateText by remember(existingMachine) {
        mutableStateOf(
            existingMachine?.ratePerLakh?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var selectedColor by remember(existingMachine) {
        mutableIntStateOf(existingMachine?.colorIndex ?: (suggestedColorIndex % MachineColorPalette.size))
    }
    var nameError by remember { mutableStateOf<String?>(null) }
    var rateError by remember { mutableStateOf<String?>(null) }

    val nameErrorText = stringResource(R.string.machines_error_name)
    val rateErrorText = stringResource(R.string.machines_error_rate)
    val parsedRate = rateText.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingMachine == null) {
                    stringResource(R.string.machines_add)
                } else {
                    stringResource(R.string.machines_edit)
                },
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it.take(32)
                        nameError = null
                    },
                    label = { Text(stringResource(R.string.machines_name_label)) },
                    placeholder = { Text(stringResource(R.string.machines_name_hint)) },
                    singleLine = true,
                    isError = nameError != null,
                    supportingText = nameError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("machine_name_input")
                )

                OutlinedTextField(
                    value = rateText,
                    onValueChange = { raw ->
                        val cleaned = raw.filter { it.isDigit() || it == '.' }
                        if (cleaned.count { it == '.' } <= 1) {
                            rateText = cleaned.take(8)
                            rateError = null
                        }
                    },
                    label = { Text(stringResource(R.string.machines_rate_label)) },
                    placeholder = { Text(stringResource(R.string.machines_rate_hint)) },
                    prefix = { Text("₹ ", fontWeight = FontWeight.Bold) },
                    singleLine = true,
                    isError = rateError != null,
                    supportingText = rateError?.let { err -> { Text(err) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("machine_rate_input")
                )

                // Quick rate presets
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(180, 190, 200, 220, 250).forEach { preset ->
                        FilterChip(
                            selected = parsedRate == preset.toDouble(),
                            onClick = {
                                rateText = preset.toString()
                                rateError = null
                            },
                            label = { Text("₹$preset") },
                            modifier = Modifier.testTag("rate_preset_$preset")
                        )
                    }
                }

                if (parsedRate != null && parsedRate > 0.0) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "उदाहरण: 1,00,000 Stitch = ${FormatUtils.formatRupees(parsedRate)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                Text(
                    text = "मशीन का रंग चुनें",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MachineColorPalette.forEachIndexed { idx, color ->
                        val isSelected = idx == selectedColor
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(color)
                                .then(
                                    if (isSelected) {
                                        Modifier.border(
                                            width = 2.5.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = CircleShape
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { selectedColor = idx }
                                .semantics { contentDescription = "रंग ${idx + 1}" }
                                .testTag("machine_color_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = name.trim()
                    val rateVal = rateText.toDoubleOrNull()
                    var valid = true
                    if (trimmed.isEmpty()) {
                        nameError = nameErrorText
                        valid = false
                    }
                    if (rateVal == null || rateVal <= 0.0) {
                        rateError = rateErrorText
                        valid = false
                    }
                    if (valid && rateVal != null) {
                        onSave(trimmed, rateVal, selectedColor)
                    }
                },
                modifier = Modifier.testTag("machine_save_button")
            ) {
                Text(
                    text = if (existingMachine == null) {
                        stringResource(R.string.action_save)
                    } else {
                        stringResource(R.string.action_update)
                    }
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("machine_cancel_button")
            ) {
                Text(text = stringResource(R.string.action_cancel))
            }
        }
    )
}
