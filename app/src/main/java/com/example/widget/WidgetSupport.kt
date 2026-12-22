package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import androidx.compose.ui.graphics.Color
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.updateAll
import androidx.glance.unit.ColorProvider
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.GokyuzuApplication
import com.example.data.model.AppPreferences
import com.example.data.model.FullWeatherData
import com.example.data.model.MgmConditionMapper
import com.example.data.model.SkyMood
import com.example.data.model.WidgetThemeStyle
import com.example.data.repository.WeatherRepository
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit

data class WidgetSnapshot(
    val weather: FullWeatherData?,
    val prefs: AppPreferences
)

data class WidgetPalette(
    val background: Color,
    val cardBackground: Color,
    val pillBackground: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accent: Color,
    val divider: Color
)

object WidgetSupport {

    private const val IMMEDIATE_WORK_NAME = "gokyuzu_widget_immediate_refresh"
    private const val DEFAULT_MAX_CACHE_AGE_MILLIS = 5 * 60_000L

    fun buildPalette(prefs: AppPreferences, weather: FullWeatherData?): WidgetPalette {
        val alpha = (prefs.widgetOpacityPercent.coerceIn(25, 100) / 100f)
        return when (prefs.widgetTheme) {
            WidgetThemeStyle.MIDNIGHT -> WidgetPalette(
                background = Color(0xFF0A1424).copy(alpha = alpha),
                cardBackground = Color(0xFF172744).copy(alpha = (alpha * 0.82f).coerceAtLeast(0.28f)),
                pillBackground = Color(0xFF38BDF8).copy(alpha = 0.16f),
                primaryText = Color(0xFFF8FAFC),
                secondaryText = Color(0xFFA6B8D0),
                accent = Color(0xFF38BDF8),
                divider = Color(0x2EFFFFFF)
            )
            WidgetThemeStyle.FROST -> WidgetPalette(
                background = Color(0xFFF4F8FC).copy(alpha = alpha),
                cardBackground = Color(0xFFFFFFFF).copy(alpha = (alpha * 0.78f).coerceAtLeast(0.38f)),
                pillBackground = Color(0xFF0284C7).copy(alpha = 0.12f),
                primaryText = Color(0xFF0F172A),
                secondaryText = Color(0xFF475569),
                accent = Color(0xFF0284C7),
                divider = Color(0x1F0F172A)
            )
            WidgetThemeStyle.TRANSPARENT -> WidgetPalette(
                background = Color(0xFF0B1526).copy(alpha = (alpha * 0.44f).coerceIn(0.10f, 0.55f)),
                cardBackground = Color(0xFFFFFFFF).copy(alpha = 0.14f),
                pillBackground = Color(0xFFFFFFFF).copy(alpha = 0.16f),
                primaryText = Color(0xFFFFFFFF),
                secondaryText = Color(0xFFE2E8F0),
                accent = Color(0xFF7DD3FC),
                divider = Color(0x3DFFFFFF)
            )
            WidgetThemeStyle.DYNAMIC -> {
                val mood = weather?.let {
                    MgmConditionMapper.resolve(
                        it.current.conditionCode,
                        WeatherRepository.isNightNow()
                    ).mood
                } ?: SkyMood.CLEAR_DAY
                val baseColor = when (mood) {
                    SkyMood.CLEAR_DAY -> Color(0xFF0E4A7D)
                    SkyMood.CLEAR_NIGHT -> Color(0xFF0B182E)
                    SkyMood.PARTLY_CLOUDY -> Color(0xFF1B4A73)
                    SkyMood.CLOUDY -> Color(0xFF2D3B4E)
                    SkyMood.RAIN -> Color(0xFF1B364D)
                    SkyMood.STORM -> Color(0xFF172235)
                    SkyMood.SNOW -> Color(0xFF395674)
                    SkyMood.FOG -> Color(0xFF3A4854)
                }
                WidgetPalette(
                    background = baseColor.copy(alpha = alpha),
                    cardBackground = Color(0xFFFFFFFF).copy(alpha = 0.14f),
                    pillBackground = Color(0xFFFFFFFF).copy(alpha = 0.16f),
                    primaryText = Color(0xFFFFFFFF),
                    secondaryText = Color(0xFFD5E2F2),
                    accent = Color(0xFF7DD3FC),
                    divider = Color(0x30FFFFFF)
                )
            }
        }
    }

    /**
     * Loads widget weather data, fetching LIVE from servis.mgm.gov.tr whenever internet is
     * available and the cached snapshot is missing or older than [maxCacheAgeMillis].
     * Falls back seamlessly to Room cache if offline or timed out.
     */
    suspend fun loadSnapshot(
        context: Context,
        allowLiveFetch: Boolean = true,
        maxCacheAgeMillis: Long = DEFAULT_MAX_CACHE_AGE_MILLIS
    ): WidgetSnapshot {
        val app = context.applicationContext as GokyuzuApplication
        val prefs = app.preferencesRepository.getOnce()
        val widgetCached = app.weatherRepository.getCachedWeather(prefs.widgetMerkezId)
        val ageMillis = widgetCached?.let { System.currentTimeMillis() - it.fetchedAtMillis } ?: Long.MAX_VALUE
        val weather = if (allowLiveFetch && (widgetCached == null || ageMillis > maxCacheAgeMillis)) {
            withTimeoutOrNull(8_000L) {
                app.weatherRepository.fetchWeatherForCity(prefs.widgetMerkezId).getOrNull()
            } ?: widgetCached
                ?: app.weatherRepository.getCachedWeather(prefs.activeMerkezId)
        } else {
            widgetCached ?: app.weatherRepository.getCachedWeather(prefs.activeMerkezId)
        }
        return WidgetSnapshot(weather = weather, prefs = prefs)
    }

    suspend fun refreshAndUpdateAll(context: Context) {
        val app = context.applicationContext as GokyuzuApplication
        val prefs = app.preferencesRepository.getOnce()
        app.weatherRepository.fetchWeatherForCity(prefs.widgetMerkezId)
        if (prefs.activeMerkezId != prefs.widgetMerkezId) {
            app.weatherRepository.fetchWeatherForCity(prefs.activeMerkezId)
        }
        updateAllWidgets(context)
    }

    suspend fun updateAllWidgets(context: Context) {
        val appCtx = context.applicationContext
        runCatching { CompactWeatherWidget().updateAll(appCtx) }
        runCatching { HourlyWeatherWidget().updateAll(appCtx) }
        runCatching { DailyWeatherWidget().updateAll(appCtx) }
        runCatching { TelemetryWeatherWidget().updateAll(appCtx) }
    }

    fun schedulePeriodicUpdates(
        context: Context,
        intervalMinutes: Int,
        policy: ExistingPeriodicWorkPolicy = ExistingPeriodicWorkPolicy.UPDATE
    ) {
        // WorkManager supports periodic refreshes down to 15 minutes even when the screen is off
        val safeMinutes = intervalMinutes.coerceAtLeast(15).toLong()
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(false)
            .setRequiresCharging(false)
            .setRequiresDeviceIdle(false)
            .build()

        val request = PeriodicWorkRequestBuilder<WeatherWidgetWorker>(safeMinutes, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.LINEAR, 5, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            WeatherWidgetWorker.WORK_NAME,
            policy,
            request
        )
    }

    fun enqueueImmediateRefresh(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(false)
            .setRequiresCharging(false)
            .setRequiresDeviceIdle(false)
            .build()

        val request = OneTimeWorkRequestBuilder<WeatherWidgetWorker>()
            .setConstraints(constraints)
            .setBackoffCriteria(BackoffPolicy.LINEAR, 2, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    fun requestPinWidget(context: Context, receiverClass: Class<*>): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(context, receiverClass)
        return runCatching {
            manager.requestPinAppWidget(provider, null, null)
        }.getOrDefault(false)
    }

    fun colorProvider(color: Color) = ColorProvider(color)
}

/**
 * Shared receiver base that triggers an immediate live MGM fetch and ensures periodic
 * background refresh whenever a home screen widget is placed or updated by Android.
 */
abstract class BaseWeatherWidgetReceiver : GlanceAppWidgetReceiver() {
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetSupport.schedulePeriodicUpdates(context, 15, ExistingPeriodicWorkPolicy.KEEP)
        WidgetSupport.enqueueImmediateRefresh(context)
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        WidgetSupport.enqueueImmediateRefresh(context)
    }
}

class RefreshWeatherAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        WidgetSupport.refreshAndUpdateAll(context)
    }
}
