package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AttendanceEntity
import com.example.data.model.AttendanceStatus
import com.example.ui.theme.AbsentContainerDark
import com.example.ui.theme.AbsentContainerLight
import com.example.ui.theme.AbsentRed
import com.example.ui.theme.CoinGold
import com.example.ui.theme.HalfDayAmber
import com.example.ui.theme.HalfDayContainerDark
import com.example.ui.theme.HalfDayContainerLight
import com.example.ui.theme.HolidayContainerDark
import com.example.ui.theme.HolidayContainerLight
import com.example.ui.theme.HolidayGrey
import com.example.ui.theme.PaidLeaveBlue
import com.example.ui.theme.PaidLeaveContainerDark
import com.example.ui.theme.PaidLeaveContainerLight
import com.example.ui.theme.PeriodBracketPalette
import com.example.ui.theme.PresentContainerDark
import com.example.ui.theme.PresentContainerLight
import com.example.ui.theme.PresentGreen
import com.example.ui.theme.TodayBlueRing
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.WorkDate
import com.example.util.formatNumberClean
import kotlin.math.roundToLong

@Composable
fun CalendarMonthCard(
    year: Int,
    month: Int,
    attendanceMap: Map<String, AttendanceEntity>,
    datePeriodIndexMap: Map<String, Int>,
    paymentDatesSet: Set<String>,
    multiSelectMode: Boolean,
    selectedDates: Set<String>,
    lang: AppLanguage,
    isDark: Boolean = isSystemInDarkTheme(),
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToday: () -> Unit,
    onSelectMonthYear: (Int, Int) -> Unit,
    onDateClick: (WorkDate) -> Unit,
    onToggleMultiSelect: () -> Unit,
) {
    val s = AppStrings.of(lang)
    val today = remember { WorkDate.today() }
    var showMonthYearPicker by remember { mutableStateOf(false) }

    val firstOfMonth = WorkDate(year, month, 1)
    val leadingEmpty = firstOfMonth.dayOfWeekSun0()
    val daysInMonth = WorkDate.lengthOfMonth(year, month)

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header: Prev / Month+Year Picker / Next + Today + Multi-select
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = onPrevMonth,
                    modifier = Modifier.testTag("calendar_prev_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Previous month",
                    )
                }

                Surface(
                    onClick = { showMonthYearPicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("month_year_picker_btn"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${WorkDate.monthFullName(month, lang)} $year",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Default.ArrowDropDown, contentDescription = null)
                    }
                }

                IconButton(
                    onClick = onNextMonth,
                    modifier = Modifier.testTag("calendar_next_btn"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Next month",
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilledTonalButton(
                    onClick = onToday,
                    modifier = Modifier
                        .heightIn(min = 44.dp)
                        .testTag("calendar_today_btn"),
                ) {
                    Text(s.todayBtn, fontWeight = FontWeight.SemiBold)
                }

                FilterChip(
                    selected = multiSelectMode,
                    onClick = onToggleMultiSelect,
                    label = {
                        Text(if (multiSelectMode) s.doneSelecting else s.multiSelect)
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    modifier = Modifier.testTag("multi_select_toggle_btn"),
                )
            }

            // Weekday Row (Sun - Sat)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                s.weekdaysSunSat.forEachIndexed { idx, dayName ->
                    Text(
                        text = dayName,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (idx == 0) AbsentRed else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 7-Column Calendar Rows
            val totalCells = leadingEmpty + daysInMonth
            val rows = (totalCells + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0 until rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        for (c in 0 until 7) {
                            val cellIdx = r * 7 + c
                            val dayNum = cellIdx - leadingEmpty + 1
                            if (dayNum < 1 || dayNum > daysInMonth) {
                                Spacer(modifier = Modifier.weight(1f))
                            } else {
                                val date = WorkDate(year, month, dayNum)
                                val iso = date.toIso()
                                CalendarDaySquare(
                                    date = date,
                                    record = attendanceMap[iso],
                                    periodIndex = datePeriodIndexMap[iso],
                                    isPaymentDate = iso in paymentDatesSet,
                                    isToday = date == today,
                                    isSelected = iso in selectedDates,
                                    isDark = isDark,
                                    lang = lang,
                                    onClick = { onDateClick(date) },
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }

            // Compact Color Legend
            CalendarLegend(lang = lang)
        }
    }

    if (showMonthYearPicker) {
        MonthYearPickerDialog(
            currentYear = year,
            currentMonth = month,
            lang = lang,
            onDismiss = { showMonthYearPicker = false },
            onSelect = { y, m ->
                onSelectMonthYear(y, m)
                showMonthYearPicker = false
            },
        )
    }
}

@Composable
private fun CalendarDaySquare(
    date: WorkDate,
    record: AttendanceEntity?,
    periodIndex: Int?,
    isPaymentDate: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    isDark: Boolean,
    lang: AppLanguage,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = AppStrings.of(lang)
    val status = record?.let { AttendanceStatus.fromString(it.status) }

    val (bgColor, badgeColor, badgeText) = when (status) {
        AttendanceStatus.PRESENT -> Triple(
            if (isDark) PresentContainerDark else PresentContainerLight,
            PresentGreen,
            s.statusShortPresent,
        )
        AttendanceStatus.ABSENT -> Triple(
            if (isDark) AbsentContainerDark else AbsentContainerLight,
            AbsentRed,
            s.statusShortAbsent,
        )
        AttendanceStatus.HALF_DAY -> Triple(
            if (isDark) HalfDayContainerDark else HalfDayContainerLight,
            HalfDayAmber,
            s.statusShortHalfDay,
        )
        AttendanceStatus.PAID_LEAVE -> Triple(
            if (isDark) PaidLeaveContainerDark else PaidLeaveContainerLight,
            PaidLeaveBlue,
            s.statusShortPaidLeave,
        )
        AttendanceStatus.WEEKLY_OFF -> Triple(
            if (isDark) HolidayContainerDark else HolidayContainerLight,
            HolidayGrey,
            s.statusShortWeeklyOff,
        )
        null -> Triple(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
            Color.Transparent,
            "",
        )
    }

    val borderStroke = when {
        isSelected -> BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)
        isToday -> BorderStroke(2.5.dp, TodayBlueRing)
        else -> BorderStroke(0.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
    }

    val periodColor = periodIndex?.let {
        PeriodBracketPalette[it % PeriodBracketPalette.size]
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = bgColor,
        border = borderStroke,
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("calendar_day_${date.toIso()}"),
    ) {
        Box(modifier = Modifier.padding(3.dp)) {
            // Day number top-left
            Text(
                text = date.day.toString(),
                fontSize = 12.sp,
                fontWeight = if (isToday) FontWeight.ExtraBold else FontWeight.SemiBold,
                color = if (isToday) TodayBlueRing else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.align(Alignment.TopStart),
            )

            // Circled status badge top-right
            if (badgeText.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(badgeColor)
                        .padding(horizontal = 4.dp, vertical = 1.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeText,
                        color = Color.White,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 10.sp,
                    )
                }
            }

            // Middle: Payment coin icon + OT hours badge
            Row(
                modifier = Modifier.align(Alignment.Center),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (isPaymentDate) {
                    Icon(
                        imageVector = Icons.Default.MonetizationOn,
                        contentDescription = "Payment date",
                        tint = CoinGold,
                        modifier = Modifier.size(13.dp),
                    )
                }
                if (record != null && record.overtimeHours > 0.0) {
                    Text(
                        text = "+${formatNumberClean(record.overtimeHours)}h",
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary,
                        maxLines = 1,
                    )
                }
            }

            // Bottom: Daily Earning ₹ amount + subtle period bracket bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (record != null && (record.dailyEarning + record.overtimeAmount) > 0.0) {
                    val totalDay = (record.dailyEarning + record.overtimeAmount).roundToLong()
                    Text(
                        text = "₹$totalDay",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                    )
                }
                if (periodColor != null) {
                    Spacer(Modifier.height(1.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(periodColor.copy(alpha = 0.65f)),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CalendarLegend(lang: AppLanguage) {
    val s = AppStrings.of(lang)
    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        LegendChip(s.statusShortPresent, s.present, PresentGreen)
        LegendChip(s.statusShortHalfDay, s.halfDay, HalfDayAmber)
        LegendChip(s.statusShortAbsent, s.absent, AbsentRed)
        LegendChip(s.statusShortPaidLeave, s.paidLeave, PaidLeaveBlue)
        LegendChip(s.statusShortWeeklyOff, s.weeklyOff, HolidayGrey)
    }
}

@Composable
private fun LegendChip(code: String, label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(color)
                .padding(horizontal = 5.dp, vertical = 1.dp),
        ) {
            Text(code, color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun MonthYearPickerDialog(
    currentYear: Int,
    currentMonth: Int,
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onSelect: (Int, Int) -> Unit,
) {
    val s = AppStrings.of(lang)
    var pickedYear by remember { mutableIntStateOf(currentYear) }
    val todayYear = remember { WorkDate.today().year }
    val yearRange = remember(todayYear, currentYear) {
        val minY = minOf(todayYear - 3, currentYear - 2, 2022)
        val maxY = maxOf(todayYear + 4, currentYear + 2, 2030)
        (minY..maxY).toList()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.selectMonthYear, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(s.yearLabel, style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { pickedYear-- }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Prev year")
                    }
                    Text(
                        text = pickedYear.toString(),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    IconButton(onClick = { pickedYear++ }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next year")
                    }
                }
                // Quick year chips including current & next year
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    listOf(todayYear - 1, todayYear, todayYear + 1).forEach { y ->
                        FilterChip(
                            selected = pickedYear == y,
                            onClick = { pickedYear = y },
                            label = { Text(y.toString()) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Text(s.monthLabel, style = MaterialTheme.typography.labelLarge)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.height(210.dp),
                ) {
                    items(12) { idx ->
                        val m = idx + 1
                        val selected = m == currentMonth && pickedYear == currentYear
                        Surface(
                            onClick = { onSelect(pickedYear, m) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.heightIn(min = 46.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = WorkDate.monthShortName(m, lang),
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(s.closeBtn) }
        },
    )
}
