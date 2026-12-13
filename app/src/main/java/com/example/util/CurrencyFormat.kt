package com.example.util

import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

fun formatRupees(amount: Double, includeSign: Boolean = false): String {
    val formatter = NumberFormat.getNumberInstance(Locale("en", "IN"))
    val rounded = (amount * 100.0).roundToLong() / 100.0
    val absVal = abs(rounded)
    val isWhole = abs(absVal - absVal.roundToLong()) < 0.005
    formatter.maximumFractionDigits = if (isWhole) 0 else 2
    formatter.minimumFractionDigits = 0
    val formatted = formatter.format(if (isWhole) absVal.roundToLong() else absVal)
    return when {
        rounded < -0.005 -> "-₹$formatted"
        includeSign && rounded > 0.005 -> "+₹$formatted"
        else -> "₹$formatted"
    }
}

fun formatCompactRupees(amount: Double): String {
    val rounded = amount.roundToLong()
    return when {
        abs(rounded) >= 100000 -> String.format(Locale.US, "₹%.1fL", rounded / 100000.0)
        abs(rounded) >= 10000 -> String.format(Locale.US, "₹%.1fk", rounded / 1000.0)
        else -> "₹$rounded"
    }
}

fun formatNumberClean(value: Double): String {
    val isWhole = abs(value - value.roundToLong()) < 0.005
    return if (isWhole) value.roundToLong().toString() else String.format(Locale.US, "%.1f", value)
}
