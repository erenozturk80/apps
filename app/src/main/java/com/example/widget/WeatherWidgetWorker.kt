package com.example.widget

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.GokyuzuApplication
import com.example.data.alerts.WeatherAlertEvaluator
import com.example.data.alerts.WeatherNotificationHelper

class WeatherWidgetWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        return runCatching {
            val app = applicationContext as GokyuzuApplication
            WidgetSupport.refreshAndUpdateAll(applicationContext)

            // Evaluate strict next-day weather alerts ONLY for rain, snow, fog, or sudden temp swing
            val prefs = app.preferencesRepository.getOnce()
            if (prefs.alertsEnabled) {
                val targetWeather = app.weatherRepository.getCachedWeather(prefs.activeMerkezId)
                    ?: app.weatherRepository.getCachedWeather(prefs.widgetMerkezId)
                if (targetWeather != null) {
                    val report = WeatherAlertEvaluator.evaluateNextDay(targetWeather, prefs)
                    if (report.shouldNotify && report.dedupKey != prefs.lastAlertSentKey) {
                        val sent = WeatherNotificationHelper.showNextDayAlert(applicationContext, report)
                        if (sent) {
                            app.preferencesRepository.setLastAlertSentKey(report.dedupKey)
                        }
                    }
                }
            }

            Result.success()
        }.getOrElse {
            Result.retry()
        }
    }

    companion object {
        const val WORK_NAME = "gokyuzu_widget_periodic_refresh"
    }
}
