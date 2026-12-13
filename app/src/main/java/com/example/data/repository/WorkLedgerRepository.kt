package com.example.data.repository

import com.example.data.local.AttendanceDao
import com.example.data.local.AttendanceEntity
import com.example.data.local.MoneyEntryDao
import com.example.data.local.MoneyEntryEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.UserSettings
import com.example.ui.theme.ThemeMode
import com.example.util.AppLanguage
import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

class WorkLedgerRepository(
    private val attendanceDao: AttendanceDao,
    private val moneyEntryDao: MoneyEntryDao,
    private val prefsRepo: PreferencesRepository,
) {
    val attendanceFlow: Flow<List<AttendanceEntity>> = attendanceDao.observeAll()
    val moneyEntriesFlow: Flow<List<MoneyEntryEntity>> = moneyEntryDao.observeAll()
    val settingsFlow: Flow<UserSettings> = prefsRepo.settingsFlow

    suspend fun saveAttendance(record: AttendanceEntity, rememberAmount: Boolean = true) {
        attendanceDao.upsert(record)
        if (rememberAmount && record.dailyEarning > 0.0) {
            prefsRepo.setLastDailyAmount(record.dailyEarning)
        }
    }

    suspend fun saveAttendanceBatch(records: List<AttendanceEntity>, rememberAmount: Double?) {
        attendanceDao.upsertAll(records)
        if (rememberAmount != null && rememberAmount > 0.0) {
            prefsRepo.setLastDailyAmount(rememberAmount)
        }
    }

    suspend fun clearAttendance(dateIso: String) {
        attendanceDao.deleteByDate(dateIso)
    }

    suspend fun clearAttendanceBatch(dates: List<String>) {
        attendanceDao.deleteByDates(dates)
    }

    suspend fun addMoneyEntry(entry: MoneyEntryEntity) {
        moneyEntryDao.insert(entry)
    }

    suspend fun updateMoneyEntry(entry: MoneyEntryEntity) {
        moneyEntryDao.update(entry)
    }

    suspend fun deleteMoneyEntry(id: Long) {
        moneyEntryDao.deleteById(id)
    }

    suspend fun setLanguage(language: AppLanguage) = prefsRepo.setLanguage(language)
    suspend fun setThemeMode(mode: ThemeMode) = prefsRepo.setThemeMode(mode)
    suspend fun setDefaultRates(daily: Double, ot: Double, quota: Int) =
        prefsRepo.setDefaultRates(daily, ot, quota)

    suspend fun setPin(enabled: Boolean, code: String) = prefsRepo.setPin(enabled, code)
    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int) =
        prefsRepo.setReminder(enabled, hour, minute)

    suspend fun exportBackupJson(): String {
        val att = attendanceDao.getAllOnce()
        val money = moneyEntryDao.getAllOnce()
        val settings = prefsRepo.getSettingsOnce()

        val root = JSONObject()
        root.put("version", 1)
        root.put("exportedAt", System.currentTimeMillis())

        val settingsObj = JSONObject().apply {
            put("language", settings.language.name)
            put("themeMode", settings.themeMode.name)
            put("lastDailyAmount", settings.lastDailyAmount)
            put("defaultDailyRate", settings.defaultDailyRate)
            put("defaultOtRate", settings.defaultOtRate)
            put("yearlyPaidLeaveQuota", settings.yearlyPaidLeaveQuota)
            put("reminderEnabled", settings.reminderEnabled)
            put("reminderHour", settings.reminderHour)
            put("reminderMinute", settings.reminderMinute)
        }
        root.put("settings", settingsObj)

        val attArr = JSONArray()
        att.forEach { a ->
            attArr.put(JSONObject().apply {
                put("dateIso", a.dateIso)
                put("status", a.status)
                put("earningMode", a.earningMode)
                put("dailyEarning", a.dailyEarning)
                put("inputPrimary", a.inputPrimary)
                put("inputRate", a.inputRate)
                put("overtimeHours", a.overtimeHours)
                put("overtimeRate", a.overtimeRate)
                put("overtimeAmount", a.overtimeAmount)
                put("overtimeCustom", a.overtimeCustom)
                put("note", a.note)
            })
        }
        root.put("attendance", attArr)

        val moneyArr = JSONArray()
        money.forEach { m ->
            moneyArr.put(JSONObject().apply {
                put("id", m.id)
                put("dateIso", m.dateIso)
                put("type", m.type)
                put("amount", m.amount)
                put("reason", m.reason)
                put("createdAt", m.createdAt)
            })
        }
        root.put("moneyEntries", moneyArr)

        return root.toString(2)
    }

    suspend fun restoreBackupJson(jsonString: String): Boolean {
        return try {
            val root = JSONObject(jsonString)
            val attArr = root.optJSONArray("attendance") ?: JSONArray()
            val moneyArr = root.optJSONArray("moneyEntries") ?: JSONArray()

            val restoredAtt = mutableListOf<AttendanceEntity>()
            for (i in 0 until attArr.length()) {
                val o = attArr.getJSONObject(i)
                restoredAtt.add(
                    AttendanceEntity(
                        dateIso = o.getString("dateIso"),
                        status = o.getString("status"),
                        earningMode = o.optString("earningMode", "FIXED"),
                        dailyEarning = o.optDouble("dailyEarning", 0.0),
                        inputPrimary = o.optDouble("inputPrimary", 0.0),
                        inputRate = o.optDouble("inputRate", 0.0),
                        overtimeHours = o.optDouble("overtimeHours", 0.0),
                        overtimeRate = o.optDouble("overtimeRate", 0.0),
                        overtimeAmount = o.optDouble("overtimeAmount", 0.0),
                        overtimeCustom = o.optBoolean("overtimeCustom", false),
                        note = o.optString("note", ""),
                    )
                )
            }

            val restoredMoney = mutableListOf<MoneyEntryEntity>()
            for (i in 0 until moneyArr.length()) {
                val o = moneyArr.getJSONObject(i)
                restoredMoney.add(
                    MoneyEntryEntity(
                        id = 0L,
                        dateIso = o.getString("dateIso"),
                        type = o.getString("type"),
                        amount = o.optDouble("amount", 0.0),
                        reason = o.optString("reason", ""),
                        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                    )
                )
            }

            attendanceDao.replaceAll(restoredAtt)
            moneyEntryDao.replaceAll(restoredMoney)

            root.optJSONObject("settings")?.let { s ->
                val cur = prefsRepo.getSettingsOnce()
                prefsRepo.restoreSettings(
                    cur.copy(
                        language = if (s.optString("language") == AppLanguage.HI.name) AppLanguage.HI else AppLanguage.EN,
                        themeMode = ThemeMode.entries.firstOrNull { it.name == s.optString("themeMode") } ?: cur.themeMode,
                        lastDailyAmount = s.optDouble("lastDailyAmount", cur.lastDailyAmount),
                        defaultDailyRate = s.optDouble("defaultDailyRate", cur.defaultDailyRate),
                        defaultOtRate = s.optDouble("defaultOtRate", cur.defaultOtRate),
                        yearlyPaidLeaveQuota = s.optInt("yearlyPaidLeaveQuota", cur.yearlyPaidLeaveQuota),
                        reminderEnabled = s.optBoolean("reminderEnabled", cur.reminderEnabled),
                        reminderHour = s.optInt("reminderHour", cur.reminderHour),
                        reminderMinute = s.optInt("reminderMinute", cur.reminderMinute),
                    )
                )
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun exportCsv(): String {
        val att = attendanceDao.getAllOnce()
        val money = moneyEntryDao.getAllOnce()
        val sb = StringBuilder()
        sb.appendLine("RecordType,Date,StatusOrType,EarningMode,DailyAmount,OvertimeHours,OvertimePay,TotalAmount,NoteOrReason")
        att.forEach { a ->
            val total = a.dailyEarning + a.overtimeAmount
            sb.appendLine(
                listOf(
                    "ATTENDANCE",
                    a.dateIso,
                    a.status,
                    a.earningMode,
                    a.dailyEarning.toString(),
                    a.overtimeHours.toString(),
                    a.overtimeAmount.toString(),
                    total.toString(),
                    csvEscape(a.note),
                ).joinToString(",")
            )
        }
        money.forEach { m ->
            sb.appendLine(
                listOf(
                    "MONEY",
                    m.dateIso,
                    m.type,
                    "",
                    "",
                    "",
                    "",
                    m.amount.toString(),
                    csvEscape(m.reason),
                ).joinToString(",")
            )
        }
        return sb.toString()
    }

    private fun csvEscape(raw: String): String {
        val clean = raw.replace("\"", "\"\"")
        return if (clean.contains(',') || clean.contains('"') || clean.contains('\n')) {
            "\"$clean\""
        } else {
            clean
        }
    }
}
