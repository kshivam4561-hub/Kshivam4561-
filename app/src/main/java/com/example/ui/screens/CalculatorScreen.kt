package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.PrecisionManufacturing
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MachineEntity
import com.example.ui.components.HeroTextileBannerCard
import com.example.ui.components.HindiDatePickerDialog
import com.example.ui.components.MachineColorDot
import com.example.ui.components.StitchDashedDivider
import com.example.ui.components.StitchedAccentFrame
import com.example.ui.components.machineAccentColor
import com.example.ui.theme.DisplayNumericFontFamily
import com.example.ui.viewmodel.SalaryUiState
import com.example.util.DateUtils
import com.example.util.FormatUtils

@Composable
fun CalculatorScreen(
    uiState: SalaryUiState,
    onSelectMachine: (Long) -> Unit,
    onStitchInputChange: (String) -> Unit,
    onAddQuickStitches: (Long) -> Unit,
    onClearInputs: () -> Unit,
    onDateChange: (String) -> Unit,
    onNoteChange: (String) -> Unit,
    onCalculateClick: () -> Unit,
    onSaveRecordClick: () -> Unit,
    onAddMachineClick: () -> Unit,
    onOpenRecordsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current
    var showDatePicker by remember { mutableStateOf(false) }

    val calc = uiState.calculator
    val selectedMachine = uiState.machines.firstOrNull { it.id == calc.selectedMachineId }
    val todaySummary = uiState.reportSummary

    if (showDatePicker) {
        HindiDatePickerDialog(
            initialDateIso = calc.selectedDateIso,
            onDateSelected = onDateChange,
            onDismiss = { showDatePicker = false }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner: Today's Running Earnings
        HeroTextileBannerCard(
            title = stringResource(R.string.calc_today_summary),
            primaryValue = FormatUtils.formatRupees(todaySummary.todayEarnings),
            subtitle = if (todaySummary.todayEntryCount > 0) {
                "${FormatUtils.formatIndianInteger(todaySummary.todayStitches)} Stitch • ${todaySummary.todayEntryCount} एंट्री आज दर्ज"
            } else {
                DateUtils.formatHindiDate(DateUtils.todayIso())
            },
            badgeText = stringResource(R.string.today_label),
            modifier = Modifier
                .clickable { onOpenRecordsClick() }
                .testTag("today_summary_banner")
        )

        if (uiState.machines.isEmpty()) {
            EmptyMachinePromptCard(onAddMachineClick = onAddMachineClick)
        } else {
            // 1. Machine Selector Section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.calc_select_machine),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${uiState.machines.size} मशीनें",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(end = 4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(uiState.machines, key = { it.id }) { machine ->
                        MachineSelectCard(
                            machine = machine,
                            isSelected = machine.id == selectedMachine?.id,
                            onClick = { onSelectMachine(machine.id) }
                        )
                    }
                    item(key = "add_machine_chip") {
                        Surface(
                            onClick = onAddMachineClick,
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .height(74.dp)
                                .testTag("calc_add_machine_card")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Add,
                                    contentDescription = stringResource(R.string.machines_add),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.calc_add_machine_short),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            // 2. Large Stitch Input Box Card
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.calc_stitches_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (selectedMachine != null) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    text = "${FormatUtils.formatRate(selectedMachine.ratePerLakh)} / लाख",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Oversized Stitch Input Box
                    OutlinedTextField(
                        value = calc.stitchInput,
                        onValueChange = onStitchInputChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.calc_stitches_hint),
                                style = TextStyle(
                                    fontFamily = DisplayNumericFontFamily,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                            )
                        },
                        textStyle = TextStyle(
                            fontFamily = DisplayNumericFontFamily,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontFeatureSettings = "tnum"
                        ),
                        trailingIcon = {
                            if (calc.stitchInput.isNotEmpty()) {
                                IconButton(
                                    onClick = onClearInputs,
                                    modifier = Modifier.testTag("clear_stitch_input_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = stringResource(R.string.calc_clear)
                                    )
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedContainerColor = MaterialTheme.colorScheme.background,
                            unfocusedContainerColor = MaterialTheme.colorScheme.background
                        ),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Number,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                onCalculateClick()
                            }
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("stitch_input_field")
                    )

                    AnimatedVisibility(
                        visible = calc.calculatedStitches > 0L,
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Text(
                            text = "दर्ज Stitch: ${FormatUtils.formatStitchesWithLakhHint(calc.calculatedStitches)}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Quick Increment Chips for fast shop-floor entry
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val presets = listOf(
                            25_000L to "+25,000",
                            50_000L to "+50,000",
                            100_000L to "+1 लाख"
                        )
                        items(presets) { (delta, label) ->
                            SuggestionChip(
                                onClick = { onAddQuickStitches(delta) },
                                label = {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                },
                                modifier = Modifier.testTag("quick_stitch_$delta")
                            )
                        }
                        if (calc.stitchInput.isNotEmpty()) {
                            item {
                                SuggestionChip(
                                    onClick = onClearInputs,
                                    label = {
                                        Text(
                                            text = stringResource(R.string.calc_clear),
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    modifier = Modifier.testTag("quick_stitch_clear")
                                )
                            }
                        }
                    }

                    StitchDashedDivider()

                    // Date selector + optional note row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = { showDatePicker = true },
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .testTag("calc_date_selector")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = stringResource(R.string.calc_date_label),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.calc_date_label),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = DateUtils.formatHindiDate(calc.selectedDateIso),
                                        style = MaterialTheme.typography.labelLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = calc.noteInput,
                        onValueChange = onNoteChange,
                        label = { Text(stringResource(R.string.calc_note_label)) },
                        placeholder = { Text(stringResource(R.string.calc_note_hint)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = null
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calc_note_input")
                    )

                    // Calculate Button
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onCalculateClick()
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("calculate_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.calc_button),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }

            // 3. Large Salary Display Card (बड़ी Salary Display)
            StitchedAccentFrame(
                borderColor = MaterialTheme.colorScheme.secondary,
                containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                    .testTag("salary_result_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.calc_result_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )

                    Text(
                        text = FormatUtils.formatRupees(calc.calculatedEarnings, alwaysShowDecimals = calc.calculatedEarnings % 1.0 != 0.0),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 46.sp),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.testTag("salary_display_amount")
                    )

                    val formulaText = if (calc.calculatedStitches > 0L && selectedMachine != null) {
                        "${FormatUtils.formatIndianInteger(calc.calculatedStitches)} × ${FormatUtils.formatRate(selectedMachine.ratePerLakh)} ÷ 1,00,000"
                    } else {
                        stringResource(R.string.calc_formula_hint)
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = formulaText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            onSaveRecordClick()
                        },
                        enabled = calc.calculatedStitches > 0L && selectedMachine != null,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.tertiary,
                            contentColor = MaterialTheme.colorScheme.onTertiary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("save_daily_record_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Save,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.calc_save_button),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
    }
}

@Composable
private fun MachineSelectCard(
    machine: MachineEntity,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val accent = machineAccentColor(machine.colorIndex)
    val containerColor = if (isSelected) {
        accent
    } else {
        MaterialTheme.colorScheme.surface
    }
    val contentColor = if (isSelected) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val subColor = if (isSelected) {
        Color.White.copy(alpha = 0.88f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = if (isSelected) 4.dp else 0.dp,
        modifier = Modifier
            .height(74.dp)
            .testTag("select_machine_${machine.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                MachineColorDot(machine.colorIndex, size = 12.dp)
            }
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = machine.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${FormatUtils.formatRate(machine.ratePerLakh)} / लाख",
                    style = MaterialTheme.typography.labelMedium,
                    color = subColor
                )
            }
        }
    }
}

@Composable
private fun EmptyMachinePromptCard(onAddMachineClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.PrecisionManufacturing,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Text(
                text = stringResource(R.string.calc_no_machine_title),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Text(
                text = stringResource(R.string.calc_no_machine_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = onAddMachineClick,
                modifier = Modifier
                    .height(50.dp)
                    .testTag("empty_add_machine_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.machines_add))
            }
        }
    }
}
