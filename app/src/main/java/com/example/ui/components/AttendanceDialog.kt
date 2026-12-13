package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.AttendanceEntity
import com.example.data.local.UserSettings
import com.example.data.model.AttendanceStatus
import com.example.data.model.EarningMode
import com.example.ui.theme.AbsentRed
import com.example.ui.theme.HalfDayAmber
import com.example.ui.theme.HolidayGrey
import com.example.ui.theme.PaidLeaveBlue
import com.example.ui.theme.PresentGreen
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.WorkDate
import com.example.util.formatNumberClean
import com.example.util.formatRupees

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AttendanceEditSheet(
    titleLabel: String,
    dateIsoForSingle: String,
    existing: AttendanceEntity?,
    settings: UserSettings,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSave: (AttendanceEntity) -> Unit,
    onClear: () -> Unit,
) {
    val s = AppStrings.of(lang)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val suggestedFullDay = when {
        existing != null && existing.dailyEarning > 0.0 -> existing.dailyEarning
        settings.lastDailyAmount > 0.0 -> settings.lastDailyAmount
        settings.defaultDailyRate > 0.0 -> settings.defaultDailyRate
        else -> 500.0
    }

    var status by remember {
        mutableStateOf(
            existing?.let { AttendanceStatus.fromString(it.status) } ?: AttendanceStatus.PRESENT
        )
    }
    var mode by remember {
        mutableStateOf(
            existing?.let { EarningMode.fromString(it.earningMode) } ?: EarningMode.FIXED
        )
    }

    var fixedOrCustomText by remember {
        val initVal = when {
            existing != null && existing.dailyEarning > 0.0 -> existing.dailyEarning
            existing != null && (AttendanceStatus.fromString(existing.status) == AttendanceStatus.ABSENT) -> suggestedFullDay
            existing != null -> existing.dailyEarning
            else -> suggestedFullDay
        }
        mutableStateOf(formatNumberClean(initVal))
    }
    var hoursOrQtyText by remember {
        val v = existing?.inputPrimary?.takeIf { it > 0 && mode in listOf(EarningMode.HOURLY, EarningMode.PIECE) } ?: 8.0
        mutableStateOf(formatNumberClean(v))
    }
    var rateText by remember {
        val v = existing?.inputRate?.takeIf { it > 0 } ?: 100.0
        mutableStateOf(formatNumberClean(v))
    }

    var optionalLeavePaid by remember {
        mutableStateOf(
            existing != null &&
                (status == AttendanceStatus.PAID_LEAVE || status == AttendanceStatus.WEEKLY_OFF) &&
                existing.dailyEarning > 0.0
        )
    }

    var otEnabled by remember {
        mutableStateOf((existing?.overtimeHours ?: 0.0) > 0.0 || (existing?.overtimeAmount ?: 0.0) > 0.0)
    }
    var otCustomMode by remember { mutableStateOf(existing?.overtimeCustom ?: false) }
    var otHoursText by remember {
        mutableStateOf(formatNumberClean(existing?.overtimeHours?.takeIf { it > 0 } ?: 2.0))
    }
    var otRateText by remember {
        mutableStateOf(formatNumberClean(existing?.overtimeRate?.takeIf { it > 0 } ?: settings.defaultOtRate))
    }
    var otCustomAmtText by remember {
        mutableStateOf(formatNumberClean(existing?.overtimeAmount?.takeIf { it > 0 } ?: 200.0))
    }

    var noteText by remember { mutableStateOf(existing?.note ?: "") }

    val computedDailyEarning: Double = when (status) {
        AttendanceStatus.ABSENT -> 0.0
        AttendanceStatus.PAID_LEAVE, AttendanceStatus.WEEKLY_OFF -> {
            if (optionalLeavePaid) fixedOrCustomText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0 else 0.0
        }
        AttendanceStatus.PRESENT, AttendanceStatus.HALF_DAY -> {
            when (mode) {
                EarningMode.FIXED, EarningMode.CUSTOM ->
                    fixedOrCustomText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                EarningMode.HOURLY, EarningMode.PIECE -> {
                    val qty = hoursOrQtyText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    val r = rateText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                    qty * r
                }
            }
        }
    }

    val computedOtHours: Double = if (otEnabled && status != AttendanceStatus.ABSENT) {
        if (otCustomMode) (otHoursText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        else (otHoursText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
    } else 0.0

    val computedOtPay: Double = if (otEnabled && status != AttendanceStatus.ABSENT) {
        if (otCustomMode) {
            (otCustomAmtText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        } else {
            computedOtHours * (otRateText.toDoubleOrNull() ?: 0.0).coerceAtLeast(0.0)
        }
    } else 0.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = titleLabel,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                )
                if (existing != null) {
                    OutlinedButton(
                        onClick = {
                            onClear()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("clear_attendance_btn"),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AbsentRed),
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = s.clearMark)
                        Spacer(Modifier.width(4.dp))
                        Text(s.clearMark)
                    }
                }
            }

            // 5 Large Status Buttons
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                StatusOptionButton(
                    label = s.present,
                    badge = s.statusShortPresent,
                    color = PresentGreen,
                    selected = status == AttendanceStatus.PRESENT,
                    testTag = "status_present_btn",
                    onClick = {
                        status = AttendanceStatus.PRESENT
                        if ((fixedOrCustomText.toDoubleOrNull() ?: 0.0) <= 0.0) {
                            fixedOrCustomText = formatNumberClean(suggestedFullDay)
                        }
                    },
                )
                StatusOptionButton(
                    label = s.halfDay,
                    badge = s.statusShortHalfDay,
                    color = HalfDayAmber,
                    selected = status == AttendanceStatus.HALF_DAY,
                    testTag = "status_halfday_btn",
                    onClick = {
                        status = AttendanceStatus.HALF_DAY
                        if (existing == null) {
                            fixedOrCustomText = formatNumberClean(suggestedFullDay * 0.5)
                        }
                    },
                )
                StatusOptionButton(
                    label = s.absent,
                    badge = s.statusShortAbsent,
                    color = AbsentRed,
                    selected = status == AttendanceStatus.ABSENT,
                    testTag = "status_absent_btn",
                    onClick = { status = AttendanceStatus.ABSENT },
                )
                StatusOptionButton(
                    label = s.paidLeave,
                    badge = s.statusShortPaidLeave,
                    color = PaidLeaveBlue,
                    selected = status == AttendanceStatus.PAID_LEAVE,
                    testTag = "status_paidleave_btn",
                    onClick = { status = AttendanceStatus.PAID_LEAVE },
                )
                StatusOptionButton(
                    label = s.weeklyOff,
                    badge = s.statusShortWeeklyOff,
                    color = HolidayGrey,
                    selected = status == AttendanceStatus.WEEKLY_OFF,
                    testTag = "status_holiday_btn",
                    onClick = { status = AttendanceStatus.WEEKLY_OFF },
                )
            }

            // Earning Entry for Present / Half Day
            AnimatedVisibility(visible = status == AttendanceStatus.PRESENT || status == AttendanceStatus.HALF_DAY) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = s.aajKiKamai,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            if (status == AttendanceStatus.HALF_DAY) {
                                val fifty = suggestedFullDay * 0.5
                                AssistChip(
                                    onClick = {
                                        mode = EarningMode.FIXED
                                        fixedOrCustomText = formatNumberClean(fifty)
                                    },
                                    label = { Text("${s.suggestHalfDay50}: ${formatRupees(fifty)}") },
                                )
                            }
                        }

                        // 4 Earning Modes
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                EarningMode.FIXED to s.earningModeFixed,
                                EarningMode.HOURLY to s.earningModeHourly,
                                EarningMode.PIECE to s.earningModePiece,
                                EarningMode.CUSTOM to s.earningModeCustom,
                            ).forEach { (m, label) ->
                                FilterChip(
                                    selected = mode == m,
                                    onClick = { mode = m },
                                    label = { Text(label) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                )
                            }
                        }

                        when (mode) {
                            EarningMode.FIXED, EarningMode.CUSTOM -> {
                                OutlinedTextField(
                                    value = fixedOrCustomText,
                                    onValueChange = { fixedOrCustomText = it },
                                    label = { Text(s.dailyAmountLabel) },
                                    prefix = { Text("₹ ") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("daily_earning_input"),
                                )
                            }
                            EarningMode.HOURLY, EarningMode.PIECE -> {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedTextField(
                                        value = hoursOrQtyText,
                                        onValueChange = { hoursOrQtyText = it },
                                        label = {
                                            Text(if (mode == EarningMode.HOURLY) s.hoursLabel else s.quantityLabel)
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = rateText,
                                        onValueChange = { rateText = it },
                                        label = {
                                            Text(if (mode == EarningMode.HOURLY) s.ratePerHourLabel else s.ratePerPieceLabel)
                                        },
                                        prefix = { Text("₹ ") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(s.calculatedEarning, style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = formatRupees(computedDailyEarning),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }

            // Optional Earning for Paid Leave / Holiday
            AnimatedVisibility(visible = status == AttendanceStatus.PAID_LEAVE || status == AttendanceStatus.WEEKLY_OFF) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(s.optionalPaidLeaveAmount, modifier = Modifier.weight(1f))
                            Switch(
                                checked = optionalLeavePaid,
                                onCheckedChange = {
                                    optionalLeavePaid = it
                                    if (it && (fixedOrCustomText.toDoubleOrNull() ?: 0.0) <= 0.0) {
                                        fixedOrCustomText = formatNumberClean(suggestedFullDay)
                                    }
                                },
                            )
                        }
                        if (optionalLeavePaid) {
                            OutlinedTextField(
                                value = fixedOrCustomText,
                                onValueChange = { fixedOrCustomText = it },
                                label = { Text(s.dailyAmountLabel) },
                                prefix = { Text("₹ ") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            // Overtime Section (hidden when Absent)
            AnimatedVisibility(visible = status != AttendanceStatus.ABSENT) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = s.overtimeSection,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Switch(
                                checked = otEnabled,
                                onCheckedChange = { otEnabled = it },
                            )
                        }

                        if (otEnabled) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                FilterChip(
                                    selected = !otCustomMode,
                                    onClick = { otCustomMode = false },
                                    label = { Text(s.useHourlyOt) },
                                )
                                FilterChip(
                                    selected = otCustomMode,
                                    onClick = { otCustomMode = true },
                                    label = { Text(s.useCustomOt) },
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedTextField(
                                    value = otHoursText,
                                    onValueChange = { otHoursText = it },
                                    label = { Text(s.overtimeHoursInput) },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f),
                                )
                                if (!otCustomMode) {
                                    OutlinedTextField(
                                        value = otRateText,
                                        onValueChange = { otRateText = it },
                                        label = { Text(s.overtimeRateInput) },
                                        prefix = { Text("₹ ") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                } else {
                                    OutlinedTextField(
                                        value = otCustomAmtText,
                                        onValueChange = { otCustomAmtText = it },
                                        label = { Text(s.overtimeCustomAmount) },
                                        prefix = { Text("₹ ") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }

                            Text(
                                text = "+${formatNumberClean(computedOtHours)}h = ${formatRupees(computedOtPay)}",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text(s.noteOptional) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp),
                ) {
                    Icon(Icons.Default.Clear, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(s.cancelBtn)
                }
                Button(
                    onClick = {
                        val primary = when (mode) {
                            EarningMode.FIXED, EarningMode.CUSTOM -> computedDailyEarning
                            EarningMode.HOURLY, EarningMode.PIECE -> hoursOrQtyText.toDoubleOrNull() ?: 0.0
                        }
                        val rate = when (mode) {
                            EarningMode.HOURLY, EarningMode.PIECE -> rateText.toDoubleOrNull() ?: 0.0
                            else -> 0.0
                        }
                        onSave(
                            AttendanceEntity(
                                dateIso = dateIsoForSingle.ifBlank { WorkDate.today().toIso() },
                                status = status.name,
                                earningMode = mode.name,
                                dailyEarning = computedDailyEarning,
                                inputPrimary = primary,
                                inputRate = rate,
                                overtimeHours = computedOtHours,
                                overtimeRate = otRateText.toDoubleOrNull() ?: 0.0,
                                overtimeAmount = computedOtPay,
                                overtimeCustom = otCustomMode,
                                note = noteText.trim(),
                            )
                        )
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 52.dp)
                        .testTag("save_attendance_btn"),
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("${s.saveBtn} (${formatRupees(computedDailyEarning + computedOtPay)})")
                }
            }
        }
    }
}

@Composable
private fun StatusOptionButton(
    label: String,
    badge: String,
    color: Color,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) color else color.copy(alpha = 0.12f),
        border = BorderStroke(if (selected) 2.dp else 1.dp, color),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = if (selected) Color.White.copy(alpha = 0.25f) else color,
            ) {
                Text(
                    text = badge,
                    color = Color.White,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
            }
            Text(
                text = label,
                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}
