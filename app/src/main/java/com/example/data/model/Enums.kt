package com.example.data.model

enum class AttendanceStatus {
    PRESENT,
    ABSENT,
    HALF_DAY,
    PAID_LEAVE,
    WEEKLY_OFF;

    companion object {
        fun fromString(value: String?): AttendanceStatus =
            entries.firstOrNull { it.name == value } ?: PRESENT
    }
}

enum class EarningMode {
    FIXED,
    HOURLY,
    PIECE,
    CUSTOM;

    companion object {
        fun fromString(value: String?): EarningMode =
            entries.firstOrNull { it.name == value } ?: FIXED
    }
}

enum class MoneyEntryType {
    PAYMENT,
    ADVANCE,
    BONUS,
    DEDUCTION;

    companion object {
        fun fromString(value: String?): MoneyEntryType =
            entries.firstOrNull { it.name == value } ?: PAYMENT
    }
}
