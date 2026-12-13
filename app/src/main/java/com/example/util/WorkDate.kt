package com.example.util

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale

/**
 * Lightweight, API-24-compatible calendar date value (YYYY-MM-DD).
 * Avoids java.time API level restrictions while keeping date math clean and testable.
 */
data class WorkDate(
    val year: Int,
    val month: Int, // 1..12
    val day: Int,   // 1..31
) : Comparable<WorkDate> {

    val epochDays: Long
        get() = toEpochDay(year, month, day)

    override fun compareTo(other: WorkDate): Int {
        if (year != other.year) return year.compareTo(other.year)
        if (month != other.month) return month.compareTo(other.month)
        return day.compareTo(other.day)
    }

    fun toIso(): String = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)

    fun plusDays(days: Int): WorkDate {
        val cal = GregorianCalendar(year, month - 1, day)
        cal.add(Calendar.DAY_OF_MONTH, days)
        return WorkDate(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    fun minusDays(days: Int): WorkDate = plusDays(-days)

    /** 0 = Sunday, 1 = Monday, ..., 6 = Saturday */
    fun dayOfWeekSun0(): Int {
        val cal = GregorianCalendar(year, month - 1, day)
        return cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
    }

    fun daysUntil(other: WorkDate): Long = other.epochDays - this.epochDays

    fun formatShort(lang: AppLanguage): String {
        val m = monthShortName(month, lang)
        return "$day $m"
    }

    fun formatMedium(lang: AppLanguage): String {
        val m = monthShortName(month, lang)
        return "$day $m $year"
    }

    companion object {
        fun today(): WorkDate {
            val cal = Calendar.getInstance()
            return WorkDate(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH) + 1,
                cal.get(Calendar.DAY_OF_MONTH),
            )
        }

        fun parse(iso: String): WorkDate? {
            val parts = iso.trim().split("-")
            if (parts.size != 3) return null
            val y = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            val d = parts[2].toIntOrNull() ?: return null
            if (m !in 1..12 || d !in 1..lengthOfMonth(y, m)) return null
            return WorkDate(y, m, d)
        }

        fun lengthOfMonth(year: Int, month: Int): Int {
            val cal = GregorianCalendar(year, month - 1, 1)
            return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        }

        fun monthShortName(month: Int, lang: AppLanguage): String {
            val en = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
            val hi = listOf("जन", "फर", "मार्च", "अप्रै", "मई", "जून", "जुला", "अग", "सित", "अक्टू", "नव", "दिस")
            val idx = (month - 1).coerceIn(0, 11)
            return if (lang == AppLanguage.HI) hi[idx] else en[idx]
        }

        fun monthFullName(month: Int, lang: AppLanguage): String {
            val en = listOf(
                "January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"
            )
            val hi = listOf(
                "जनवरी", "फरवरी", "मार्च", "अप्रैल", "मई", "जून",
                "जुलाई", "अगस्त", "सितंबर", "अक्टूबर", "नवंबर", "दिसंबर"
            )
            val idx = (month - 1).coerceIn(0, 11)
            return if (lang == AppLanguage.HI) hi[idx] else en[idx]
        }

        private fun toEpochDay(y: Int, m: Int, d: Int): Long {
            // Howard Hinnant civil-from/to-days algorithm (UTC-independent pure calendar day count)
            val yy = if (m <= 2) y - 1 else y
            val era = (if (yy >= 0) yy else yy - 399) / 400
            val yoe = yy - era * 400
            val mm = if (m > 2) m - 3 else m + 9
            val doy = (153 * mm + 2) / 5 + d - 1
            val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
            return era * 146097L + doe - 719468L
        }
    }
}
