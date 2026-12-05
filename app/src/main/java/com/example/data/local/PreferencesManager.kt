package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("tabunganku_prefs", Context.MODE_PRIVATE)

    private val _isSetupCompletedFlow = MutableStateFlow(prefs.getBoolean(KEY_IS_SETUP_COMPLETED, false))
    val isSetupCompletedFlow: StateFlow<Boolean> = _isSetupCompletedFlow.asStateFlow()

    private val _initialDailyBalanceFlow = MutableStateFlow(prefs.getLong(KEY_INITIAL_DAILY_BALANCE, 0L))
    val initialDailyBalanceFlow: StateFlow<Long> = _initialDailyBalanceFlow.asStateFlow()

    private val _initialSavingsBalanceFlow = MutableStateFlow(prefs.getLong(KEY_INITIAL_SAVINGS_BALANCE, 0L))
    val initialSavingsBalanceFlow: StateFlow<Long> = _initialSavingsBalanceFlow.asStateFlow()

    var isSetupCompleted: Boolean
        get() = prefs.getBoolean(KEY_IS_SETUP_COMPLETED, false)
        set(value) {
            prefs.edit().putBoolean(KEY_IS_SETUP_COMPLETED, value).commit()
            _isSetupCompletedFlow.value = value
        }

    var initialDailyBalance: Long
        get() = prefs.getLong(KEY_INITIAL_DAILY_BALANCE, 0L)
        set(value) {
            prefs.edit().putLong(KEY_INITIAL_DAILY_BALANCE, value).commit()
            _initialDailyBalanceFlow.value = value
        }

    var initialSavingsBalance: Long
        get() = prefs.getLong(KEY_INITIAL_SAVINGS_BALANCE, 0L)
        set(value) {
            prefs.edit().putLong(KEY_INITIAL_SAVINGS_BALANCE, value).commit()
            _initialSavingsBalanceFlow.value = value
        }

    fun saveInitialBalances(daily: Long, savings: Long): Boolean {
        val success = prefs.edit()
            .putLong(KEY_INITIAL_DAILY_BALANCE, daily)
            .putLong(KEY_INITIAL_SAVINGS_BALANCE, savings)
            .putBoolean(KEY_IS_SETUP_COMPLETED, true)
            .commit()
        if (success) {
            _initialDailyBalanceFlow.value = daily
            _initialSavingsBalanceFlow.value = savings
            _isSetupCompletedFlow.value = true
        }
        return success
    }

    fun updateInitialBalances(daily: Long, savings: Long): Boolean {
        val success = prefs.edit()
            .putLong(KEY_INITIAL_DAILY_BALANCE, daily)
            .putLong(KEY_INITIAL_SAVINGS_BALANCE, savings)
            .commit()
        if (success) {
            _initialDailyBalanceFlow.value = daily
            _initialSavingsBalanceFlow.value = savings
        }
        return success
    }

    var allowNegativeBalance: Boolean
        get() = prefs.getBoolean(KEY_ALLOW_NEGATIVE_BALANCE, false)
        set(value) = prefs.edit().putBoolean(KEY_ALLOW_NEGATIVE_BALANCE, value).apply()

    var themeMode: String // "SYSTEM", "LIGHT", "DARK"
        get() = prefs.getString(KEY_THEME_MODE, "SYSTEM") ?: "SYSTEM"
        set(value) = prefs.edit().putString(KEY_THEME_MODE, value).apply()

    var defaultWeeklyIncome: Long
        get() = prefs.getLong(KEY_DEFAULT_WEEKLY_INCOME, 500_000L)
        set(value) = prefs.edit().putLong(KEY_DEFAULT_WEEKLY_INCOME, value).apply()

    var dailyReminderEnabled: Boolean
        get() = prefs.getBoolean(KEY_DAILY_REMINDER_ENABLED, false)
        set(value) = prefs.edit().putBoolean(KEY_DAILY_REMINDER_ENABLED, value).apply()

    var dailyReminderHour: Int
        get() = prefs.getInt(KEY_DAILY_REMINDER_HOUR, 20)
        set(value) = prefs.edit().putInt(KEY_DAILY_REMINDER_HOUR, value).apply()

    var dailyReminderMinute: Int
        get() = prefs.getInt(KEY_DAILY_REMINDER_MINUTE, 0)
        set(value) = prefs.edit().putInt(KEY_DAILY_REMINDER_MINUTE, value).apply()

    var lowBalanceAlertEnabled: Boolean
        get() = prefs.getBoolean(KEY_LOW_BALANCE_ALERT_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_LOW_BALANCE_ALERT_ENABLED, value).apply()

    var lowBalanceThreshold: Long
        get() = prefs.getLong(KEY_LOW_BALANCE_THRESHOLD, 50_000L)
        set(value) = prefs.edit().putLong(KEY_LOW_BALANCE_THRESHOLD, value).apply()

    var budgetAlertEnabled: Boolean
        get() = prefs.getBoolean(KEY_BUDGET_ALERT_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_BUDGET_ALERT_ENABLED, value).apply()

    fun clearAll() {
        prefs.edit().clear().commit()
        _initialDailyBalanceFlow.value = 0L
        _initialSavingsBalanceFlow.value = 0L
        _isSetupCompletedFlow.value = false
    }

    companion object {
        private const val KEY_IS_SETUP_COMPLETED = "is_setup_completed"
        private const val KEY_INITIAL_DAILY_BALANCE = "initial_daily_balance"
        private const val KEY_INITIAL_SAVINGS_BALANCE = "initial_savings_balance"
        private const val KEY_ALLOW_NEGATIVE_BALANCE = "allow_negative_balance"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_DEFAULT_WEEKLY_INCOME = "default_weekly_income"
        private const val KEY_DAILY_REMINDER_ENABLED = "daily_reminder_enabled"
        private const val KEY_DAILY_REMINDER_HOUR = "daily_reminder_hour"
        private const val KEY_DAILY_REMINDER_MINUTE = "daily_reminder_minute"
        private const val KEY_LOW_BALANCE_ALERT_ENABLED = "low_balance_alert_enabled"
        private const val KEY_LOW_BALANCE_THRESHOLD = "low_balance_threshold"
        private const val KEY_BUDGET_ALERT_ENABLED = "budget_alert_enabled"
    }
}
