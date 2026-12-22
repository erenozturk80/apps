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

class HourlyWeatherWidget : GlanceAppWidget() {

    companion object {
        private val SLIM_HORIZONTAL = DpSize(200.dp, 56.dp)
        private val STANDARD_4X2 = DpSize(250.dp, 110.dp)
        private val WIDE_5X2 = DpSize(330.dp, 110.dp)
    }

    override val sizeMode = SizeMode.Responsive(
        setOf(SLIM_HORIZONTAL, STANDARD_4X2, WIDE_5X2)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetSupport.loadSnapshot(context)
        provideContent {
            HourlyWidgetContent(snapshot)
        }
    }
}

@Composable
private fun HourlyWidgetContent(snapshot: WidgetSnapshot) {
    val weather = snapshot.weather
    val prefs = snapshot.prefs
    val palette = WidgetSupport.buildPalette(prefs, weather)
    val size = LocalSize.current
    val isSlimHorizontal = size.height < 96.dp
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
            .padding(
                horizontal = 14.dp,
                vertical = if (isSlimHorizontal) 8.dp else 12.dp
            )
    ) {
        if (weather == null) {
            Box(modifier = GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "Saatlik tahmin için uygulamayı açın",
                    style = TextStyle(
                        color = WidgetSupport.colorProvider(palette.primaryText),
                        fontSize = 13.sp
                    )
                )
            }
        } else if (isSlimHorizontal) {
            // Single-row 4x1 / 5x1 horizontal bar mode
            val slotCount = if (isExtraWide) 5 else 4
            val slots = weather.hourly.take(slotCount)
            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = GlanceModifier.width(if (isExtraWide) 84.dp else 74.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = weather.current.temperature?.let { "${it.roundToInt()}°" } ?: "—°",
                            maxLines = 1,
                            style = TextStyle(
                                color = WidgetSupport.colorProvider(palette.primaryText),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(modifier = GlanceModifier.width(4.dp))
                        Image(
                            provider = ImageProvider(visual?.iconRes ?: R.drawable.ic_w_partly_cloudy),
                            contentDescription = visual?.labelTr ?: "Hava durumu",
                            modifier = GlanceModifier.size(20.dp)
                        )
                    }
                    Text(
                        text = weather.station.shortTitle,
                        maxLines = 1,
                        style = TextStyle(
                            color = WidgetSupport.colorProvider(palette.secondaryText),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }

                Spacer(modifier = GlanceModifier.width(6.dp))

                Row(
                    modifier = GlanceModifier
                        .defaultWeight()
                        .cornerRadius(14.dp)
                        .background(palette.cardBackground)
                        .padding(vertical = 5.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (slots.isEmpty()) {
                        Box(
                            modifier = GlanceModifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Saatlik veri bekleniyor",
                                style = TextStyle(
                                    color = WidgetSupport.colorProvider(palette.secondaryText),
                                    fontSize = 10.sp
                                )
                            )
                        }
                    } else {
                        slots.forEach { slot ->
                            val slotVisual = MgmConditionMapper.resolve(slot.conditionCode)
                            Column(
                                modifier = GlanceModifier.defaultWeight(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = WeatherRepository.format24HourLabel(slot.hourLabel, slot.timestampIso),
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = WidgetSupport.colorProvider(palette.secondaryText),
                                        fontSize = 9.sp
                                    )
                                )
                                Image(
                                    provider = ImageProvider(slotVisual.iconRes),
                                    contentDescription = slotVisual.labelTr,
                                    modifier = GlanceModifier.size(18.dp)
                                )
                                Text(
                                    text = slot.temperature?.let { "${it}°" } ?: "—",
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = WidgetSupport.colorProvider(palette.primaryText),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = GlanceModifier.width(6.dp))

                Image(
                    provider = ImageProvider(R.drawable.ic_w_refresh),
                    contentDescription = "Yenile",
                    modifier = GlanceModifier
                        .size(20.dp)
                        .clickable(actionRunCallback<RefreshWeatherAction>())
                        .padding(2.dp)
                )
            }
        } else {
            // Standard 4x2 or Extra-Wide 5x2/6x2 layout
            val slotCount = if (isExtraWide) 6 else 5
            val slots = weather.hourly.take(slotCount)
            val hi = weather.todayMaxTemp?.let { "${it}°" } ?: "—"
            val lo = weather.todayMinTemp?.let { "${it}°" } ?: "—"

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
                    if (prefs.widgetShowAttribution) {
                        Text(
                            text = "MGM • ${WeatherRepository.formatTimeMillis(weather.fetchedAtMillis)}",
                            maxLines = 1,
                            style = TextStyle(
                                color = WidgetSupport.colorProvider(palette.secondaryText),
                                fontSize = 10.sp
                            )
                        )
                        Spacer(modifier = GlanceModifier.width(6.dp))
                    }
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

                Row(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left current highlight
                    Column(
                        modifier = GlanceModifier.width(if (isExtraWide) 92.dp else 82.dp),
                        horizontalAlignment = Alignment.Start,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = weather.current.temperature?.let { "${it.roundToInt()}°" } ?: "—°",
                                maxLines = 1,
                                style = TextStyle(
                                    color = WidgetSupport.colorProvider(palette.primaryText),
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Spacer(modifier = GlanceModifier.width(4.dp))
                            Image(
                                provider = ImageProvider(visual?.iconRes ?: R.drawable.ic_w_partly_cloudy),
                                contentDescription = visual?.labelTr ?: "Hava durumu",
                                modifier = GlanceModifier.size(24.dp)
                            )
                        }
                        Text(
                            text = visual?.labelTr.orEmpty(),
                            maxLines = 1,
                            style = TextStyle(
                                color = WidgetSupport.colorProvider(palette.secondaryText),
                                fontSize = 11.sp
                            )
                        )
                        Text(
                            text = "Y:$hi D:$lo",
                            maxLines = 1,
                            style = TextStyle(
                                color = WidgetSupport.colorProvider(palette.accent),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }

                    Spacer(modifier = GlanceModifier.width(6.dp))

                    // Hourly forecast strip
                    Row(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .cornerRadius(16.dp)
                            .background(palette.cardBackground)
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (slots.isEmpty()) {
                            Box(
                                modifier = GlanceModifier.fillMaxWidth(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Saatlik tahmin yükleniyor",
                                    style = TextStyle(
                                        color = WidgetSupport.colorProvider(palette.secondaryText),
                                        fontSize = 11.sp
                                    )
                                )
                            }
                        } else {
                            slots.forEach { slot ->
                                val slotVisual = MgmConditionMapper.resolve(slot.conditionCode)
                                Column(
                                    modifier = GlanceModifier.defaultWeight(),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = WeatherRepository.format24HourLabel(slot.hourLabel, slot.timestampIso),
                                        maxLines = 1,
                                        style = TextStyle(
                                            color = WidgetSupport.colorProvider(palette.secondaryText),
                                            fontSize = 10.sp
                                        )
                                    )
                                    Spacer(modifier = GlanceModifier.height(4.dp))
                                    Image(
                                        provider = ImageProvider(slotVisual.iconRes),
                                        contentDescription = slotVisual.labelTr,
                                        modifier = GlanceModifier.size(22.dp)
                                    )
                                    Spacer(modifier = GlanceModifier.height(4.dp))
                                    Text(
                                        text = slot.temperature?.let { "${it}°" } ?: "—",
                                        maxLines = 1,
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
}

class HourlyWeatherWidgetReceiver : BaseWeatherWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = HourlyWeatherWidget()
}
