package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.ui.theme.ThemeMode
import com.example.util.AppLanguage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kaamhisab_prefs")

data class UserSettings(
    val language: AppLanguage = AppLanguage.EN,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val lastDailyAmount: Double = 600.0,
    val defaultDailyRate: Double = 0.0,
    val defaultOtRate: Double = 100.0,
    val yearlyPaidLeaveQuota: Int = 12,
    val pinEnabled: Boolean = false,
    val pinCode: String = "",
    val reminderEnabled: Boolean = false,
    val reminderHour: Int = 20,
    val reminderMinute: Int = 0,
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_DAILY_AMOUNT = doublePreferencesKey("last_daily_amount")
        val DEFAULT_DAILY_RATE = doublePreferencesKey("default_daily_rate")
        val DEFAULT_OT_RATE = doublePreferencesKey("default_ot_rate")
        val YEARLY_PL_QUOTA = intPreferencesKey("yearly_pl_quota")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_CODE = stringPreferencesKey("pin_code")
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            language = if (prefs[Keys.LANGUAGE] == AppLanguage.HI.name) AppLanguage.HI else AppLanguage.EN,
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: ThemeMode.SYSTEM,
            lastDailyAmount = prefs[Keys.LAST_DAILY_RATE_FALLBACK()] ?: (prefs[Keys.LAST_DAILY_AMOUNT] ?: 600.0),
            defaultDailyRate = prefs[Keys.DEFAULT_DAILY_RATE] ?: 0.0,
            defaultOtRate = prefs[Keys.DEFAULT_OT_RATE] ?: 100.0,
            yearlyPaidLeaveQuota = prefs[Keys.YEARLY_PL_QUOTA] ?: 12,
            pinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            pinCode = prefs[Keys.PIN_CODE] ?: "",
            reminderEnabled = prefs[Keys.REMINDER_ENABLED] ?: false,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 20,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
        )
    }

    // Small helper removed — directly read LAST_DAILY_AMOUNT cleanly below
    private fun Keys.LAST_DAILY_RATE_FALLBACK(): Preferences.Key<Double> = LAST_DAILY_AMOUNT

    suspend fun getSettingsOnce(): UserSettings = settingsFlow.first()

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setLastDailyAmount(amount: Double) {
        if (amount > 0.0) {
            context.dataStore.edit { it[Keys.LAST_DAILY_AMOUNT] = amount }
        }
    }

    suspend fun setDefaultRates(dailyRate: Double, otRate: Double, yearlyLeaveQuota: Int) {
        context.dataStore.edit {
            it[Keys.DEFAULT_DAILY_RATE] = dailyRate.coerceAtLeast(0.0)
            it[Keys.DEFAULT_OT_RATE] = otRate.coerceAtLeast(0.0)
            it[Keys.YEARLY_PL_QUOTA] = yearlyLeaveQuota.coerceIn(0, 60)
        }
    }

    suspend fun setPin(enabled: Boolean, pinCode: String) {
        context.dataStore.edit {
            it[Keys.PIN_ENABLED] = enabled && pinCode.length == 4
            it[Keys.PIN_CODE] = pinCode
        }
    }

    suspend fun setReminder(enabled: Boolean, hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.REMINDER_ENABLED] = enabled
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun restoreSettings(settings: UserSettings) {
        context.dataStore.edit {
            it[Keys.LANGUAGE] = settings.language.name
            it[Keys.THEME_MODE] = settings.themeMode.name
            it[Keys.LAST_DAILY_AMOUNT] = settings.lastDailyAmount
            it[Keys.DEFAULT_DAILY_RATE] = settings.defaultDailyRate
            it[Keys.DEFAULT_OT_RATE] = settings.defaultOtRate
            it[Keys.YEARLY_PL_QUOTA] = settings.yearlyPaidLeaveQuota
            it[Keys.PIN_ENABLED] = settings.pinEnabled
            it[Keys.PIN_CODE] = settings.pinCode
            it[Keys.REMINDER_ENABLED] = settings.reminderEnabled
            it[Keys.REMINDER_HOUR] = settings.reminderHour
            it[Keys.REMINDER_MINUTE] = settings.reminderMinute
        }
    }
}
