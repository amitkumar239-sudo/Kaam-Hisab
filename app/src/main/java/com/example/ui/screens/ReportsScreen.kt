package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AttendanceStatus
import com.example.domain.PayPeriodCalculator
import com.example.domain.PeriodChartPoint
import com.example.export.PaySlipExporter
import com.example.ui.MainUiState
import com.example.ui.components.WorkDatePickerDialog
import com.example.ui.theme.AbsentRed
import com.example.ui.theme.BrandTeal
import com.example.ui.theme.HalfDayAmber
import com.example.ui.theme.MarigoldGold
import com.example.ui.theme.PaidLeaveBlue
import com.example.ui.theme.PresentGreen
import com.example.util.AppStrings
import com.example.util.WorkDate
import com.example.util.formatNumberClean
import com.example.util.formatRupees

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    state: MainUiState,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val lang = state.settings.language
    val s = AppStrings.of(lang)

    var selectedTab by remember { mutableIntStateOf(0) }
    val today = remember { WorkDate.today() }

    // Pay Slip date range state
    var fromDate by remember {
        mutableStateOf(state.snapshot.currentPeriod.startDate ?: WorkDate(today.year, today.month, 1))
    }
    var toDate by remember { mutableStateOf(today) }
    var pickingFrom by remember { mutableStateOf(false) }
    var pickingTo by remember { mutableStateOf(false) }

    val paySlip = remember(fromDate, toDate, state.attendanceList, state.moneyEntries) {
        PayPeriodCalculator.buildPaySlip(fromDate, toDate, state.attendanceList, state.moneyEntries)
    }

    val pdfSaverLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri ->
        if (uri != null) {
            val ok = PaySlipExporter.writePaySlipPdf(context, uri, paySlip, lang)
            if (ok) onShowMessage(s.pdfSavedMsg)
        }
    }

    // Summary state
    var isYearlySummary by remember { mutableStateOf(false) }
    var summaryYear by remember { mutableIntStateOf(today.year) }
    var summaryMonth by remember { mutableIntStateOf(today.month) }

    val monthShorts = remember(lang) { (1..12).map { WorkDate.monthShortName(it, lang) } }
    val summaryStats = remember(isYearlySummary, summaryYear, summaryMonth, state.attendanceList, state.moneyEntries, monthShorts) {
        PayPeriodCalculator.buildSummaryStats(
            year = summaryYear,
            month = if (isYearlySummary) null else summaryMonth,
            attendance = state.attendanceList,
            moneyEntries = state.moneyEntries,
            monthShortNames = monthShorts,
        )
    }
    val leavesUsed = remember(summaryYear, state.attendanceList) {
        PayPeriodCalculator.paidLeavesUsedInYear(summaryYear, state.attendanceList)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text(s.paySlipTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text(s.summaryChartTitle, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
            }

            if (selectedTab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Date Range + Quick Presets
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = { pickingFrom = true },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${s.fromDate}: ${fromDate.formatShort(lang)}", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { pickingTo = true },
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("${s.toDate}: ${toDate.formatShort(lang)}", maxLines = 1)
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    AssistChip(
                                        onClick = {
                                            fromDate = state.snapshot.currentPeriod.startDate ?: WorkDate(today.year, today.month, 1)
                                            toDate = today
                                        },
                                        label = { Text(s.presetCurrentPeriod) },
                                    )
                                    state.snapshot.closedPeriods.firstOrNull()?.let { lastP ->
                                        AssistChip(
                                            onClick = {
                                                fromDate = lastP.startDate
                                                toDate = lastP.endDate
                                            },
                                            label = { Text(s.presetLastPeriod) },
                                        )
                                    }
                                    AssistChip(
                                        onClick = {
                                            fromDate = WorkDate(today.year, today.month, 1)
                                            toDate = WorkDate(today.year, today.month, WorkDate.lengthOfMonth(today.year, today.month))
                                        },
                                        label = { Text(s.presetThisMonth) },
                                    )
                                    AssistChip(
                                        onClick = {
                                            val lm = if (today.month == 1) 12 else today.month - 1
                                            val ly = if (today.month == 1) today.year - 1 else today.year
                                            fromDate = WorkDate(ly, lm, 1)
                                            toDate = WorkDate(ly, lm, WorkDate.lengthOfMonth(ly, lm))
                                        },
                                        label = { Text(s.presetLastMonth) },
                                    )
                                }
                            }
                        }
                    }

                    // Pay Slip Summary Totals
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "${s.paySlipTitle} • ${paySlip.startDate.formatMedium(lang)} → ${paySlip.endDate.formatMedium(lang)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                HorizontalDivider()
                                SlipLine(s.daysWorked, "${formatNumberClean(paySlip.daysWorked)} (${s.overtimeHours}: ${formatNumberClean(paySlip.overtimeHours)}h)")
                                SlipLine(s.avgPerWorkingDay, formatRupees(paySlip.avgEarningPerWorkingDay))
                                SlipLine(s.totalDailyEarnings, formatRupees(paySlip.totalDailyEarnings))
                                SlipLine(s.totalOvertimePay, formatRupees(paySlip.totalOvertimePay))
                                SlipLine(s.totalBonus, formatRupees(paySlip.totalBonus), PresentGreen)
                                SlipLine(s.totalDeductions, "-${formatRupees(paySlip.totalDeductions)}", AbsentRed)
                                HorizontalDivider()
                                SlipLine(s.totalEarnedUniversal, formatRupees(paySlip.totalEarned), bold = true)
                                SlipLine(s.totalAdvances, "-${formatRupees(paySlip.totalAdvances)}", HalfDayAmber)
                                SlipLine(s.totalPaymentsInRange, "-${formatRupees(paySlip.totalPaymentsReceived)}")

                                val dueBg = if (paySlip.netDue >= -0.005) PresentGreen else AbsentRed
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = dueBg.copy(alpha = 0.14f),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = s.netDueLabel,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = dueBg,
                                        )
                                        Text(
                                            text = formatRupees(paySlip.netDue),
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = dueBg,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Export & WhatsApp Share Actions
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Button(
                                    onClick = {
                                        val pdfUri = PaySlipExporter.createCachedPaySlipPdfUri(context, paySlip, lang)
                                        PaySlipExporter.shareToWhatsApp(context, paySlip, lang, pdfUri, "application/pdf")
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PresentGreen, contentColor = Color.White),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .testTag("share_whatsapp_pdf_btn"),
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.shareWhatsApp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                FilledTonalButton(
                                    onClick = {
                                        val imgUri = PaySlipExporter.createCachedPaySlipImageUri(context, paySlip, lang)
                                        PaySlipExporter.shareToWhatsApp(context, paySlip, lang, imgUri, "image/png")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .testTag("share_slip_image_btn"),
                                ) {
                                    Icon(Icons.Default.Image, contentDescription = null)
                                    Spacer(Modifier.width(6.dp))
                                    Text(s.shareSlipImage, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    pdfSaverLauncher.launch("KaamHisab_PaySlip_${paySlip.startDate.toIso()}_${paySlip.endDate.toIso()}.pdf")
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .testTag("download_pdf_btn"),
                            ) {
                                Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(s.downloadPdf, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    // Daily Breakdown List
                    item {
                        Text(
                            text = s.dailyBreakdown,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    if (paySlip.records.isEmpty()) {
                        item {
                            Text(
                                text = s.noDataInRange,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        items(paySlip.records, key = { it.dateIso }) { rec ->
                            val dateStr = WorkDate.parse(rec.dateIso)?.formatMedium(lang) ?: rec.dateIso
                            val st = AttendanceStatus.fromString(rec.status)
                            val stLabel = when (st) {
                                AttendanceStatus.PRESENT -> s.statusShortPresent
                                AttendanceStatus.ABSENT -> s.statusShortAbsent
                                AttendanceStatus.HALF_DAY -> s.statusShortHalfDay
                                AttendanceStatus.PAID_LEAVE -> s.statusShortPaidLeave
                                AttendanceStatus.WEEKLY_OFF -> s.statusShortWeeklyOff
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "$dateStr  •  $stLabel" +
                                                if (rec.overtimeHours > 0) " (+${formatNumberClean(rec.overtimeHours)}h OT)" else "",
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        if (rec.note.isNotBlank()) {
                                            Text(
                                                text = rec.note,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }
                                    Text(
                                        text = formatRupees(rec.dailyEarning + rec.overtimeAmount),
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                    item { Spacer(Modifier.height(16.dp)) }
                }
            } else {
                // Summary & Bar Chart Tab
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            FilterChip(
                                selected = !isYearlySummary,
                                onClick = { isYearlySummary = false },
                                label = { Text(s.monthlyTab) },
                            )
                            FilterChip(
                                selected = isYearlySummary,
                                onClick = { isYearlySummary = true },
                                label = { Text(s.yearlyTab) },
                            )
                            Spacer(Modifier.weight(1f))
                            IconButton(onClick = {
                                if (isYearlySummary) summaryYear--
                                else if (summaryMonth == 1) {
                                    summaryYear--; summaryMonth = 12
                                } else summaryMonth--
                            }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous")
                            }
                            Text(
                                text = if (isYearlySummary) summaryYear.toString()
                                else "${WorkDate.monthShortName(summaryMonth, lang)} $summaryYear",
                                fontWeight = FontWeight.Bold,
                            )
                            IconButton(onClick = {
                                if (isYearlySummary) summaryYear++
                                else if (summaryMonth == 12) {
                                    summaryYear++; summaryMonth = 1
                                } else summaryMonth++
                            }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next")
                            }
                        }
                    }

                    // Financial Summary Card
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    SummaryBox(s.totalEarnedLabel, formatRupees(summaryStats.totalEarned), BrandTeal, Modifier.weight(1f))
                                    SummaryBox(s.totalReceivedLabel, formatRupees(summaryStats.totalReceived), MarigoldGold, Modifier.weight(1f))
                                    SummaryBox(
                                        s.pendingBaaki,
                                        formatRupees(summaryStats.pendingAmount),
                                        if (summaryStats.pendingAmount >= 0) PresentGreen else AbsentRed,
                                        Modifier.weight(1f),
                                    )
                                }
                                SlipLine(s.avgPerWorkingDay, formatRupees(summaryStats.avgPerWorkingDay), bold = true)
                                SlipLine(
                                    "${s.present} / ${s.halfDay} / ${s.absent}",
                                    "${summaryStats.presentDays} / ${summaryStats.halfDays} / ${summaryStats.absentDays}",
                                )
                                SlipLine(
                                    "${s.paidLeave} / ${s.weeklyOff} / ${s.overtimeHours}",
                                    "${summaryStats.paidLeaveDays} / ${summaryStats.holidayDays} / ${formatNumberClean(summaryStats.overtimeHours)}h",
                                )
                            }
                        }
                    }

                    // Bar Chart Card (Earned vs Received)
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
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
                                        text = "${s.totalEarnedLabel} vs ${s.totalReceivedLabel}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        ChartLegendDot(s.totalEarnedLabel, BrandTeal)
                                        ChartLegendDot(s.totalReceivedLabel, MarigoldGold)
                                    }
                                }
                                EarnedVsReceivedBarChart(points = summaryStats.chartPoints)
                            }
                        }
                    }

                    // Paid Leave Balance Tracker
                    item {
                        val quota = state.settings.yearlyPaidLeaveQuota.coerceAtLeast(1)
                        val remaining = (quota - leavesUsed).coerceAtLeast(0)
                        val progress = (leavesUsed.toFloat() / quota.toFloat()).coerceIn(0f, 1f)
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = "${s.leaveBalanceTitle} ($summaryYear)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(s.paidLeavesUsed(leavesUsed, quota), style = MaterialTheme.typography.bodyMedium)
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = PaidLeaveBlue,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp),
                                )
                                Text(
                                    text = s.leavesRemaining(remaining),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = PaidLeaveBlue,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }
                    }

                    item { Spacer(Modifier.height(16.dp)) }
                }
            }
        }
    }

    if (pickingFrom) {
        WorkDatePickerDialog(
            initialDate = fromDate,
            confirmText = s.saveBtn,
            cancelText = s.cancelBtn,
            onDismiss = { pickingFrom = false },
            onConfirm = {
                fromDate = it
                pickingFrom = false
            },
        )
    }
    if (pickingTo) {
        WorkDatePickerDialog(
            initialDate = toDate,
            confirmText = s.saveBtn,
            cancelText = s.cancelBtn,
            onDismiss = { pickingTo = false },
            onConfirm = {
                toDate = it
                pickingTo = false
            },
        )
    }
}

@Composable
private fun SlipLine(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    bold: Boolean = false,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = valueColor,
        )
    }
}

@Composable
private fun SummaryBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.12f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = color, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        }
    }
}

@Composable
private fun ChartLegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, RoundedCornerShape(3.dp))
        )
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun EarnedVsReceivedBarChart(points: List<PeriodChartPoint>) {
    val maxVal = remember(points) {
        points.maxOfOrNull { maxOf(it.earned, it.received) }?.coerceAtLeast(100.0) ?: 100.0
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
        ) {
            if (points.isEmpty()) return@Canvas
            val groupWidth = size.width / points.size
            val barWidth = (groupWidth * 0.30f).coerceIn(6f, 28f)
            val gap = (groupWidth * 0.08f).coerceAtLeast(2f)
            val usableHeight = size.height - 12f

            points.forEachIndexed { idx, pt ->
                val centerX = idx * groupWidth + groupWidth / 2f
                val earnedH = ((pt.earned / maxVal) * usableHeight).toFloat().coerceAtLeast(0f)
                val recvH = ((pt.received / maxVal) * usableHeight).toFloat().coerceAtLeast(0f)

                if (earnedH > 0f) {
                    drawRoundRect(
                        color = BrandTeal,
                        topLeft = Offset(centerX - barWidth - gap / 2f, size.height - earnedH),
                        size = Size(barWidth, earnedH),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                }
                if (recvH > 0f) {
                    drawRoundRect(
                        color = MarigoldGold,
                        topLeft = Offset(centerX + gap / 2f, size.height - recvH),
                        size = Size(barWidth, recvH),
                        cornerRadius = CornerRadius(6f, 6f),
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { pt ->
                Text(
                    text = pt.label,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                )
            }
        }
    }
}
