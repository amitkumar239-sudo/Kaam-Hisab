package com.example.domain

import com.example.data.local.AttendanceEntity
import com.example.data.local.MoneyEntryEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.MoneyEntryType
import com.example.util.WorkDate

data class ClosedPayPeriod(
    val periodIndex: Int,
    val paymentEntry: MoneyEntryEntity,
    val startDate: WorkDate,
    val endDate: WorkDate,
    val daysWorked: Double,
    val overtimeHours: Double,
    val openingBalance: Double,
    val periodEarned: Double,
    val periodAdvances: Double,
    val netDueBeforePayment: Double,
    val balanceAfterPayment: Double,
)

data class CurrentPeriodSummary(
    val startDate: WorkDate?,
    val daysWorked: Double,
    val presentDays: Int,
    val halfDays: Int,
    val paidLeaveDays: Int,
    val absentDays: Int,
    val holidayDays: Int,
    val overtimeHours: Double,
    val dailyEarnings: Double,
    val overtimePay: Double,
    val bonuses: Double,
    val deductions: Double,
    val totalEarnedInPeriod: Double,
    val advancesInPeriod: Double,
    val carriedForwardBalance: Double,
    val pendingAmount: Double,
    val lastPaymentDate: WorkDate?,
    val daysSinceLastPayment: Int?,
)

data class PaySlipData(
    val startDate: WorkDate,
    val endDate: WorkDate,
    val records: List<AttendanceEntity>,
    val bonuses: List<MoneyEntryEntity>,
    val deductions: List<MoneyEntryEntity>,
    val advances: List<MoneyEntryEntity>,
    val payments: List<MoneyEntryEntity>,
    val daysWorked: Double,
    val presentDays: Int,
    val halfDays: Int,
    val paidLeaveDays: Int,
    val absentDays: Int,
    val holidayDays: Int,
    val overtimeHours: Double,
    val totalDailyEarnings: Double,
    val totalOvertimePay: Double,
    val totalBonus: Double,
    val totalDeductions: Double,
    val totalEarned: Double,
    val totalAdvances: Double,
    val totalPaymentsReceived: Double,
    val netDue: Double,
    val avgEarningPerWorkingDay: Double,
)

data class PeriodChartPoint(
    val label: String,
    val earned: Double,
    val received: Double,
)

data class SummaryStats(
    val presentDays: Int,
    val absentDays: Int,
    val halfDays: Int,
    val paidLeaveDays: Int,
    val holidayDays: Int,
    val daysWorked: Double,
    val overtimeHours: Double,
    val totalEarned: Double,
    val totalReceived: Double,
    val totalAdvances: Double,
    val pendingAmount: Double,
    val avgPerWorkingDay: Double,
    val chartPoints: List<PeriodChartPoint>,
)

data class LedgerSnapshot(
    val currentPeriod: CurrentPeriodSummary,
    val closedPeriods: List<ClosedPayPeriod>,
    val datePeriodIndexMap: Map<String, Int>,
    val paymentDatesSet: Set<String>,
    val allTimeEarned: Double,
    val allTimeAdvances: Double,
    val allTimePayments: Double,
    val allTimePending: Double,
)

object PayPeriodCalculator {

    fun calculate(
        attendance: List<AttendanceEntity>,
        moneyEntries: List<MoneyEntryEntity>,
        today: WorkDate = WorkDate.today(),
    ): LedgerSnapshot {
        val parsedAttendance = attendance.mapNotNull { rec ->
            WorkDate.parse(rec.dateIso)?.let { date -> date to rec }
        }.sortedBy { it.first }

        val parsedMoney = moneyEntries.mapNotNull { entry ->
            WorkDate.parse(entry.dateIso)?.let { date -> date to entry }
        }.sortedWith(compareBy({ it.first }, { it.second.createdAt }, { it.second.id }))

        val payments = parsedMoney.filter { MoneyEntryType.fromString(it.second.type) == MoneyEntryType.PAYMENT }
        val advances = parsedMoney.filter { MoneyEntryType.fromString(it.second.type) == MoneyEntryType.ADVANCE }
        val bonuses = parsedMoney.filter { MoneyEntryType.fromString(it.second.type) == MoneyEntryType.BONUS }
        val deductions = parsedMoney.filter { MoneyEntryType.fromString(it.second.type) == MoneyEntryType.DEDUCTION }

        val earliestDate: WorkDate? = listOfNotNull(
            parsedAttendance.firstOrNull()?.first,
            parsedMoney.firstOrNull()?.first,
        ).minOrNull()

        val closedPeriods = mutableListOf<ClosedPayPeriod>()
        val datePeriodIndexMap = mutableMapOf<String, Int>()
        var countedUpToDate: WorkDate? = null
        var runningBalance = 0.0

        payments.forEachIndexed { idx, (payDate, payEntry) ->
            val startDate = if (idx == 0) {
                listOfNotNull(earliestDate, payDate).minOrNull() ?: payDate
            } else {
                val prevDate = payments[idx - 1].first
                if (payDate > prevDate) prevDate.plusDays(1) else payDate
            }

            // Include only entries strictly after countedUpToDate and <= payDate (no double-counting on same-day multiple payments)
            val inPeriodAtt = parsedAttendance.filter { (d, _) ->
                d <= payDate && (countedUpToDate == null || d > countedUpToDate!!)
            }
            val inPeriodBonuses = bonuses.filter { (d, _) ->
                d <= payDate && (countedUpToDate == null || d > countedUpToDate!!)
            }
            val inPeriodDeductions = deductions.filter { (d, _) ->
                d <= payDate && (countedUpToDate == null || d > countedUpToDate!!)
            }
            val inPeriodAdvances = advances.filter { (d, _) ->
                d <= payDate && (countedUpToDate == null || d > countedUpToDate!!)
            }

            val periodDailyAndOt = inPeriodAtt.sumOf { it.second.dailyEarning + it.second.overtimeAmount }
            val periodBonus = inPeriodBonuses.sumOf { it.second.amount }
            val periodDeduction = inPeriodDeductions.sumOf { it.second.amount }
            val periodEarned = periodDailyAndOt + periodBonus - periodDeduction
            val periodAdv = inPeriodAdvances.sumOf { it.second.amount }

            val opening = runningBalance
            val netBeforePay = opening + periodEarned - periodAdv
            val balanceAfter = netBeforePay - payEntry.amount
            runningBalance = balanceAfter

            var worked = 0.0
            var otHours = 0.0
            inPeriodAtt.forEach { (_, rec) ->
                when (AttendanceStatus.fromString(rec.status)) {
                    AttendanceStatus.PRESENT -> worked += 1.0
                    AttendanceStatus.HALF_DAY -> worked += 0.5
                    AttendanceStatus.PAID_LEAVE -> worked += 1.0
                    else -> Unit
                }
                otHours += rec.overtimeHours
            }

            // Assign visual calendar period index to each date in [startDate..payDate]
            var cursor = startDate
            while (cursor <= payDate) {
                datePeriodIndexMap[cursor.toIso()] = idx
                cursor = cursor.plusDays(1)
            }

            countedUpToDate = payDate
            closedPeriods.add(
                ClosedPayPeriod(
                    periodIndex = idx,
                    paymentEntry = payEntry,
                    startDate = startDate,
                    endDate = payDate,
                    daysWorked = worked,
                    overtimeHours = otHours,
                    openingBalance = opening,
                    periodEarned = periodEarned,
                    periodAdvances = periodAdv,
                    netDueBeforePayment = netBeforePay,
                    balanceAfterPayment = balanceAfter,
                )
            )
        }

        // Open / Current Period: strictly after last payment date (or all records if no payments)
        val openPeriodAtt = parsedAttendance.filter { (d, _) ->
            countedUpToDate == null || d > countedUpToDate!!
        }
        val openPeriodBonuses = bonuses.filter { (d, _) ->
            countedUpToDate == null || d > countedUpToDate!!
        }
        val openPeriodDeductions = deductions.filter { (d, _) ->
            countedUpToDate == null || d > countedUpToDate!!
        }
        val openPeriodAdvances = advances.filter { (d, _) ->
            countedUpToDate == null || d > countedUpToDate!!
        }

        val lastPayDate = payments.lastOrNull()?.first
        val currentStartDate: WorkDate? = when {
            lastPayDate != null -> lastPayDate.plusDays(1)
            else -> earliestDate
        }

        // Paint open period dates onto calendar map up to max(today, latest entry)
        val latestOpenDate = listOfNotNull(
            openPeriodAtt.lastOrNull()?.first,
            openPeriodAdvances.lastOrNull()?.first,
            openPeriodBonuses.lastOrNull()?.first,
            openPeriodDeductions.lastOrNull()?.first,
            today,
        ).maxOrNull()
        if (currentStartDate != null && latestOpenDate != null) {
            val openEnd: WorkDate = latestOpenDate
            var c: WorkDate = currentStartDate
            if (c <= openEnd) {
                val openIdx = closedPeriods.size
                while (c <= openEnd) {
                    datePeriodIndexMap[c.toIso()] = openIdx
                    c = c.plusDays(1)
                }
            }
        }

        var presentCount = 0
        var halfDayCount = 0
        var paidLeaveCount = 0
        var absentCount = 0
        var holidayCount = 0
        var openDaysWorked = 0.0
        var openOtHours = 0.0
        var openDailyEarnings = 0.0
        var openOtPay = 0.0

        openPeriodAtt.forEach { (_, rec) ->
            when (AttendanceStatus.fromString(rec.status)) {
                AttendanceStatus.PRESENT -> {
                    presentCount++
                    openDaysWorked += 1.0
                }
                AttendanceStatus.HALF_DAY -> {
                    halfDayCount++
                    openDaysWorked += 0.5
                }
                AttendanceStatus.PAID_LEAVE -> {
                    paidLeaveCount++
                    openDaysWorked += 1.0
                }
                AttendanceStatus.ABSENT -> absentCount++
                AttendanceStatus.WEEKLY_OFF -> holidayCount++
            }
            openOtHours += rec.overtimeHours
            openDailyEarnings += rec.dailyEarning
            openOtPay += rec.overtimeAmount
        }

        val openBonuses = openPeriodBonuses.sumOf { it.second.amount }
        val openDeductions = openPeriodDeductions.sumOf { it.second.amount }
        val openEarned = openDailyEarnings + openOtPay + openBonuses - openDeductions
        val openAdvances = openPeriodAdvances.sumOf { it.second.amount }
        val pending = runningBalance + openEarned - openAdvances

        val daysSinceLastPay = lastPayDate?.let { it.daysUntil(today).toInt().coerceAtLeast(0) }

        val allDailyPlusOt = parsedAttendance.sumOf { it.second.dailyEarning + it.second.overtimeAmount }
        val allBonuses = bonuses.sumOf { it.second.amount }
        val allDeductions = deductions.sumOf { it.second.amount }
        val allEarned = allDailyPlusOt + allBonuses - allDeductions
        val allAdvances = advances.sumOf { it.second.amount }
        val allPayments = payments.sumOf { it.second.amount }
        val allPending = allEarned - allAdvances - allPayments

        return LedgerSnapshot(
            currentPeriod = CurrentPeriodSummary(
                startDate = currentStartDate,
                daysWorked = openDaysWorked,
                presentDays = presentCount,
                halfDays = halfDayCount,
                paidLeaveDays = paidLeaveCount,
                absentDays = absentCount,
                holidayDays = holidayCount,
                overtimeHours = openOtHours,
                dailyEarnings = openDailyEarnings,
                overtimePay = openOtPay,
                bonuses = openBonuses,
                deductions = openDeductions,
                totalEarnedInPeriod = openEarned,
                advancesInPeriod = openAdvances,
                carriedForwardBalance = runningBalance,
                pendingAmount = pending,
                lastPaymentDate = lastPayDate,
                daysSinceLastPayment = daysSinceLastPay,
            ),
            closedPeriods = closedPeriods.sortedByDescending { it.endDate },
            datePeriodIndexMap = datePeriodIndexMap,
            paymentDatesSet = payments.map { it.first.toIso() }.toSet(),
            allTimeEarned = allEarned,
            allTimeAdvances = allAdvances,
            allTimePayments = allPayments,
            allTimePending = allPending,
        )
    }

    fun buildPaySlip(
        startDate: WorkDate,
        endDate: WorkDate,
        attendance: List<AttendanceEntity>,
        moneyEntries: List<MoneyEntryEntity>,
    ): PaySlipData {
        val (from, to) = if (startDate <= endDate) startDate to endDate else endDate to startDate

        val attInRange = attendance.filter { rec ->
            val d = WorkDate.parse(rec.dateIso)
            d != null && d in from..to
        }.sortedBy { it.dateIso }

        val moneyInRange = moneyEntries.filter { entry ->
            val d = WorkDate.parse(entry.dateIso)
            d != null && d in from..to
        }.sortedBy { it.dateIso }

        val bonuses = moneyInRange.filter { MoneyEntryType.fromString(it.type) == MoneyEntryType.BONUS }
        val deductions = moneyInRange.filter { MoneyEntryType.fromString(it.type) == MoneyEntryType.DEDUCTION }
        val advances = moneyInRange.filter { MoneyEntryType.fromString(it.type) == MoneyEntryType.ADVANCE }
        val payments = moneyInRange.filter { MoneyEntryType.fromString(it.type) == MoneyEntryType.PAYMENT }

        var present = 0
        var half = 0
        var paidLeave = 0
        var absent = 0
        var holiday = 0
        var workedDays = 0.0
        var workingDaysForAvg = 0.0
        var otHours = 0.0
        var dailySum = 0.0
        var otPaySum = 0.0

        attInRange.forEach { rec ->
            when (AttendanceStatus.fromString(rec.status)) {
                AttendanceStatus.PRESENT -> {
                    present++
                    workedDays += 1.0
                    workingDaysForAvg += 1.0
                }
                AttendanceStatus.HALF_DAY -> {
                    half++
                    workedDays += 0.5
                    workingDaysForAvg += 0.5
                }
                AttendanceStatus.PAID_LEAVE -> {
                    paidLeave++
                    workedDays += 1.0
                }
                AttendanceStatus.ABSENT -> absent++
                AttendanceStatus.WEEKLY_OFF -> holiday++
            }
            otHours += rec.overtimeHours
            dailySum += rec.dailyEarning
            otPaySum += rec.overtimeAmount
        }

        val bonusSum = bonuses.sumOf { it.amount }
        val deductionSum = deductions.sumOf { it.amount }
        val totalEarned = dailySum + otPaySum + bonusSum - deductionSum
        val advanceSum = advances.sumOf { it.amount }
        val paymentSum = payments.sumOf { it.amount }
        val netDue = totalEarned - advanceSum - paymentSum
        val avg = if (workingDaysForAvg > 0.0) (dailySum + otPaySum) / workingDaysForAvg else 0.0

        return PaySlipData(
            startDate = from,
            endDate = to,
            records = attInRange,
            bonuses = bonuses,
            deductions = deductions,
            advances = advances,
            payments = payments,
            daysWorked = workedDays,
            presentDays = present,
            halfDays = half,
            paidLeaveDays = paidLeave,
            absentDays = absent,
            holidayDays = holiday,
            overtimeHours = otHours,
            totalDailyEarnings = dailySum,
            totalOvertimePay = otPaySum,
            totalBonus = bonusSum,
            totalDeductions = deductionSum,
            totalEarned = totalEarned,
            totalAdvances = advanceSum,
            totalPaymentsReceived = paymentSum,
            netDue = netDue,
            avgEarningPerWorkingDay = avg,
        )
    }

    fun buildSummaryStats(
        year: Int,
        month: Int?, // null => full year summary; 1..12 => single month summary
        attendance: List<AttendanceEntity>,
        moneyEntries: List<MoneyEntryEntity>,
        monthShortNames: List<String>,
    ): SummaryStats {
        val start = if (month == null) WorkDate(year, 1, 1) else WorkDate(year, month, 1)
        val end = if (month == null) {
            WorkDate(year, 12, 31)
        } else {
            WorkDate(year, month, WorkDate.lengthOfMonth(year, month))
        }
        val slip = buildPaySlip(start, end, attendance, moneyEntries)

        val chartPoints = if (month == null) {
            // 12 monthly bars
            (1..12).map { m ->
                val mStart = WorkDate(year, m, 1)
                val mEnd = WorkDate(year, m, WorkDate.lengthOfMonth(year, m))
                val mSlip = buildPaySlip(mStart, mEnd, attendance, moneyEntries)
                PeriodChartPoint(
                    label = monthShortNames.getOrElse(m - 1) { m.toString() },
                    earned = mSlip.totalEarned,
                    received = mSlip.totalPaymentsReceived,
                )
            }
        } else {
            // 4-5 weekly buckets within the selected month
            val lastDay = WorkDate.lengthOfMonth(year, month)
            val ranges = listOf(1..7, 8..14, 15..21, 22..lastDay)
            ranges.mapIndexed { i, r ->
                val wStart = WorkDate(year, month, r.first)
                val wEnd = WorkDate(year, month, r.last)
                val wSlip = buildPaySlip(wStart, wEnd, attendance, moneyEntries)
                PeriodChartPoint(
                    label = "W${i + 1}",
                    earned = wSlip.totalEarned,
                    received = wSlip.totalPaymentsReceived,
                )
            }
        }

        return SummaryStats(
            presentDays = slip.presentDays,
            absentDays = slip.absentDays,
            halfDays = slip.halfDays,
            paidLeaveDays = slip.paidLeaveDays,
            holidayDays = slip.holidayDays,
            daysWorked = slip.daysWorked,
            overtimeHours = slip.overtimeHours,
            totalEarned = slip.totalEarned,
            totalReceived = slip.totalPaymentsReceived,
            totalAdvances = slip.totalAdvances,
            pendingAmount = slip.netDue,
            avgPerWorkingDay = slip.avgEarningPerWorkingDay,
            chartPoints = chartPoints,
        )
    }

    fun paidLeavesUsedInYear(year: Int, attendance: List<AttendanceEntity>): Int {
        return attendance.count { rec ->
            val d = WorkDate.parse(rec.dateIso)
            d != null && d.year == year && AttendanceStatus.fromString(rec.status) == AttendanceStatus.PAID_LEAVE
        }
    }
}
