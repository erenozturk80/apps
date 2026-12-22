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
import com.example.data.model.FullWeatherData
import com.example.data.model.MgmConditionMapper
import com.example.data.repository.WeatherRepository
import kotlin.math.roundToInt

class CompactWeatherWidget : GlanceAppWidget() {

    companion object {
        private val COMPACT_SIZE = DpSize(120.dp, 110.dp)
        private val WIDE_SLIM_SIZE = DpSize(220.dp, 56.dp)
        private val WIDE_EXPANDED_SIZE = DpSize(250.dp, 110.dp)
    }

    override val sizeMode = SizeMode.Responsive(
        setOf(COMPACT_SIZE, WIDE_SLIM_SIZE, WIDE_EXPANDED_SIZE)
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = WidgetSupport.loadSnapshot(context)
        provideContent {
            CompactWidgetContent(snapshot)
        }
    }
}

@Composable
private fun CompactWidgetContent(snapshot: WidgetSnapshot) {
    val weather = snapshot.weather
    val prefs = snapshot.prefs
    val palette = WidgetSupport.buildPalette(prefs, weather)
    val size = LocalSize.current
    val isWideSlim = size.width >= 200.dp && size.height < 96.dp
    val isWideExpanded = size.width >= 235.dp && size.height >= 96.dp

    val visual = weather?.let {
        MgmConditionMapper.resolve(it.current.conditionCode, WeatherRepository.isNightNow())
    }

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(palette.background)
            .clickable(actionStartActivity<MainActivity>())
            .padding(horizontal = if (isWideSlim) 14.dp else 14.dp, vertical = if (isWideSlim) 8.dp else 12.dp)
    ) {
        if (weather == null) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Gökyüzü",
                    style = TextStyle(
                        color = WidgetSupport.colorProvider(palette.primaryText),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.height(4.dp))
                Text(
                    text = "Veri için dokunun",
                    style = TextStyle(
                        color = WidgetSupport.colorProvider(palette.secondaryText),
                        fontSize = 12.sp
                    )
                )
            }
        } else if (isWideSlim) {
            CompactHorizontalSlimLayout(
                weather = weather,
                snapshot = snapshot,
                palette = palette,
                visual = visual
            )
        } else if (isWideExpanded) {
            CompactHorizontalExpandedLayout(
                weather = weather,
                snapshot = snapshot,
                palette = palette,
                visual = visual
            )
        } else {
            CompactSquareLayout(
                weather = weather,
                snapshot = snapshot,
                palette = palette,
                visual = visual
            )
        }
    }
}

@Composable
private fun CompactHorizontalSlimLayout(
    weather: FullWeatherData,
    snapshot: WidgetSnapshot,
    palette: WidgetPalette,
    visual: com.example.data.model.WeatherVisual?
) {
    val prefs = snapshot.prefs
    val hi = weather.todayMaxTemp?.let { "${it}°" } ?: "—"
    val lo = weather.todayMinTemp?.let { "${it}°" } ?: "—"

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            provider = ImageProvider(visual?.iconRes ?: R.drawable.ic_w_partly_cloudy),
            contentDescription = visual?.labelTr ?: "Hava durumu",
            modifier = GlanceModifier.size(34.dp)
        )
        Spacer(modifier = GlanceModifier.width(10.dp))
        Text(
            text = weather.current.temperature?.let { "${it.roundToInt()}°" } ?: "—°",
            maxLines = 1,
            style = TextStyle(
                color = WidgetSupport.colorProvider(palette.primaryText),
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold
            )
        )
        Spacer(modifier = GlanceModifier.width(12.dp))
        Column(
            modifier = GlanceModifier.defaultWeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = weather.station.shortTitle,
                maxLines = 1,
                style = TextStyle(
                    color = WidgetSupport.colorProvider(palette.primaryText),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = "${visual?.labelTr.orEmpty()} • Y:$hi D:$lo",
                maxLines = 1,
                style = TextStyle(
                    color = WidgetSupport.colorProvider(palette.secondaryText),
                    fontSize = 11.sp
                )
            )
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        Column(
            horizontalAlignment = Alignment.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = GlanceModifier
                    .cornerRadius(10.dp)
                    .background(palette.pillBackground)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = weather.current.humidity?.let { "Nem %$it" }
                        ?: prefs.windUnit.format(weather.current.windSpeedKmh),
                    maxLines = 1,
                    style = TextStyle(
                        color = WidgetSupport.colorProvider(palette.primaryText),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
            if (prefs.widgetShowAttribution) {
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = "MGM • ${WeatherRepository.formatTimeMillis(weather.fetchedAtMillis)}",
                    maxLines = 1,
                    style = TextStyle(
                        color = WidgetSupport.colorProvider(palette.secondaryText),
                        fontSize = 9.sp
                    )
                )
            }
        }
        Spacer(modifier = GlanceModifier.width(6.dp))
        Image(
            provider = ImageProvider(R.drawable.ic_w_refresh),
            contentDescription = "Yenile",
            modifier = GlanceModifier
                .size(22.dp)
                .clickable(actionRunCallback<RefreshWeatherAction>())
                .padding(3.dp)
        )
    }
}

@Composable
private fun CompactHorizontalExpandedLayout(
    weather: FullWeatherData,
    snapshot: WidgetSnapshot,
    palette: WidgetPalette,
    visual: com.example.data.model.WeatherVisual?
) {
    val prefs = snapshot.prefs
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

        Spacer(modifier = GlanceModifier.defaultWeight())

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = GlanceModifier.defaultWeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    provider = ImageProvider(visual?.iconRes ?: R.drawable.ic_w_partly_cloudy),
                    contentDescription = visual?.labelTr ?: "Hava durumu",
                    modifier = GlanceModifier.size(44.dp)
                )
                Spacer(modifier = GlanceModifier.width(10.dp))
                Column {
                    Text(
                        text = weather.current.temperature?.let { "${it.roundToInt()}°" } ?: "—°",
                        maxLines = 1,
                        style = TextStyle(
                            color = WidgetSupport.colorProvider(palette.primaryText),
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = visual?.labelTr.orEmpty(),
                        maxLines = 1,
                        style = TextStyle(
                            color = WidgetSupport.colorProvider(palette.secondaryText),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    )
                }
            }

            Column(
                modifier = GlanceModifier
                    .cornerRadius(14.dp)
                    .background(palette.cardBackground)
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = "Y:$hi   D:$lo",
                    maxLines = 1,
                    style = TextStyle(
                        color = WidgetSupport.colorProvider(palette.primaryText),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = GlanceModifier.height(2.dp))
                Text(
                    text = "Nem ${weather.current.humidity?.let { "%$it" } ?: "—"}",
                    maxLines = 1,
                    style = TextStyle(
                        color = WidgetSupport.colorProvider(palette.secondaryText),
                        fontSize = 10.sp
                    )
                )
                Text(
                    text = prefs.windUnit.format(weather.current.windSpeedKmh),
                    maxLines = 1,
                    style = TextStyle(
                        color = WidgetSupport.colorProvider(palette.accent),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }
        }
    }
}

@Composable
private fun CompactSquareLayout(
    weather: FullWeatherData,
    snapshot: WidgetSnapshot,
    palette: WidgetPalette,
    visual: com.example.data.model.WeatherVisual?
) {
    val prefs = snapshot.prefs
    Column(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.Top
    ) {
        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = weather.station.shortTitle,
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
                style = TextStyle(
                    color = WidgetSupport.colorProvider(palette.primaryText),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Image(
                provider = ImageProvider(R.drawable.ic_w_refresh),
                contentDescription = "Yenile",
                modifier = GlanceModifier
                    .size(20.dp)
                    .clickable(actionRunCallback<RefreshWeatherAction>())
                    .padding(2.dp)
            )
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        Row(
            modifier = GlanceModifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = weather.current.temperature?.let { "${it.roundToInt()}°" } ?: "—°",
                maxLines = 1,
                style = TextStyle(
                    color = WidgetSupport.colorProvider(palette.primaryText),
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(modifier = GlanceModifier.width(8.dp))
            Image(
                provider = ImageProvider(visual?.iconRes ?: R.drawable.ic_w_partly_cloudy),
                contentDescription = visual?.labelTr ?: "Hava durumu",
                modifier = GlanceModifier.size(38.dp)
            )
        }

        Spacer(modifier = GlanceModifier.defaultWeight())

        Column(modifier = GlanceModifier.fillMaxWidth()) {
            Text(
                text = visual?.labelTr.orEmpty(),
                maxLines = 1,
                style = TextStyle(
                    color = WidgetSupport.colorProvider(palette.primaryText),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            )
            Spacer(modifier = GlanceModifier.height(2.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val hi = weather.todayMaxTemp?.let { "${it}°" } ?: "—"
                val lo = weather.todayMinTemp?.let { "${it}°" } ?: "—"
                Text(
                    text = "Y:$hi  D:$lo",
                    maxLines = 1,
                    style = TextStyle(
                        color = WidgetSupport.colorProvider(palette.secondaryText),
                        fontSize = 11.sp
                    ),
                    modifier = GlanceModifier.defaultWeight()
                )
                if (prefs.widgetShowAttribution) {
                    Text(
                        text = WeatherRepository.formatTimeMillis(weather.fetchedAtMillis),
                        maxLines = 1,
                        style = TextStyle(
                            color = WidgetSupport.colorProvider(palette.accent),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

class CompactWeatherWidgetReceiver : BaseWeatherWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CompactWeatherWidget()
}
