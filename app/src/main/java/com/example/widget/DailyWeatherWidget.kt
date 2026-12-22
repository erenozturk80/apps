package com.example.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.example.MainActivity
import com.example.R
import com.example.data.model.MgmConditionMapper
import com.example.data.repository.WeatherRepository
import kotlin.math.roundToInt

class DailyWeatherWidget : GlanceAppWidget() {

    companion object {
        private val HORIZONTAL_COMPACT = DpSize(220.dp, 110.dp)
        private val STANDARD_4X3 = DpSize(250.dp, 180.dp)
        private val WIDE_5X3 = DpSize(330.dp, 180.dp)
    }

    override val sizeMode = SizeMode.Responsive(
        setOf(HORIZONTAL_COMPACT, STANDARD_4X3, WIDE_5X3)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetSupport.loadSnapshot(context)
        provideContent {
            DailyWidgetContent(snapshot)
        }
    }
}

@Composable
private fun DailyWidgetContent(snapshot: WidgetSnapshot) {
    val weather = snapshot.weather
    val prefs = snapshot.prefs
    val palette = WidgetSupport.buildPalette(prefs, weather)
    val size = LocalSize.current
    val isHorizontalStrip = size.height < 155.dp
    val isExtraWide = size.width >= 315.dp

    val visual = weather?.let {
        MgmConditionMapper.resolve(it.current.conditionCode, WeatherRepository.isNightNow())
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(palette.background)
            .clickable(actionStartActivity<MainActivity>())
            .padding(14.dp)
    ) {
        if (weather == null) {
            Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Haftalık MGM tahmini için dokunun",
                    style = TextStyle(
                        color = WidgetSupport.colorProvider(palette.primaryText),
                        fontSize = 13.sp
                    )
                )
            }
        } else if (isHorizontalStrip) {
            // Horizontal multi-day column layout for 4x2 / 5x2 sizes
            val dayCount = if (isExtraWide) 6 else 5
            val days = weather.daily.take(dayCount)

            Column(modifier = GlanceModifier.fillMaxSize()) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = weather.station.displayTitle,
                        maxLines = 1,
                        modifier = GlanceModifier.defaultWeight(),
                        style = TextStyle(
                            color = WidgetSupport.colorProvider(palette.primaryText),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "${weather.current.temperature?.let { "${it.roundToInt()}°" } ?: "—°"} • ${visual?.labelTr.orEmpty()}",
                        maxLines = 1,
                        style = TextStyle(
                            color = WidgetSupport.colorProvider(palette.secondaryText),
                            fontSize = 11.sp
                        )
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Image(
                        provider = ImageProvider(R.drawable.ic_w_refresh),
                        contentDescription = "Yenile",
                        modifier = GlanceModifier
                            .size(18.dp)
                            .clickable(actionRunCallback<RefreshWeatherAction>())
                            .padding(2.dp)
                    )
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                if (days.isEmpty()) {
                    Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Tahmin verisi bekleniyor",
                            style = TextStyle(
                                color = WidgetSupport.colorProvider(palette.secondaryText),
                                fontSize = 11.sp
                            )
                        )
                    }
                } else {
                    Row(
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .cornerRadius(16.dp)
                            .background(palette.cardBackground)
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        days.forEach { day ->
                            val dayVisual = MgmConditionMapper.resolve(day.conditionCode)
                            Column(
                                modifier = GlanceModifier.defaultWeight(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = day.dayShortLabel,
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = WidgetSupport.colorProvider(palette.primaryText),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                                Spacer(modifier = GlanceModifier.height(4.dp))
                                Image(
                                    provider = ImageProvider(dayVisual.iconRes),
                                    contentDescription = dayVisual.labelTr,
                                    modifier = GlanceModifier.size(22.dp)
                                )
                                Spacer(modifier = GlanceModifier.height(4.dp))
                                Text(
                                    text = "${day.maxTemp?.let { "$it°" } ?: "—"} / ${day.minTemp?.let { "$it°" } ?: "—"}",
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = WidgetSupport.colorProvider(palette.secondaryText),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        } else {
            // Vertical list layout (4x3 / 5x3) with extra humidity detail when stretched wide
            val days = weather.daily.take(6)

            Column(modifier = GlanceModifier.fillMaxSize()) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = weather.station.displayTitle,
                            maxLines = 1,
                            style = TextStyle(
                                color = WidgetSupport.colorProvider(palette.primaryText),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = visual?.labelTr.orEmpty() +
                                if (prefs.widgetShowAttribution) {
                                    " • MGM ${WeatherRepository.formatTimeMillis(weather.fetchedAtMillis)}"
                                } else {
                                    ""
                                },
                            maxLines = 1,
                            style = TextStyle(
                                color = WidgetSupport.colorProvider(palette.secondaryText),
                                fontSize = 11.sp
                            )
                        )
                    }
                    Text(
                        text = weather.current.temperature?.let { "${it.roundToInt()}°" } ?: "—°",
                        maxLines = 1,
                        style = TextStyle(
                            color = WidgetSupport.colorProvider(palette.primaryText),
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Image(
                        provider = ImageProvider(R.drawable.ic_w_refresh),
                        contentDescription = "Yenile",
                        modifier = GlanceModifier
                            .size(20.dp)
                            .clickable(actionRunCallback<RefreshWeatherAction>())
                            .padding(2.dp)
                    )
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(palette.divider)
                ) {}

                Spacer(modifier = GlanceModifier.height(6.dp))

                if (days.isEmpty()) {
                    Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = "Haftalık tahmin bulunamadı",
                            style = TextStyle(
                                color = WidgetSupport.colorProvider(palette.secondaryText),
                                fontSize = 12.sp
                            )
                        )
                    }
                } else {
                    Column(
                        modifier = GlanceModifier.fillMaxSize(),
                        verticalAlignment = Alignment.Top
                    ) {
                        days.forEach { day ->
                            val dayVisual = MgmConditionMapper.resolve(day.conditionCode)
                            Row(
                                modifier = GlanceModifier
                                    .fillMaxWidth()
                                    .defaultWeight(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = day.dayShortLabel,
                                    maxLines = 1,
                                    modifier = GlanceModifier.width(60.dp),
                                    style = TextStyle(
                                        color = WidgetSupport.colorProvider(palette.primaryText),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                )
                                Image(
                                    provider = ImageProvider(dayVisual.iconRes),
                                    contentDescription = dayVisual.labelTr,
                                    modifier = GlanceModifier.size(20.dp)
                                )
                                Spacer(modifier = GlanceModifier.width(8.dp))
                                Text(
                                    text = dayVisual.labelTr,
                                    maxLines = 1,
                                    modifier = GlanceModifier.defaultWeight(),
                                    style = TextStyle(
                                        color = WidgetSupport.colorProvider(palette.secondaryText),
                                        fontSize = 11.sp
                                    )
                                )
                                if (isExtraWide && day.maxHumidity != null) {
                                    Text(
                                        text = "%${day.maxHumidity}",
                                        maxLines = 1,
                                        modifier = GlanceModifier.width(36.dp),
                                        style = TextStyle(
                                            color = WidgetSupport.colorProvider(palette.accent),
                                            fontSize = 11.sp
                                        )
                                    )
                                }
                                Text(
                                    text = day.minTemp?.let { "${it}°" } ?: "—",
                                    maxLines = 1,
                                    modifier = GlanceModifier.width(30.dp),
                                    style = TextStyle(
                                        color = WidgetSupport.colorProvider(palette.secondaryText),
                                        fontSize = 12.sp
                                    )
                                )
                                Text(
                                    text = day.maxTemp?.let { "${it}°" } ?: "—",
                                    maxLines = 1,
                                    modifier = GlanceModifier.width(30.dp),
                                    style = TextStyle(
                                        color = WidgetSupport.colorProvider(palette.primaryText),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

class DailyWeatherWidgetReceiver : BaseWeatherWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DailyWeatherWidget()
}
