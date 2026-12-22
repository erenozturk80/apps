package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppPreferences
import com.example.data.model.PressureUnit
import com.example.data.model.ThemeMode
import com.example.data.model.WidgetThemeStyle
import com.example.data.model.WindUnit
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "gokyuzu_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val ACTIVE_MERKEZ_ID = intPreferencesKey("active_merkez_id")
        val WIDGET_MERKEZ_ID = intPreferencesKey("widget_merkez_id")
        val WIDGET_THEME = stringPreferencesKey("widget_theme")
        val WIDGET_OPACITY = intPreferencesKey("widget_opacity")
        val WIDGET_ATTRIBUTION = booleanPreferencesKey("widget_attribution")
        val REFRESH_INTERVAL_MIN = intPreferencesKey("refresh_interval_min")
        val WIND_UNIT = stringPreferencesKey("wind_unit")
        val PRESSURE_UNIT = stringPreferencesKey("pressure_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ALERTS_ENABLED = booleanPreferencesKey("alerts_enabled")
        val ALERT_RAIN = booleanPreferencesKey("alert_rain")
        val ALERT_SNOW = booleanPreferencesKey("alert_snow")
        val ALERT_FOG = booleanPreferencesKey("alert_fog")
        val ALERT_TEMP_SWING = booleanPreferencesKey("alert_temp_swing")
        val TEMP_SWING_THRESHOLD = intPreferencesKey("temp_swing_threshold")
        val LAST_ALERT_SENT_KEY = stringPreferencesKey("last_alert_sent_key")
        val AUTO_LOCATE_ON_LAUNCH = booleanPreferencesKey("auto_locate_on_launch")
        val MANUAL_CITY_SELECTED = booleanPreferencesKey("manual_city_selected")
    }

    val preferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            activeMerkezId = prefs[Keys.ACTIVE_MERKEZ_ID] ?: 90601,
            widgetMerkezId = prefs[Keys.WIDGET_MERKEZ_ID] ?: 90601,
            widgetTheme = WidgetThemeStyle.fromKey(prefs[Keys.WIDGET_THEME]),
            widgetOpacityPercent = prefs[Keys.WIDGET_OPACITY] ?: 88,
            widgetShowAttribution = prefs[Keys.WIDGET_ATTRIBUTION] ?: true,
            refreshIntervalMinutes = prefs[Keys.REFRESH_INTERVAL_MIN] ?: 60,
            windUnit = WindUnit.fromKey(prefs[Keys.WIND_UNIT]),
            pressureUnit = PressureUnit.fromKey(prefs[Keys.PRESSURE_UNIT]),
            themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
            alertsEnabled = prefs[Keys.ALERTS_ENABLED] ?: false,
            alertRainEnabled = prefs[Keys.ALERT_RAIN] ?: true,
            alertSnowEnabled = prefs[Keys.ALERT_SNOW] ?: true,
            alertFogEnabled = prefs[Keys.ALERT_FOG] ?: true,
            alertTempSwingEnabled = prefs[Keys.ALERT_TEMP_SWING] ?: true,
            tempSwingThresholdC = prefs[Keys.TEMP_SWING_THRESHOLD] ?: 6,
            lastAlertSentKey = prefs[Keys.LAST_ALERT_SENT_KEY] ?: "",
            autoLocateOnLaunch = prefs[Keys.AUTO_LOCATE_ON_LAUNCH] ?: true,
            manualCitySelected = prefs[Keys.MANUAL_CITY_SELECTED] ?: false
        )
    }

    suspend fun getOnce(): AppPreferences = preferences.first()

    suspend fun setActiveMerkezId(merkezId: Int) {
        context.dataStore.edit { it[Keys.ACTIVE_MERKEZ_ID] = merkezId }
    }

    suspend fun setWidgetMerkezId(merkezId: Int) {
        context.dataStore.edit { it[Keys.WIDGET_MERKEZ_ID] = merkezId }
    }

    suspend fun setWidgetTheme(theme: WidgetThemeStyle) {
        context.dataStore.edit { it[Keys.WIDGET_THEME] = theme.key }
    }

    suspend fun setWidgetOpacity(percent: Int) {
        context.dataStore.edit { it[Keys.WIDGET_OPACITY] = percent.coerceIn(25, 100) }
    }

    suspend fun setWidgetShowAttribution(show: Boolean) {
        context.dataStore.edit { it[Keys.WIDGET_ATTRIBUTION] = show }
    }

    suspend fun setRefreshIntervalMinutes(minutes: Int) {
        context.dataStore.edit { it[Keys.REFRESH_INTERVAL_MIN] = minutes }
    }

    suspend fun setWindUnit(unit: WindUnit) {
        context.dataStore.edit { it[Keys.WIND_UNIT] = unit.key }
    }

    suspend fun setPressureUnit(unit: PressureUnit) {
        context.dataStore.edit { it[Keys.PRESSURE_UNIT] = unit.key }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ALERTS_ENABLED] = enabled }
    }

    suspend fun setAlertRainEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ALERT_RAIN] = enabled }
    }

    suspend fun setAlertSnowEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ALERT_SNOW] = enabled }
    }

    suspend fun setAlertFogEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ALERT_FOG] = enabled }
    }

    suspend fun setAlertTempSwingEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ALERT_TEMP_SWING] = enabled }
    }

    suspend fun setTempSwingThresholdC(degrees: Int) {
        context.dataStore.edit { it[Keys.TEMP_SWING_THRESHOLD] = degrees.coerceIn(3, 12) }
    }

    suspend fun setLastAlertSentKey(key: String) {
        context.dataStore.edit { it[Keys.LAST_ALERT_SENT_KEY] = key }
    }

    suspend fun setAutoLocateOnLaunch(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_LOCATE_ON_LAUNCH] = enabled }
    }

    suspend fun setManualCitySelected(manual: Boolean) {
        context.dataStore.edit { it[Keys.MANUAL_CITY_SELECTED] = manual }
    }
}
