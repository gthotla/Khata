package com.example.khata.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore

/** Shared DataStore delegate (same file name everywhere, incl. DailyWorker). */
val Context.appSettings: DataStore<Preferences> by preferencesDataStore("khata_settings")

object Prefs {
    val MONTH_BUDGET = longPreferencesKey("monthly_budget_paise")
    const val DEFAULT_BUDGET_PAISE = 5_000_000L // ₹50,000
    val THEME = stringPreferencesKey("theme_mode") // system | light | dark
    val APP_LOCK = booleanPreferencesKey("app_lock")
    val DAILY_REMINDER = booleanPreferencesKey("daily_reminder")
    val SEEDED = booleanPreferencesKey("seeded_once")
    val LAST_UPI_APP = stringPreferencesKey("last_upi_app")
}
