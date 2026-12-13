package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.AttendanceEntity
import com.example.data.model.MoneyEntryType
import com.example.ui.MainUiState
import com.example.ui.components.AttendanceEditSheet
import com.example.ui.components.CalendarMonthCard
import com.example.ui.components.MoneyEntrySheet
import com.example.ui.theme.AbsentContainerLight
import com.example.ui.theme.AbsentRed
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.BrandTealDark
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.PresentContainerLight
import com.example.ui.theme.PresentGreen
import com.example.util.AppStrings
import com.example.util.WorkDate
import com.example.util.formatNumberClean
import com.example.util.formatRupees

@Composable
fun CalendarHomeScreen(
    state: MainUiState,
    isDark: Boolean,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToday: () -> Unit,
    onSelectMonthYear: (Int, Int) -> Unit,
    onToggleMultiSelect: () -> Unit,
    onToggleDateSelection: (String) -> Unit,
    onQuickTodayPresent: () -> Unit,
    onQuickTodayAbsent: () -> Unit,
    onSaveSingleAttendance: (AttendanceEntity) -> Unit,
    onClearSingleAttendance: (String) -> Unit,
    onSaveBatchAttendance: (Set<String>, AttendanceEntity) -> Unit,
    onClearBatchAttendance: (Set<String>) -> Unit,
    onSaveMoneyEntry: (id: Long, dateIso: String, type: MoneyEntryType, amount: Double, reason: String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val lang = state.settings.language
    val s = AppStrings.of(lang)
    val period = state.snapshot.currentPeriod

    var editingSingleDate by remember { mutableStateOf<WorkDate?>(null) }
    var editingBatchOpen by remember { mutableStateOf(false) }
    var moneySheetType by remember { mutableStateOf<Pair<MoneyEntryType, Boolean>?>(null) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Reminder Banner: "Last payment X days ago, pending ₹Y"
            item {
                val pendingStr = formatRupees(period.pendingAmount)
                val reminderMsg = if (period.daysSinceLastPayment != null) {
                    s.lastPaymentDaysAgo(period.daysSinceLastPayment, pendingStr)
                } else {
                    s.noPaymentsYet(pendingStr)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = reminderMsg,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // Current Period Hero Card
            item {
                val startText = period.startDate?.let { "${s.sinceDate} ${it.formatMedium(lang)}" } ?: s.allRecords
                val isPositiveOrZero = period.pendingAmount >= -0.005
                val pendingBadgeBg = if (isPositiveOrZero) PresentContainerLight else AbsentContainerLight
                val pendingBadgeText = if (isPositiveOrZero) PresentGreen else AbsentRed

                Card(
                    shape = RoundedCornerShape(22.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(
                                    listOf(BrandTeal, BrandTealDark)
                                )
                            )
                            .padding(16.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(
                                        text = s.currentPeriod,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        text = startText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.85f),
                                    )
                                }

                                // Pending / Baaki Pill
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = pendingBadgeBg,
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        horizontalAlignment = Alignment.End,
                                    ) {
                                        Text(
                                            text = if (isPositiveOrZero) s.pendingBaaki else s.overpaidLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = pendingBadgeText,
                                            fontWeight = FontWeight.Bold,
                                        )
                                        Text(
                                            text = formatRupees(period.pendingAmount),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = pendingBadgeText,
                                            fontWeight = FontWeight.ExtraBold,
                                        )
                                    }
                                }
                            }

                            // 4 Key Period Stats
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                PeriodStatChip(
                                    label = s.daysWorked,
                                    value = formatNumberClean(period.daysWorked),
                                    modifier = Modifier.weight(1f),
                                )
                                PeriodStatChip(
                                    label = s.overtimeHours,
                                    value = "${formatNumberClean(period.overtimeHours)}h",
                                    modifier = Modifier.weight(1f),
                                )
                                PeriodStatChip(
                                    label = s.absentDays,
                                    value = period.absentDays.toString(),
                                    modifier = Modifier.weight(1f),
                                )
                                PeriodStatChip(
                                    label = s.earnedSoFar,
                                    value = formatRupees(period.totalEarnedInPeriod),
                                    modifier = Modifier.weight(1.25f),
                                )
                            }

                            if (period.advancesInPeriod > 0.0 || kotlin.math.abs(period.carriedForwardBalance) > 0.01) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    if (period.advancesInPeriod > 0.0) {
                                        Text(
                                            text = "${s.advancesLabel}: -${formatRupees(period.advancesInPeriod)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xFFFDE68A),
                                        )
                                    }
                                    if (kotlin.math.abs(period.carriedForwardBalance) > 0.01) {
                                        Text(
                                            text = "${s.carriedForward}: ${formatRupees(period.carriedForwardBalance, includeSign = true)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White.copy(alpha = 0.9f),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // One-Tap Today Buttons ("Aaj Present" / "Aaj Absent")
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = {
                            onQuickTodayPresent()
                            onShowMessage(s.markedTodayPresent)
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PresentGreen,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .testTag("aaj_present_btn"),
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = s.aajPresent,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            onQuickTodayAbsent()
                            onShowMessage(s.markedTodayAbsent)
                        },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = AbsentRed),
                        border = BorderStroke(1.5.dp, AbsentRed),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 54.dp)
                            .testTag("aaj_absent_btn"),
                    ) {
                        Icon(Icons.Default.Close, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = s.aajAbsent,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Quick Irregular Payment & Advance/Bonus Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { moneySheetType = MoneyEntryType.PAYMENT to false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MarigoldGold,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1.1f)
                            .heightIn(min = 52.dp)
                            .testTag("payment_received_btn"),
                    ) {
                        Icon(Icons.Default.Payments, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = s.paymentReceivedBtn,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    FilledTonalButton(
                        onClick = { moneySheetType = MoneyEntryType.ADVANCE to true },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .testTag("add_advance_bonus_btn"),
                    ) {
                        Icon(Icons.Default.AddCard, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = s.addMoneyBtn,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Multi-select action bar
            item {
                AnimatedVisibility(visible = state.multiSelectMode) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = s.selectedDatesCount(state.selectedDates.size),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Button(
                                onClick = { editingBatchOpen = true },
                                enabled = state.selectedDates.isNotEmpty(),
                                modifier = Modifier.testTag("apply_batch_btn"),
                            ) {
                                Icon(Icons.Default.DoneAll, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(s.applyToSelected)
                            }
                        }
                    }
                }
            }

            // Real Calendar Month Grid
            item {
                CalendarMonthCard(
                    year = state.calendarYear,
                    month = state.calendarMonth,
                    attendanceMap = state.attendanceMap,
                    datePeriodIndexMap = state.snapshot.datePeriodIndexMap,
                    paymentDatesSet = state.snapshot.paymentDatesSet,
                    multiSelectMode = state.multiSelectMode,
                    selectedDates = state.selectedDates,
                    lang = lang,
                    isDark = isDark,
                    onPrevMonth = onPrevMonth,
                    onNextMonth = onNextMonth,
                    onToday = onToday,
                    onSelectMonthYear = onSelectMonthYear,
                    onDateClick = { date ->
                        if (state.multiSelectMode) {
                            onToggleDateSelection(date.toIso())
                        } else {
                            editingSingleDate = date
                        }
                    },
                    onToggleMultiSelect = onToggleMultiSelect,
                )
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    // Single Date Attendance & Earning Bottom Sheet
    editingSingleDate?.let { date ->
        val iso = date.toIso()
        AttendanceEditSheet(
            titleLabel = date.formatMedium(lang),
            dateIsoForSingle = iso,
            existing = state.attendanceMap[iso],
            settings = state.settings,
            lang = lang,
            onDismiss = { editingSingleDate = null },
            onSave = onSaveSingleAttendance,
            onClear = { onClearSingleAttendance(iso) },
        )
    }

    // Multi-Select Batch Attendance Bottom Sheet
    if (editingBatchOpen && state.selectedDates.isNotEmpty()) {
        AttendanceEditSheet(
            titleLabel = s.selectedDatesCount(state.selectedDates.size),
            dateIsoForSingle = state.selectedDates.first(),
            existing = null,
            settings = state.settings,
            lang = lang,
            onDismiss = { editingBatchOpen = false },
            onSave = { template -> onSaveBatchAttendance(state.selectedDates, template) },
            onClear = { onClearBatchAttendance(state.selectedDates) },
        )
    }

    // Quick Payment / Advance / Bonus / Deduction Sheet
    moneySheetType?.let { (initialType, allowSwitch) ->
        MoneyEntrySheet(
            initialType = initialType,
            allowTypeSwitch = allowSwitch,
            existing = null,
            suggestedAmount = if (initialType == MoneyEntryType.PAYMENT && period.pendingAmount > 0) period.pendingAmount else null,
            lang = lang,
            onDismiss = { moneySheetType = null },
            onSave = onSaveMoneyEntry,
        )
    }
}

@Composable
private fun PeriodStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White.copy(alpha = 0.14f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
