package com.example

import com.example.data.local.AttendanceEntity
import com.example.data.local.MoneyEntryEntity
import com.example.data.model.AttendanceStatus
import com.example.data.model.EarningMode
import com.example.data.model.MoneyEntryType
import com.example.domain.PayPeriodCalculator
import com.example.util.WorkDate
import org.junit.Assert.assertEquals
import org.junit.Test

class PayPeriodCalculatorTest {

    private fun att(
        dateIso: String,
        status: AttendanceStatus,
        daily: Double,
        otHours: Double = 0.0,
        otPay: Double = 0.0,
    ) = AttendanceEntity(
        dateIso = dateIso,
        status = status.name,
        earningMode = EarningMode.FIXED.name,
        dailyEarning = daily,
        inputPrimary = daily,
        inputRate = 0.0,
        overtimeHours = otHours,
        overtimeRate = 100.0,
        overtimeAmount = otPay,
        overtimeCustom = false,
        note = "",
    )

    private fun money(
        id: Long,
        dateIso: String,
        type: MoneyEntryType,
        amount: Double,
    ) = MoneyEntryEntity(
        id = id,
        dateIso = dateIso,
        type = type.name,
        amount = amount,
        reason = "",
        createdAt = id,
    )

    @Test
    fun workDate_arithmeticAndWeekday() {
        val d = WorkDate(2026, 12, 13) // Sunday
        assertEquals(0, d.dayOfWeekSun0())
        assertEquals(WorkDate(2026, 12, 14), d.plusDays(1))
        assertEquals(WorkDate(2027, 1, 1), WorkDate(2026, 12, 31).plusDays(1))
        assertEquals(7L, d.daysUntil(WorkDate(2026, 12, 20)))
    }

    @Test
    fun irregularPayments_partialCarryForwardAndUniversalFormula() {
        val attendance = listOf(
            att("2026-12-01", AttendanceStatus.PRESENT, 600.0),
            att("2026-12-02", AttendanceStatus.PRESENT, 700.0, otHours = 2.0, otPay = 200.0),
            att("2026-12-03", AttendanceStatus.HALF_DAY, 350.0),
            att("2026-12-04", AttendanceStatus.ABSENT, 0.0),
            // After 1st payment (2026-12-04)
            att("2026-12-05", AttendanceStatus.PRESENT, 800.0),
            att("2026-12-06", AttendanceStatus.PAID_LEAVE, 0.0),
        )
        val moneyEntries = listOf(
            money(1, "2026-12-02", MoneyEntryType.ADVANCE, 300.0),
            money(2, "2026-12-03", MoneyEntryType.BONUS, 150.0),
            money(3, "2026-12-04", MoneyEntryType.DEDUCTION, 100.0),
            // Partial payment on Dec 4: earned = 600+700+200+350+150-100 = 1900; advance = 300 -> due = 1600; paid = 1000 -> carry forward = 600
            money(4, "2026-12-04", MoneyEntryType.PAYMENT, 1000.0),
        )

        val snap = PayPeriodCalculator.calculate(attendance, moneyEntries, today = WorkDate(2026, 12, 10))

        assertEquals(1, snap.closedPeriods.size)
        val p1 = snap.closedPeriods.first()
        assertEquals(1900.0, p1.periodEarned, 0.01)
        assertEquals(300.0, p1.periodAdvances, 0.01)
        assertEquals(1600.0, p1.netDueBeforePayment, 0.01)
        assertEquals(600.0, p1.balanceAfterPayment, 0.01)

        // Current period starts Dec 5
        assertEquals(WorkDate(2026, 12, 5), snap.currentPeriod.startDate)
        assertEquals(2.0, snap.currentPeriod.daysWorked, 0.01) // Present + Paid Leave
        assertEquals(800.0, snap.currentPeriod.totalEarnedInPeriod, 0.01)
        assertEquals(600.0, snap.currentPeriod.carriedForwardBalance, 0.01)
        assertEquals(1400.0, snap.currentPeriod.pendingAmount, 0.01)
        assertEquals(6, snap.currentPeriod.daysSinceLastPayment)
        assertEquals(snap.allTimePending, snap.currentPeriod.pendingAmount, 0.01)
    }

    @Test
    fun paySlip_averageAndTotalsMatchUniversalFormula() {
        val attendance = listOf(
            att("2026-12-01", AttendanceStatus.PRESENT, 600.0),
            att("2026-12-02", AttendanceStatus.HALF_DAY, 300.0),
            att("2026-12-03", AttendanceStatus.ABSENT, 0.0),
        )
        val moneyEntries = listOf(
            money(1, "2026-12-02", MoneyEntryType.BONUS, 100.0),
            money(2, "2026-12-03", MoneyEntryType.DEDUCTION, 50.0),
            money(3, "2026-12-03", MoneyEntryType.ADVANCE, 200.0),
        )

        val slip = PayPeriodCalculator.buildPaySlip(
            startDate = WorkDate(2026, 12, 1),
            endDate = WorkDate(2026, 12, 3),
            attendance = attendance,
            moneyEntries = moneyEntries,
        )

        assertEquals(1.5, slip.daysWorked, 0.01)
        assertEquals(950.0, slip.totalEarned, 0.01) // 600 + 300 + 100 - 50
        assertEquals(750.0, slip.netDue, 0.01) // 950 - 200
        assertEquals(600.0, slip.avgEarningPerWorkingDay, 0.01) // (600 + 300) / 1.5
    }
}
