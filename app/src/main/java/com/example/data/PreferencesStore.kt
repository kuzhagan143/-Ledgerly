package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore by preferencesDataStore(name = "ledgerly_settings")

class PreferencesStore(private val context: Context) {
    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val PHOTO_URI = stringPreferencesKey("photo_uri")
        val CURRENCY_CODE = stringPreferencesKey("currency_code")
        val DATE_FORMAT = stringPreferencesKey("date_format")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val OVER_BUDGET_ALERTS = booleanPreferencesKey("over_budget_alerts")
        val BILL_REMINDERS = booleanPreferencesKey("bill_reminders")
        val GOAL_MILESTONES = booleanPreferencesKey("goal_milestones")
        val PIN_ENABLED = booleanPreferencesKey("pin_enabled")
        val PIN_CODE = stringPreferencesKey("pin_code")
        val IS_SIGNED_IN = booleanPreferencesKey("is_signed_in")
    }

    val settingsFlow: Flow<UserSettings> = context.settingsDataStore.data.map { prefs ->
        val storedName = prefs[Keys.USER_NAME]
        val storedEmail = prefs[Keys.USER_EMAIL]
        UserSettings(
            userName = if (storedName.isNullOrBlank() || storedName == "Aarav Sharma") "My Profile" else storedName,
            userEmail = if (storedEmail == "aarav.sharma@ledgerly.app") "" else (storedEmail ?: ""),
            profilePhotoUri = prefs[Keys.PHOTO_URI] ?: "",
            currencyCode = prefs[Keys.CURRENCY_CODE] ?: "INR",
            dateFormat = prefs[Keys.DATE_FORMAT] ?: "DD/MM/YYYY",
            language = prefs[Keys.LANGUAGE] ?: "English (India)",
            themeMode = ThemePreference.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] }
                ?: ThemePreference.LIGHT,
            overBudgetAlerts = prefs[Keys.OVER_BUDGET_ALERTS] ?: true,
            billReminders = prefs[Keys.BILL_REMINDERS] ?: true,
            goalMilestones = prefs[Keys.GOAL_MILESTONES] ?: true,
            pinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
            pinCode = prefs[Keys.PIN_CODE] ?: "",
            isSignedIn = prefs[Keys.IS_SIGNED_IN] ?: true
        )
    }

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        context.settingsDataStore.edit { prefs ->
            val storedName = prefs[Keys.USER_NAME]
            val storedEmail = prefs[Keys.USER_EMAIL]
            val current = UserSettings(
                userName = if (storedName.isNullOrBlank() || storedName == "Aarav Sharma") "My Profile" else storedName,
                userEmail = if (storedEmail == "aarav.sharma@ledgerly.app") "" else (storedEmail ?: ""),
                profilePhotoUri = prefs[Keys.PHOTO_URI] ?: "",
                currencyCode = prefs[Keys.CURRENCY_CODE] ?: "INR",
                dateFormat = prefs[Keys.DATE_FORMAT] ?: "DD/MM/YYYY",
                language = prefs[Keys.LANGUAGE] ?: "English (India)",
                themeMode = ThemePreference.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] }
                    ?: ThemePreference.LIGHT,
                overBudgetAlerts = prefs[Keys.OVER_BUDGET_ALERTS] ?: true,
                billReminders = prefs[Keys.BILL_REMINDERS] ?: true,
                goalMilestones = prefs[Keys.GOAL_MILESTONES] ?: true,
                pinEnabled = prefs[Keys.PIN_ENABLED] ?: false,
                pinCode = prefs[Keys.PIN_CODE] ?: "",
                isSignedIn = prefs[Keys.IS_SIGNED_IN] ?: true
            )
            val updated = transform(current)
            prefs[Keys.USER_NAME] = updated.userName
            prefs[Keys.USER_EMAIL] = updated.userEmail
            prefs[Keys.PHOTO_URI] = updated.profilePhotoUri
            prefs[Keys.CURRENCY_CODE] = updated.currencyCode
            prefs[Keys.DATE_FORMAT] = updated.dateFormat
            prefs[Keys.LANGUAGE] = updated.language
            prefs[Keys.THEME_MODE] = updated.themeMode.name
            prefs[Keys.OVER_BUDGET_ALERTS] = updated.overBudgetAlerts
            prefs[Keys.BILL_REMINDERS] = updated.billReminders
            prefs[Keys.GOAL_MILESTONES] = updated.goalMilestones
            prefs[Keys.PIN_ENABLED] = updated.pinEnabled
            prefs[Keys.PIN_CODE] = updated.pinCode
            prefs[Keys.IS_SIGNED_IN] = updated.isSignedIn
        }
    }
}
