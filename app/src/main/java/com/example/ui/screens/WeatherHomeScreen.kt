package com.example.ui.screens

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.alerts.NextDayAlertReport
import com.example.data.model.AppPreferences
import com.example.data.model.CityStation
import com.example.data.model.DailyPoint
import com.example.data.model.FullWeatherData
import com.example.data.model.HourlyPoint
import com.example.data.model.MgmConditionMapper
import com.example.data.model.PrecipitationType
import com.example.data.model.SkyMood
import com.example.data.repository.WeatherRepository
import com.example.ui.WeatherLoadState
import com.example.ui.components.LiveHeroWeatherBadge
import com.example.ui.components.LiveWeatherBackdropEffect
import com.example.ui.theme.AnatolianAmber
import com.example.ui.theme.BreezeEmerald
import com.example.ui.theme.ManropeFont
import com.example.ui.theme.OutfitFont
import com.example.ui.theme.SkyCyan
import com.example.ui.theme.SkyGlassStroke
import com.example.ui.theme.TempCold
import com.example.ui.theme.TempHot
import com.example.ui.theme.TempMild
import com.example.ui.theme.TempWarm
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlin.math.absoluteValue
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherHomeScreen(
    weatherState: WeatherLoadState,
    preferences: AppPreferences,
    nextDayAlertReport: NextDayAlertReport?,
    savedCities: List<CityStation>,
    cachedWeatherMap: Map<Int, FullWeatherData>,
    isRefreshing: Boolean,
    isLocating: Boolean,
    onRefresh: () -> Unit,
    onSelectSavedCity: (CityStation) -> Unit,
    onOpenCities: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mood = remember(weatherState) {
        if (weatherState is WeatherLoadState.Success) {
            MgmConditionMapper.resolve(
                weatherState.data.current.conditionCode,
                WeatherRepository.isNightNow()
            ).mood
        } else {
            if (WeatherRepository.isNightNow()) SkyMood.CLEAR_NIGHT else SkyMood.CLEAR_DAY
        }
    }

    val skyBackdropRes = when (mood) {
        SkyMood.CLEAR_NIGHT -> R.drawable.img_sky_night
        SkyMood.CLOUDY, SkyMood.RAIN, SkyMood.STORM, SkyMood.SNOW, SkyMood.FOG -> R.drawable.img_sky_cloudy
        else -> R.drawable.img_sky_clear_day
    }

    val targetOverlay = when (mood) {
        SkyMood.CLEAR_NIGHT -> Triple(Color(0x55061020), Color(0x88081428), Color(0xDD071120))
        SkyMood.STORM -> Triple(Color(0x660F172A), Color(0x991E293B), Color(0xE60B1524))
        SkyMood.RAIN, SkyMood.CLOUDY, SkyMood.FOG -> Triple(Color(0x551E293B), Color(0x881E3A52), Color(0xDF0D1A2B))
        SkyMood.SNOW -> Triple(Color(0x44284361), Color(0x77365470), Color(0xDC0F1E33))
        else -> Triple(Color(0x44034378), Color(0x660A4A7C), Color(0xD80A2540))
    }
    val overlayTop by animateColorAsState(targetOverlay.first, tween(480), label = "sky_top")
    val overlayMid by animateColorAsState(targetOverlay.second, tween(480), label = "sky_mid")
    val overlayBot by animateColorAsState(targetOverlay.third, tween(480), label = "sky_bot")

    Box(modifier = modifier.fillMaxSize()) {
        Crossfade(
            targetState = skyBackdropRes,
            animationSpec = tween(480),
            label = "sky_backdrop_crossfade"
        ) { resId ->
            Image(
                painter = painterResource(id = resId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(overlayTop, overlayMid, overlayBot)))
        )
        LiveWeatherBackdropEffect(
            mood = mood,
            modifier = Modifier.fillMaxSize()
        )

        PullToRefreshBox(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            when (weatherState) {
                is WeatherLoadState.Loading -> {
                    LoadingHeroView()
                }
                is WeatherLoadState.Error -> {
                    ErrorHeroView(
                        message = weatherState.message,
                        onRetry = onRefresh,
                        onOpenCities = onOpenCities
                    )
                }
                is WeatherLoadState.Success -> {
                    WeatherContentList(
                        data = weatherState.data,
                        preferences = preferences,
                        nextDayAlertReport = nextDayAlertReport,
                        savedCities = savedCities,
                        cachedWeatherMap = cachedWeatherMap,
                        isRefreshing = isRefreshing,
                        isLocating = isLocating,
                        onRefresh = onRefresh,
                        onSelectSavedCity = onSelectSavedCity,
                        onOpenCities = onOpenCities,
                        onOpenWidgets = onOpenWidgets,
                        onOpenSettings = onOpenSettings
                    )
                }
            }
        }
    }
}

@Composable
private fun WeatherContentList(
    data: FullWeatherData,
    preferences: AppPreferences,
    nextDayAlertReport: NextDayAlertReport?,
    savedCities: List<CityStation>,
    cachedWeatherMap: Map<Int, FullWeatherData>,
    isRefreshing: Boolean,
    isLocating: Boolean,
    onRefresh: () -> Unit,
    onSelectSavedCity: (CityStation) -> Unit,
    onOpenCities: () -> Unit,
    onOpenWidgets: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val pagerCities = remember(savedCities, data.station) {
        when {
            savedCities.isEmpty() -> listOf(data.station)
            savedCities.any { it.merkezId == data.station.merkezId } -> savedCities
            else -> listOf(data.station) + savedCities
        }
    }
    val currentCityIdx = remember(pagerCities, data.station.merkezId) {
        pagerCities.indexOfFirst { it.merkezId == data.station.merkezId }.coerceAtLeast(0)
    }
    val cityCount = pagerCities.size.coerceAtLeast(1)
    val virtualPageCount = if (cityCount > 1) 10_000 else 1
    fun pageToCityIdx(page: Int): Int = ((page % cityCount) + cityCount) % cityCount
    val middleBase = (virtualPageCount / 2) - ((virtualPageCount / 2) % cityCount)
    val pagerState = rememberPagerState(
        initialPage = if (cityCount > 1) middleBase + currentCityIdx else 0,
        pageCount = { virtualPageCount }
    )
    val latestPagerCities by rememberUpdatedState(pagerCities)
    val latestCurrentId by rememberUpdatedState(data.station.merkezId)
    val latestOnSelectSavedCity by rememberUpdatedState(onSelectSavedCity)

    // Keep circular pager aligned & centered when city list changes or user picks a city from Cities screen
    LaunchedEffect(currentCityIdx, cityCount) {
        if (cityCount <= 1) return@LaunchedEffect
        val currPage = pagerState.currentPage
        if (currPage < 200 || currPage > virtualPageCount - 200) {
            val targetCenter = ((virtualPageCount / 2) / cityCount) * cityCount + currentCityIdx
            pagerState.scrollToPage(targetCenter)
        } else if (!pagerState.isScrollInProgress && pageToCityIdx(currPage) != currentCityIdx) {
            val currIdx = pageToCityIdx(currPage)
            var delta = currentCityIdx - currIdx
            if (delta > cityCount / 2) delta -= cityCount
            if (delta < -cityCount / 2) delta += cityCount
            pagerState.animateScrollToPage(
                page = (currPage + delta).coerceIn(0, virtualPageCount - 1),
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
    }

    // Switch active city cleanly once user swipe settles onto another city page
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }
            .distinctUntilChanged()
            .collect { settled ->
                val cities = latestPagerCities
                if (cities.isEmpty()) return@collect
                val mappedIdx = ((settled % cities.size) + cities.size) % cities.size
                val target = cities.getOrNull(mappedIdx) ?: return@collect
                if (target.merkezId != latestCurrentId) {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    latestOnSelectSavedCity(target)
                }
            }
    }

    val spinTransition = rememberInfiniteTransition(label = "refresh_spin")
    val spinAngle by spinTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "refresh_angle"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Top City Selector & Refresh Bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0x1EFFFFFF),
                    border = BorderStroke(1.dp, Color(0x2EFFFFFF)),
                    modifier = Modifier
                        .testTag("city_selector_pill")
                        .clickable(onClick = onOpenCities)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isLocating) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = "Konum",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        val visibleIdx = pageToCityIdx(pagerState.currentPage)
                        val activeLabel = pagerCities.getOrNull(visibleIdx)?.displayTitle
                            ?: data.station.displayTitle
                        Crossfade(
                            targetState = activeLabel,
                            animationSpec = tween(220),
                            label = "pill_city_name"
                        ) { title ->
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = null,
                            tint = Color.White.copy(alpha = 0.85f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_weather_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Hava durumunu yenile",
                        tint = Color.White,
                        modifier = Modifier.rotate(if (isRefreshing) spinAngle else 0f)
                    )
                }
            }
        }

        // Main Atmospheric Hero Carousel (native 1:1 finger-tracking HorizontalPager across saved cities)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("hero_swipe_area"),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HorizontalPager(
                    state = pagerState,
                    key = { page -> page },
                    flingBehavior = PagerDefaults.flingBehavior(
                        state = pagerState,
                        snapAnimationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    ),
                    userScrollEnabled = pagerCities.size > 1,
                    beyondViewportPageCount = 1,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val city = pagerCities[pageToCityIdx(page)]
                    val pageWeather = if (city.merkezId == data.station.merkezId) {
                        data
                    } else {
                        cachedWeatherMap[city.merkezId]
                    }
                    val pageVisual = remember(pageWeather?.current?.conditionCode) {
                        MgmConditionMapper.resolve(
                            pageWeather?.current?.conditionCode ?: "PB",
                            WeatherRepository.isNightNow()
                        )
                    }
                    val pageOffset = (
                        (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                        ).absoluteValue

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 6.dp)
                            .graphicsLayer {
                                val scale = 1f - (pageOffset * 0.08f).coerceIn(0f, 0.08f)
                                scaleX = scale
                                scaleY = scale
                                alpha = 1f - (pageOffset * 0.45f).coerceIn(0f, 0.45f)
                            },
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        LiveHeroWeatherBadge(
                            mood = pageVisual.mood,
                            iconRes = pageVisual.iconRes,
                            contentDescription = pageVisual.labelTr,
                            iconSize = 76.dp
                        )
                        Text(
                            text = pageWeather?.current?.temperature?.let { "${it.roundToInt()}°" } ?: "—°",
                            style = MaterialTheme.typography.displayLarge.copy(
                                fontSize = 84.sp,
                                lineHeight = 86.sp,
                                fontFeatureSettings = "tnum",
                                shadow = Shadow(
                                    color = Color(0x66041224),
                                    offset = Offset(0f, 4f),
                                    blurRadius = 14f
                                )
                            ),
                            color = Color.White
                        )
                        Text(
                            text = if (pageWeather != null) pageVisual.labelTr else "${city.displayTitle} yükleniyor…",
                            style = MaterialTheme.typography.titleLarge.copy(
                                shadow = Shadow(
                                    color = Color(0x55041224),
                                    offset = Offset(0f, 2f),
                                    blurRadius = 8f
                                )
                            ),
                            color = Color.White.copy(alpha = 0.96f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        // High / Low + Live Status Chips
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val hi = pageWeather?.todayMaxTemp?.let { "${it}°" } ?: "—"
                            val lo = pageWeather?.todayMinTemp?.let { "${it}°" } ?: "—"
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0x1CFFFFFF),
                                border = BorderStroke(1.dp, Color(0x28FFFFFF))
                            ) {
                                Text(
                                    text = "Y: $hi  •  D: $lo",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                            if (pageWeather != null) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (pageWeather.isFromCache) Color(0x2AF59E0B) else Color(0x2010B981),
                                    border = BorderStroke(
                                        1.dp,
                                        if (pageWeather.isFromCache) {
                                            AnatolianAmber.copy(alpha = 0.50f)
                                        } else {
                                            BreezeEmerald.copy(alpha = 0.50f)
                                        }
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(7.dp)
                                                .clip(CircleShape)
                                                .background(if (pageWeather.isFromCache) AnatolianAmber else BreezeEmerald)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = (if (pageWeather.isFromCache) "Önbellek" else "MGM Canlı") +
                                                " • ${WeatherRepository.formatTimeMillis(pageWeather.fetchedAtMillis)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0x18FFFFFF),
                                    border = BorderStroke(1.dp, Color(0x24FFFFFF))
                                ) {
                                    Text(
                                        text = city.displayTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.9f),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Fluid animated pagination dots for saved cities
                if (pagerCities.size > 1) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.testTag("hero_city_dots")
                    ) {
                        val dotCount = pagerCities.size.coerceAtMost(8)
                        val activeDotIdx = pageToCityIdx(pagerState.currentPage)
                        repeat(dotCount) { idx ->
                            val isCurrent = idx == activeDotIdx % dotCount
                            val dotWidth by animateDpAsState(
                                targetValue = if (isCurrent) 16.dp else 5.dp,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                label = "dot_width_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .height(5.dp)
                                    .width(dotWidth)
                                    .clip(CircleShape)
                                    .background(
                                        if (isCurrent) Color.White.copy(alpha = 0.94f)
                                        else Color.White.copy(alpha = 0.36f)
                                    )
                            )
                        }
                    }
                }
            }
        }

        // Next-Day Weather Alert Banner (shown strictly when rain, snow, fog, or temp swing is forecast)
        if (nextDayAlertReport != null && nextDayAlertReport.shouldNotify) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0x2CF59E0B),
                    border = BorderStroke(1.dp, AnatolianAmber.copy(alpha = 0.52f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tomorrow_alert_banner")
                        .clickable(onClick = onOpenSettings)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "24 saatlik hava uyarısı",
                            tint = Color(0xFFFEF08A),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val hasTodayAlert = nextDayAlertReport.alerts.any { it.isToday }
                            val hasTomorrowAlert = nextDayAlertReport.alerts.any { !it.isToday }
                            val scopeHeader = when {
                                hasTodayAlert && hasTomorrowAlert -> "24 saatlik hava uyarısı"
                                hasTodayAlert -> "Bugün için hava uyarısı"
                                else -> "Yarın için hava uyarısı"
                            }
                            Text(
                                text = "$scopeHeader: " +
                                    nextDayAlertReport.alerts.joinToString(", ") { it.type.titleTr },
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            nextDayAlertReport.alerts.forEach { alert ->
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = alert.detailTr,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.94f)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.testTag("alert_start_time_${alert.type.name.lowercase()}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Schedule,
                                            contentDescription = "Başlangıç saati",
                                            tint = Color(0xFFFEF08A),
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = alert.formattedStartLine(),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFamily = ManropeFont,
                                                fontWeight = FontWeight.SemiBold,
                                                fontFeatureSettings = "tnum"
                                            ),
                                            color = Color(0xFFFEF08A)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Interactive Hourly Forecast Section (Always visible below alert banner and above 5-day forecast)
        item {
            InteractiveHourlySection(
                data = data,
                onRefresh = onRefresh
            )
        }

        // Weekly Forecast Card (translucent glass, no range bars)
        if (data.daily.isNotEmpty()) {
            item {
                GlassCard(title = "Haftalık Tahmin", subtitle = "${data.daily.size} Günlük") {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        data.daily.forEachIndexed { idx, day ->
                            DailyForecastRow(day = day)
                            if (idx < data.daily.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(0.5.dp)
                                        .background(Color(0x16FFFFFF))
                                )
                            }
                        }
                    }
                }
            }
        }

        // Detailed Meteorological Telemetry Grid
        item {
            GlassCard(title = "Güncel Hava Detayları", subtitle = data.station.displayTitle) {
                val cur = data.current
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTile(
                            icon = Icons.Rounded.WaterDrop,
                            label = "Bağıl Nem",
                            value = cur.humidity?.let { "%$it" } ?: "—",
                            detail = cur.cloudinessPercent?.let { "Bulutluluk: %$it" } ?: "Anlık ölçüm",
                            modifier = Modifier.weight(1f)
                        )
                        MetricTile(
                            icon = Icons.Rounded.Air,
                            label = "Rüzgar",
                            value = preferences.windUnit.format(cur.windSpeedKmh),
                            detail = MgmConditionMapper.windDirectionLabel(cur.windDirectionDeg),
                            trailingRotation = cur.windDirectionDeg?.toFloat(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MetricTile(
                            icon = Icons.Rounded.Compress,
                            label = "Hava Basıncı",
                            value = preferences.pressureUnit.format(cur.pressureHpa),
                            detail = cur.seaLevelPressureHpa?.let {
                                "Deniz s.: ${preferences.pressureUnit.format(it)}"
                            } ?: if (cur.pressureHpa != null) {
                                "Yüzey basıncı"
                            } else {
                                "Bu konumda ölçüm yok"
                            },
                            modifier = Modifier.weight(1f)
                        )
                        if (cur.visibilityMeters != null) {
                            MetricTile(
                                icon = Icons.Outlined.Visibility,
                                label = "Görüş & Yağış",
                                value = "${String.format("%.1f", cur.visibilityMeters / 1000.0)} km",
                                detail = cur.rainTodayMm?.let {
                                    "Yağış: ${String.format("%.1f", it)} mm"
                                } ?: "Yağış kaydedilmedi",
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            MetricTile(
                                icon = Icons.Outlined.Visibility,
                                label = "Bugünkü Yağış",
                                value = cur.rainTodayMm?.let { "${String.format("%.1f", it)} mm" } ?: "—",
                                detail = if (cur.rainTodayMm != null) {
                                    "Görüş mesafesi ölçülmedi"
                                } else {
                                    "Yağış kaydedilmedi"
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    if (cur.seaTemperature != null || cur.snowHeightCm != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (cur.seaTemperature != null) {
                                MetricTile(
                                    icon = Icons.Rounded.Waves,
                                    label = "Deniz Suyu",
                                    value = "${String.format("%.1f", cur.seaTemperature)}°C",
                                    detail = "Anlık deniz ölçümü",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (cur.snowHeightCm != null) {
                                MetricTile(
                                    icon = Icons.Rounded.Cloud,
                                    label = "Kar Yüksekliği",
                                    value = "${cur.snowHeightCm} cm",
                                    detail = "Anlık kar ölçümü",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Source Attribution Footer
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0x16071120),
                border = BorderStroke(1.dp, Color(0x1FFFFFFF)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = SkyCyan,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Veri kaynağı: T.C. Meteoroloji Genel Müdürlüğü (mgm.gov.tr) web servisleri. Saatlik yağış ihtimali MGM hadise ve nem verisinden hesaplanır. Bağımsız uygulama.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GlassCard(
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0x1A081526),
        border = BorderStroke(1.dp, Color(0x26FFFFFF)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun InteractiveHourlySection(
    data: FullWeatherData,
    onRefresh: () -> Unit
) {
    // Next 24 hours starting with current hour ("Şimdi" + up to 24 upcoming hours)
    val allPoints = remember(data.fetchedAtMillis, data.hourly) {
        val nowPoint = HourlyPoint(
            timestampIso = data.current.observedAtIso.orEmpty(),
            hourLabel = "Şimdi",
            temperature = data.current.temperature?.roundToInt(),
            feelsLike = data.current.temperature?.roundToInt(),
            humidity = data.current.humidity,
            windSpeedKmh = data.current.windSpeedKmh,
            windDirectionDeg = data.current.windDirectionDeg,
            maxWindSpeedKmh = data.current.windSpeedKmh,
            conditionCode = data.current.conditionCode,
            dayLabel = "Bugün",
            isNextDay = false,
            precipMm = data.current.rainTodayMm,
            precipProbability = MgmConditionMapper.estimatePrecipitationProbability(
                code = data.current.conditionCode,
                humidity = data.current.humidity,
                precipMm = data.current.rainTodayMm
            )
        )
        (listOf(nowPoint) + data.hourly).take(25)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0x1A081526),
        border = BorderStroke(1.dp, Color(0x26FFFFFF)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("hourly_forecast_card")
    ) {
        Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Saatlik Tahmin",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 12.5.sp,
                        lineHeight = 14.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = Color.White
                )
                Text(
                    text = "24 saat",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        platformStyle = PlatformTextStyle(includeFontPadding = false)
                    ),
                    color = Color.White.copy(alpha = 0.7f)
                )
            }

            Spacer(modifier = Modifier.height(5.dp))

            if (data.hourly.isEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Saatlik MGM tahmini henüz alınamadı.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = Color.White.copy(alpha = 0.82f),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = SkyCyan.copy(alpha = 0.28f),
                        border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clickable(onClick = onRefresh)
                            .testTag("retry_hourly_button")
                    ) {
                        Text(
                            text = "Yenile",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            } else {
                // Size slots dynamically so exactly 10 hours fit cleanly on first screen without scrolling
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val slotSpacing = 2.dp
                    val visibleCount = 10
                    val computedWidth = ((maxWidth - slotSpacing * (visibleCount - 1)) / visibleCount)
                        .coerceIn(30.dp, 46.dp)

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(slotSpacing),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("hourly_swipe_row")
                    ) {
                        itemsIndexed(allPoints) { idx, point ->
                            val isDayChange = idx > 0 && point.dayLabel != allPoints[idx - 1].dayLabel
                            if (isDayChange) {
                                DayChangeDivider(dayLabel = point.dayLabel)
                            }
                            CompactHourlySlot(
                                point = point,
                                isNow = idx == 0,
                                width = computedWidth
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DayChangeDivider(dayLabel: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .width(1.5.dp)
                .height(48.dp)
                .background(
                    Brush.verticalGradient(
                        listOf(Color.Transparent, AnatolianAmber, Color.Transparent)
                    )
                )
        )
        Spacer(modifier = Modifier.width(4.dp))
        Surface(
            shape = RoundedCornerShape(6.dp),
            color = AnatolianAmber.copy(alpha = 0.28f),
            border = BorderStroke(1.dp, AnatolianAmber.copy(alpha = 0.65f))
        ) {
            Text(
                text = dayLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.5.sp,
                    lineHeight = 10.sp,
                    fontWeight = FontWeight.Bold,
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = Color(0xFFFEF08A),
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp)
            )
        }
    }
}

@Composable
private fun CompactHourlySlot(
    point: HourlyPoint,
    isNow: Boolean,
    width: androidx.compose.ui.unit.Dp
) {
    val visual = MgmConditionMapper.resolve(point.conditionCode, isNow && WeatherRepository.isNightNow())
    val precipType = MgmConditionMapper.resolvePrecipitation(point.conditionCode)
    val precipIcon = when (precipType) {
        PrecipitationType.RAIN, PrecipitationType.SHOWERS -> Icons.Rounded.WaterDrop
        PrecipitationType.STORM -> Icons.Rounded.Thunderstorm
        PrecipitationType.SNOW, PrecipitationType.SLEET -> Icons.Rounded.AcUnit
        PrecipitationType.FOG -> Icons.Rounded.Cloud
        PrecipitationType.NONE -> null
    }
    val precipTint = when (precipType) {
        PrecipitationType.RAIN, PrecipitationType.SHOWERS -> SkyCyan
        PrecipitationType.STORM -> AnatolianAmber
        PrecipitationType.SNOW, PrecipitationType.SLEET -> Color(0xFFBAE6FD)
        PrecipitationType.FOG -> Color(0xFFCBD5E1)
        PrecipitationType.NONE -> Color.White.copy(alpha = 0.45f)
    }

    val hourText = if (isNow) {
        "Şmd"
    } else {
        WeatherRepository.format24HourLabel(point.hourLabel, point.timestampIso)
    }

    val precipProb = point.precipProbability ?: MgmConditionMapper.estimatePrecipitationProbability(
        code = point.conditionCode,
        humidity = point.humidity,
        precipMm = point.precipMm
    )

    Column(
        modifier = Modifier
            .width(width)
            .clip(RoundedCornerShape(9.dp))
            .background(
                when {
                    isNow -> Color(0x2C38BDF8)
                    point.isNextDay -> Color(0x14F59E0B)
                    else -> Color(0x0EFFFFFF)
                }
            )
            .padding(vertical = 4.dp, horizontal = 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(1.5.dp)
    ) {
        Text(
            text = hourText,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 8.sp,
                lineHeight = 9.5.sp,
                letterSpacing = (-0.2).sp,
                fontWeight = if (isNow) FontWeight.Bold else FontWeight.Medium,
                fontFeatureSettings = "tnum",
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            color = if (point.isNextDay) Color(0xFFFDE68A) else Color.White.copy(alpha = if (isNow) 1f else 0.82f),
            maxLines = 1,
            softWrap = false
        )
        Image(
            painter = painterResource(id = visual.iconRes),
            contentDescription = visual.labelTr,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = point.temperature?.let { "${it}°" } ?: "—",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                lineHeight = 11.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = OutfitFont,
                fontFeatureSettings = "tnum",
                platformStyle = PlatformTextStyle(includeFontPadding = false)
            ),
            color = Color.White,
            maxLines = 1
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            if (precipIcon != null) {
                Icon(
                    imageVector = precipIcon,
                    contentDescription = precipType.shortLabel,
                    tint = precipTint,
                    modifier = Modifier.size(7.5.dp)
                )
            }
            Text(
                text = "%$precipProb",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 7.5.sp,
                    lineHeight = 9.sp,
                    letterSpacing = (-0.2).sp,
                    fontWeight = if (precipProb >= 30) FontWeight.SemiBold else FontWeight.Normal,
                    fontFeatureSettings = "tnum",
                    platformStyle = PlatformTextStyle(includeFontPadding = false)
                ),
                color = when {
                    precipProb >= 50 -> SkyCyan
                    precipProb >= 25 -> Color(0xFFBAE6FD)
                    else -> Color.White.copy(alpha = 0.58f)
                },
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun DailyForecastRow(day: DailyPoint) {
    val visual = MgmConditionMapper.resolve(day.conditionCode)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = day.dayShortLabel,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
            color = Color.White,
            modifier = Modifier.width(66.dp),
            maxLines = 1
        )
        Image(
            painter = painterResource(id = visual.iconRes),
            contentDescription = visual.labelTr,
            modifier = Modifier.size(26.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = visual.labelTr,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.78f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = day.minTemp?.let { "${it}°" } ?: "—",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = OutfitFont,
                fontWeight = FontWeight.Medium,
                fontFeatureSettings = "tnum"
            ),
            color = Color.White.copy(alpha = 0.68f),
            textAlign = TextAlign.End,
            modifier = Modifier.width(34.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = day.maxTemp?.let { "${it}°" } ?: "—",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = OutfitFont,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = Color.White,
            textAlign = TextAlign.End,
            modifier = Modifier.width(34.dp)
        )
    }
}

@Composable
private fun MetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    detail: String,
    trailingRotation: Float? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0x14FFFFFF),
        border = BorderStroke(1.dp, Color(0x1AFFFFFF)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = SkyCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f),
                        maxLines = 1
                    )
                }
                if (trailingRotation != null) {
                    Icon(
                        imageVector = Icons.Rounded.Navigation,
                        contentDescription = "Rüzgar yönü",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier
                            .size(14.dp)
                            .rotate(trailingRotation)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = OutfitFont,
                    fontFeatureSettings = "tnum"
                ),
                color = Color.White,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.68f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LoadingHeroView() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CircularProgressIndicator(
                color = SkyCyan,
                strokeWidth = 3.dp,
                modifier = Modifier.size(40.dp)
            )
            Text(
                text = "Güncel hava verileri alınıyor…",
                style = MaterialTheme.typography.bodyLarge,
                color = Color.White
            )
        }
    }
}

@Composable
private fun ErrorHeroView(
    message: String,
    onRetry: () -> Unit,
    onOpenCities: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0x550A192D),
            border = BorderStroke(1.dp, Color(0x33FFFFFF)),
            modifier = Modifier.widthIn(max = 420.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CloudOff,
                    contentDescription = null,
                    tint = AnatolianAmber,
                    modifier = Modifier.size(44.dp)
                )
                Text(
                    text = "Bağlantı Kurulamadı",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.testTag("retry_weather_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SkyCyan, contentColor = Color(0xFF041C2C))
                    ) {
                        Text("Tekrar Dene")
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0x28FFFFFF),
                        border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                        modifier = Modifier.clickable(onClick = onOpenCities)
                    ) {
                        Text(
                            text = "Şehir Seç",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    }
}
