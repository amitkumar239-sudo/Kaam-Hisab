package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "attendance_records")
data class AttendanceEntity(
    @PrimaryKey
    val dateIso: String, // YYYY-MM-DD
    val status: String,
    val earningMode: String,
    val dailyEarning: Double,
    val inputPrimary: Double, // Fixed amount, hours worked, or quantity
    val inputRate: Double,    // Hourly rate or per-piece rate
    val overtimeHours: Double,
    val overtimeRate: Double,
    val overtimeAmount: Double,
    val overtimeCustom: Boolean,
    val note: String,
)

@Entity(tableName = "money_entries")
data class MoneyEntryEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val dateIso: String, // YYYY-MM-DD
    val type: String,    // PAYMENT, ADVANCE, BONUS, DEDUCTION
    val amount: Double,
    val reason: String,
    val createdAt: Long = System.currentTimeMillis(),
)
