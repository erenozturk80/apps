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
import java.util.Locale
import kotlin.math.roundToInt

class TelemetryWeatherWidget : GlanceAppWidget() {

    companion object {
        private val SLIM_HORIZONTAL = DpSize(220.dp, 56.dp)
        private val STANDARD_4X2 = DpSize(250.dp, 110.dp)
        private val WIDE_5X2 = DpSize(330.dp, 110.dp)
    }

    override val sizeMode = SizeMode.Responsive(
        setOf(SLIM_HORIZONTAL, STANDARD_4X2, WIDE_5X2)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetSupport.loadSnapshot(context)
        provideContent {
            TelemetryWidgetContent(snapshot)
        }
    }
}

@Composable
private fun TelemetryWidgetContent(snapshot: WidgetSnapshot) {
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
                    text = "Güncel hava verileri için dokunun",
                    style = TextStyle(
                        color = WidgetSupport.colorProvider(palette.primaryText),
                        fontSize = 13.sp
                    )
                )
            }
        } else if (isSlimHorizontal) {
            // Single-row 4x1 / 5x1 horizontal telemetry strip
            Row(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(visual?.iconRes ?: R.drawable.ic_w_partly_cloudy),
                    contentDescription = visual?.labelTr ?: "Hava durumu",
                    modifier = GlanceModifier.size(28.dp)
                )
                Spacer(modifier = GlanceModifier.width(6.dp))
                Column(modifier = GlanceModifier.width(68.dp)) {
                    Text(
                        text = weather.current.temperature?.let { "${it.roundToInt()}°" } ?: "—°",
                        maxLines = 1,
                        style = TextStyle(
                            color = WidgetSupport.colorProvider(palette.primaryText),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = weather.station.shortTitle,
                        maxLines = 1,
                        style = TextStyle(
                            color = WidgetSupport.colorProvider(palette.secondaryText),
                            fontSize = 10.sp
                        )
                    )
                }

                Spacer(modifier = GlanceModifier.width(6.dp))

                Row(
                    modifier = GlanceModifier.defaultWeight(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TelemetryCell(
                        label = "Nem",
                        value = weather.current.humidity?.let { "%$it" } ?: "—",
                        palette = palette,
                        compact = true,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    TelemetryCell(
                        label = "Rüzgar",
                        value = prefs.windUnit.format(weather.current.windSpeedKmh),
                        palette = palette,
                        compact = true,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(modifier = GlanceModifier.width(4.dp))
                    TelemetryCell(
                        label = "Basınç",
                        value = prefs.pressureUnit.format(weather.current.pressureHpa),
                        palette = palette,
                        compact = true,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    if (isExtraWide) {
                        Spacer(modifier = GlanceModifier.width(4.dp))
                        TelemetryCell(
                            label = "Yön",
                            value = MgmConditionMapper.windDirectionShort(weather.current.windDirectionDeg),
                            palette = palette,
                            compact = true,
                            modifier = GlanceModifier.defaultWeight()
                        )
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
            // Standard 4x2 or Extra-Wide 5x2 panel
            val rainText = weather.current.rainTodayMm?.let {
                String.format(Locale.forLanguageTag("tr-TR"), "%.1f mm", it)
            } ?: "0.0 mm"

            Column(modifier = GlanceModifier.fillMaxSize()) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        provider = ImageProvider(visual?.iconRes ?: R.drawable.ic_w_partly_cloudy),
                        contentDescription = visual?.labelTr ?: "Hava durumu",
                        modifier = GlanceModifier.size(34.dp)
                    )
                    Spacer(modifier = GlanceModifier.width(8.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = weather.station.displayTitle,
                            maxLines = 1,
                            style = TextStyle(
                                color = WidgetSupport.colorProvider(palette.primaryText),
                                fontSize = 13.sp,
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
                                fontSize = 10.sp
                            )
                        )
                    }
                    Text(
                        text = weather.current.temperature?.let { "${it.roundToInt()}°" } ?: "—°",
                        maxLines = 1,
                        style = TextStyle(
                            color = WidgetSupport.colorProvider(palette.primaryText),
                            fontSize = 28.sp,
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

                Spacer(modifier = GlanceModifier.height(10.dp))

                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TelemetryCell(
                        label = "Nem",
                        value = weather.current.humidity?.let { "%$it" } ?: "—",
                        palette = palette,
                        compact = false,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    TelemetryCell(
                        label = "Rüzgar",
                        value = prefs.windUnit.format(weather.current.windSpeedKmh),
                        palette = palette,
                        compact = false,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    TelemetryCell(
                        label = "Basınç",
                        value = prefs.pressureUnit.format(weather.current.pressureHpa),
                        palette = palette,
                        compact = false,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    TelemetryCell(
                        label = "Yön",
                        value = MgmConditionMapper.windDirectionShort(weather.current.windDirectionDeg),
                        palette = palette,
                        compact = false,
                        modifier = GlanceModifier.defaultWeight()
                    )
                    if (isExtraWide) {
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        TelemetryCell(
                            label = "Yağış",
                            value = rainText,
                            palette = palette,
                            compact = false,
                            modifier = GlanceModifier.defaultWeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryCell(
    label: String,
    value: String,
    palette: WidgetPalette,
    compact: Boolean,
    modifier: GlanceModifier = GlanceModifier
) {
    Column(
        modifier = modifier
            .cornerRadius(14.dp)
            .background(palette.cardBackground)
            .padding(
                vertical = if (compact) 5.dp else 8.dp,
                horizontal = if (compact) 4.dp else 6.dp
            ),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            maxLines = 1,
            style = TextStyle(
                color = WidgetSupport.colorProvider(palette.secondaryText),
                fontSize = if (compact) 9.sp else 10.sp
            )
        )
        Spacer(modifier = GlanceModifier.height(if (compact) 1.dp else 2.dp))
        Text(
            text = value,
            maxLines = 1,
            style = TextStyle(
                color = WidgetSupport.colorProvider(palette.primaryText),
                fontSize = if (compact) 11.sp else 12.sp,
                fontWeight = FontWeight.Bold
            )
        )
    }
}

class TelemetryWeatherWidgetReceiver : BaseWeatherWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TelemetryWeatherWidget()
}
