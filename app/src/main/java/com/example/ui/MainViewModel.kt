package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.example.data.local.AppDatabase
import com.example.data.local.AttendanceEntity
import com.example.data.local.MoneyEntryEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.UserSettings
import com.example.data.model.AttendanceStatus
import com.example.data.model.EarningMode
import com.example.data.model.MoneyEntryType
import com.example.data.repository.WorkLedgerRepository
import com.example.domain.LedgerSnapshot
import com.example.domain.PayPeriodCalculator
import com.example.domain.PaySlipData
import com.example.domain.SummaryStats
import com.example.notifications.ReminderScheduler
import com.example.ui.theme.ThemeMode
import com.example.util.AppLanguage
import com.example.util.AppStrings
import com.example.util.WorkDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MainUiState(
    val settings: UserSettings = UserSettings(),
    val attendanceMap: Map<String, AttendanceEntity> = emptyMap(),
    val attendanceList: List<AttendanceEntity> = emptyList(),
    val moneyEntries: List<MoneyEntryEntity> = emptyList(),
    val snapshot: LedgerSnapshot = PayPeriodCalculator.calculate(emptyList(), emptyList()),
    val calendarYear: Int = WorkDate.today().year,
    val calendarMonth: Int = WorkDate.today().month,
    val multiSelectMode: Boolean = false,
    val selectedDates: Set<String> = emptySet(),
    val isUnlocked: Boolean = true,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val database: AppDatabase = Room.databaseBuilder(
        application,
        AppDatabase::class.java,
        "kaamhisab_db",
    ).build()

    private val prefsRepo = PreferencesRepository(application)
    val repository = WorkLedgerRepository(
        database.attendanceDao(),
        database.moneyEntryDao(),
        prefsRepo,
    )

    private val _calendarMonthYear = MutableStateFlow(WorkDate.today().year to WorkDate.today().month)
    private val _multiSelect = MutableStateFlow(false to emptySet<String>())
    private val _unlocked = MutableStateFlow<Boolean?>(null)

    val uiState: StateFlow<MainUiState> = combine(
        repository.settingsFlow,
        repository.attendanceFlow,
        repository.moneyEntriesFlow,
        _calendarMonthYear,
        _multiSelect,
        _unlocked,
    ) { values ->
        val settings = values[0] as UserSettings
        @Suppress("UNCHECKED_CAST")
        val attendance = values[1] as List<AttendanceEntity>
        @Suppress("UNCHECKED_CAST")
        val money = values[2] as List<MoneyEntryEntity>
        @Suppress("UNCHECKED_CAST")
        val ym = values[3] as Pair<Int, Int>
        @Suppress("UNCHECKED_CAST")
        val multi = values[4] as Pair<Boolean, Set<String>>
        val unlockedFlag = values[5] as Boolean?

        val unlocked = unlockedFlag ?: !settings.pinEnabled

        MainUiState(
            settings = settings,
            attendanceMap = attendance.associateBy { it.dateIso },
            attendanceList = attendance,
            moneyEntries = money,
            snapshot = PayPeriodCalculator.calculate(attendance, money, WorkDate.today()),
            calendarYear = ym.first,
            calendarMonth = ym.second,
            multiSelectMode = multi.first,
            selectedDates = multi.second,
            isUnlocked = unlocked,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState(),
    )

    fun unlockWithPin(pin: String): Boolean {
        val expected = uiState.value.settings.pinCode
        return if (pin == expected) {
            _unlocked.value = true
            true
        } else {
            false
        }
    }

    fun setUnlockedForNewPin() {
        _unlocked.value = true
    }

    fun toggleLanguage() {
        viewModelScope.launch {
            val next = if (uiState.value.settings.language == AppLanguage.EN) AppLanguage.HI else AppLanguage.EN
            repository.setLanguage(next)
            val s = AppStrings.of(next)
            val cfg = uiState.value.settings
            if (cfg.reminderEnabled) {
                ReminderScheduler.scheduleDailyReminder(
                    getApplication(),
                    true,
                    cfg.reminderHour,
                    cfg.reminderMinute,
                    s.reminderNotificationTitle,
                    s.reminderNotificationBody,
                )
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun goToPrevMonth() {
        _calendarMonthYear.update { (y, m) ->
            if (m == 1) (y - 1) to 12 else y to (m - 1)
        }
    }

    fun goToNextMonth() {
        _calendarMonthYear.update { (y, m) ->
            if (m == 12) (y + 1) to 1 else y to (m + 1)
        }
    }

    fun goToToday() {
        val today = WorkDate.today()
        _calendarMonthYear.value = today.year to today.month
    }

    fun setMonthYear(year: Int, month: Int) {
        _calendarMonthYear.value = year to month.coerceIn(1, 12)
    }

    fun toggleMultiSelectMode() {
        _multiSelect.update { (active, _) ->
            !active to emptySet()
        }
    }

    fun toggleDateSelected(dateIso: String) {
        _multiSelect.update { (active, set) ->
            val nextSet = if (dateIso in set) set - dateIso else set + dateIso
            active to nextSet
        }
    }

    fun clearSelection() {
        _multiSelect.value = false to emptySet()
    }

    fun quickMarkTodayPresent() {
        val todayIso = WorkDate.today().toIso()
        val settings = uiState.value.settings
        val suggested = if (settings.lastDailyAmount > 0) settings.lastDailyAmount
        else if (settings.defaultDailyRate > 0) settings.defaultDailyRate else 500.0
        val existing = uiState.value.attendanceMap[todayIso]
        val record = existing?.copy(
            status = AttendanceStatus.PRESENT.name,
            dailyEarning = if (existing.dailyEarning > 0) existing.dailyEarning else suggested,
            inputPrimary = if (existing.dailyEarning > 0) existing.inputPrimary else suggested,
        ) ?: AttendanceEntity(
            dateIso = todayIso,
            status = AttendanceStatus.PRESENT.name,
            earningMode = EarningMode.FIXED.name,
            dailyEarning = suggested,
            inputPrimary = suggested,
            inputRate = 0.0,
            overtimeHours = 0.0,
            overtimeRate = settings.defaultOtRate,
            overtimeAmount = 0.0,
            overtimeCustom = false,
            note = "",
        )
        viewModelScope.launch { repository.saveAttendance(record, rememberAmount = true) }
    }

    fun quickMarkTodayAbsent() {
        val todayIso = WorkDate.today().toIso()
        val record = AttendanceEntity(
            dateIso = todayIso,
            status = AttendanceStatus.ABSENT.name,
            earningMode = EarningMode.FIXED.name,
            dailyEarning = 0.0,
            inputPrimary = 0.0,
            inputRate = 0.0,
            overtimeHours = 0.0,
            overtimeRate = 0.0,
            overtimeAmount = 0.0,
            overtimeCustom = false,
            note = uiState.value.attendanceMap[todayIso]?.note ?: "",
        )
        viewModelScope.launch { repository.saveAttendance(record, rememberAmount = false) }
    }

    fun saveAttendance(record: AttendanceEntity) {
        viewModelScope.launch {
            val shouldRemember = record.status == AttendanceStatus.PRESENT.name && record.dailyEarning > 0
            repository.saveAttendance(record, rememberAmount = shouldRemember)
        }
    }

    fun saveAttendanceForDates(dates: Set<String>, template: AttendanceEntity) {
        if (dates.isEmpty()) return
        viewModelScope.launch {
            val list = dates.map { d -> template.copy(dateIso = d) }
            val remember = if (template.status == AttendanceStatus.PRESENT.name && template.dailyEarning > 0) {
                template.dailyEarning
            } else null
            repository.saveAttendanceBatch(list, remember)
            clearSelection()
        }
    }

    fun clearAttendance(dateIso: String) {
        viewModelScope.launch { repository.clearAttendance(dateIso) }
    }

    fun clearAttendanceBatch(dates: Set<String>) {
        if (dates.isEmpty()) return
        viewModelScope.launch {
            repository.clearAttendanceBatch(dates.toList())
            clearSelection()
        }
    }

    fun saveMoneyEntry(
        id: Long = 0L,
        dateIso: String,
        type: MoneyEntryType,
        amount: Double,
        reason: String,
    ) {
        viewModelScope.launch {
            val entity = MoneyEntryEntity(
                id = id,
                dateIso = dateIso,
                type = type.name,
                amount = amount.coerceAtLeast(0.0),
                reason = reason.trim(),
            )
            if (id == 0L) repository.addMoneyEntry(entity) else repository.updateMoneyEntry(entity)
        }
    }

    fun deleteMoneyEntry(id: Long) {
        viewModelScope.launch { repository.deleteMoneyEntry(id) }
    }

    fun saveDefaultRates(dailyRate: Double, otRate: Double, yearlyQuota: Int) {
        viewModelScope.launch { repository.setDefaultRates(dailyRate, otRate, yearlyQuota) }
    }

    fun savePin(enabled: Boolean, pinCode: String) {
        viewModelScope.launch {
            repository.setPin(enabled, pinCode)
            _unlocked.value = true
        }
    }

    fun saveReminder(enabled: Boolean, hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.setReminder(enabled, hour, minute)
            val s = AppStrings.of(uiState.value.settings.language)
            ReminderScheduler.scheduleDailyReminder(
                getApplication(),
                enabled,
                hour,
                minute,
                s.reminderNotificationTitle,
                s.reminderNotificationBody,
            )
        }
    }

    fun buildPaySlip(start: WorkDate, end: WorkDate): PaySlipData {
        val state = uiState.value
        return PayPeriodCalculator.buildPaySlip(start, end, state.attendanceList, state.moneyEntries)
    }

    fun buildSummary(year: Int, month: Int?): SummaryStats {
        val state = uiState.value
        val monthShorts = (1..12).map { WorkDate.monthShortName(it, state.settings.language) }
        return PayPeriodCalculator.buildSummaryStats(year, month, state.attendanceList, state.moneyEntries, monthShorts)
    }

    fun paidLeavesUsed(year: Int): Int {
        return PayPeriodCalculator.paidLeavesUsedInYear(year, uiState.value.attendanceList)
    }
}
