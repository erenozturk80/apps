package com.example.data.alerts

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object WeatherNotificationHelper {

    const val CHANNEL_ID = "gokyuzu_weather_alerts"
    private const val NOTIFICATION_ID = 4201

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Hava Durumu Uyarıları",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Önümüzdeki 24 saat içinde yağmur, kar, sis veya ani sıcaklık değişimi bekleniyorsa bildirim gönderilir."
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showNextDayAlert(context: Context, report: NextDayAlertReport): Boolean {
        if (!report.shouldNotify) return false
        if (!hasNotificationPermission(context)) return false

        ensureChannel(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alertTitles = report.alerts.joinToString(", ") { it.type.titleTr }
        val hasToday = report.alerts.any { it.isToday }
        val hasTomorrow = report.alerts.any { !it.isToday }
        val scopePrefix = when {
            hasToday && hasTomorrow -> "24 Saat"
            hasToday -> "Bugün"
            else -> "Yarın"
        }
        val title = "$scopePrefix ${report.cityTitle}: $alertTitles"

        val rangeSuffix = if (report.tomorrowMin != null && report.tomorrowMax != null) {
            " (${report.tomorrowMin}° / ${report.tomorrowMax}°)"
        } else {
            ""
        }
        val bodyLines = report.alerts.joinToString("\n") { alert ->
            val ctxSuffix = alert.startContextTr?.let { " ($it)" }.orEmpty()
            "• ${alert.detailTr}$ctxSuffix"
        } + rangeSuffix
        val firstAlert = report.alerts.first()
        val firstCtxSuffix = firstAlert.startContextTr?.let { " ($it)" }.orEmpty()
        val shortSummary = firstAlert.detailTr + firstCtxSuffix + rangeSuffix

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_w_partly_cloudy)
            .setContentTitle(title)
            .setContentText(shortSummary)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyLines))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            true
        }.getOrDefault(false)
    }
}
