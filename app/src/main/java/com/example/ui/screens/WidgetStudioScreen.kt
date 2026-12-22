package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.ViewQuilt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.AppPreferences
import com.example.data.model.CityStation
import com.example.data.model.FullWeatherData
import com.example.data.model.MgmConditionMapper
import com.example.data.model.WidgetThemeStyle
import com.example.data.repository.WeatherRepository
import com.example.ui.theme.OutfitFont
import com.example.ui.theme.SkyCyan
import com.example.widget.CompactWeatherWidgetReceiver
import com.example.widget.DailyWeatherWidgetReceiver
import com.example.widget.HourlyWeatherWidgetReceiver
import com.example.widget.TelemetryWeatherWidgetReceiver
import com.example.widget.WidgetPalette
import com.example.widget.WidgetSupport
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WidgetStudioScreen(
    preferences: AppPreferences,
    savedCities: List<CityStation>,
    previewWeather: FullWeatherData?,
    isRefreshing: Boolean,
    onSelectWidgetCity: (Int, String) -> Unit,
    onSelectTheme: (WidgetThemeStyle) -> Unit,
    onChangeOpacity: (Int) -> Unit,
    onToggleAttribution: (Boolean) -> Unit,
    onRefreshAllWidgets: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = WidgetSupport.buildPalette(preferences, previewWeather)
    var wideHorizontalPreview by rememberSaveable { mutableStateOf(false) }

    fun pinWidget(receiver: Class<*>, label: String) {
        val launched = WidgetSupport.requestPinWidget(context, receiver)
        if (launched) {
            onShowMessage("$label ekleme penceresi açıldı.")
        } else {
            onShowMessage("Ana ekrana uzun basıp Widget'lar bölümünden \"$label\" widget'ını ekleyin.")
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .widthIn(max = 680.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Isobar Header Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_widget_studio_bg),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xDD071426), Color(0x660B2545))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Widget Merkezi",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Yatay ve dikey boyutlandırılabilen 4 modern ana ekran widget'ı",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0x3838BDF8),
                        border = BorderStroke(1.dp, SkyCyan.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Otomatik yenileme: ${preferences.refreshIntervalMinutes} dk",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }

        // Customization Controls Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Widget Görünümü & Konum",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // City picker row
                    if (savedCities.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(savedCities, key = { "wcity_${it.merkezId}" }) { city ->
                                val selected = city.merkezId == preferences.widgetMerkezId
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectWidgetCity(city.merkezId, city.displayTitle) },
                                    label = { Text(city.shortTitle) },
                                    leadingIcon = if (selected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.LocationOn,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    } else {
                                        null
                                    }
                                )
                            }
                        }
                    }

                    // Theme chips
                    Text(
                        text = "Tema Stili",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(WidgetThemeStyle.entries) { style ->
                            FilterChip(
                                selected = preferences.widgetTheme == style,
                                onClick = { onSelectTheme(style) },
                                label = { Text(style.displayName) },
                                modifier = Modifier.testTag("widget_theme_${style.key}")
                            )
                        }
                    }

                    // Responsive horizontal vs standard preview toggle
                    Text(
                        text = "Önizleme Düzeni (Yatay Uyum)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !wideHorizontalPreview,
                            onClick = { wideHorizontalPreview = false },
                            label = { Text("Standart") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.ViewQuilt,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("widget_preview_standard")
                        )
                        FilterChip(
                            selected = wideHorizontalPreview,
                            onClick = { wideHorizontalPreview = true },
                            label = { Text("Yatay Geniş (4×1 / 5×2)") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.ViewColumn,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("widget_preview_horizontal")
                        )
                    }

                    // Opacity slider
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Arka Plan Opaklığı",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "%${preferences.widgetOpacityPercent}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = OutfitFont,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = preferences.widgetOpacityPercent.toFloat(),
                            onValueChange = { onChangeOpacity(it.roundToInt()) },
                            valueRange = 30f..100f
                        )
                    }

                    // MGM Attribution toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "MGM kaynak ve saat bilgisini göster",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Widget üzerinde İstanbul saati ve kaynak etiketi",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = preferences.widgetShowAttribution,
                            onCheckedChange = onToggleAttribution,
                            modifier = Modifier.testTag("widget_attribution_switch")
                        )
                    }

                    Button(
                        onClick = onRefreshAllWidgets,
                        enabled = !isRefreshing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_all_widgets_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isRefreshing) "Güncelleniyor..." else "Tüm Widget'ları Şimdi Güncelle")
                    }
                }
            }
        }

        // Preview 1: Compact (2x2 <-> 4x1/4x2 horizontal)
        item {
            WidgetShowcaseCard(
                title = "Anlık Durum",
                sizeBadge = if (wideHorizontalPreview) "4 × 1 Yatay" else "2×2 ↔ 4×1 Yatay",
                description = "Ana ekranda yatay uzattığınızda ince şeride, kare bıraktığınızda kompakt karta dönüşür.",
                testTag = "pin_widget_compact",
                onPin = { pinWidget(CompactWeatherWidgetReceiver::class.java, "Anlık Durum") }
            ) {
                AnimatedContent(
                    targetState = wideHorizontalPreview,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "compact_preview_mode"
                ) { isWide ->
                    if (isWide) {
                        CompactHorizontalPreview(
                            weather = previewWeather,
                            prefs = preferences,
                            palette = palette,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            CompactSquarePreview(
                                weather = previewWeather,
                                prefs = preferences,
                                palette = palette,
                                modifier = Modifier
                                    .width(174.dp)
                                    .height(158.dp)
                            )
                        }
                    }
                }
            }
        }

        // Preview 2: Hourly (4x2 <-> 4x1 / 5x1 / 5x2 horizontal)
        item {
            WidgetShowcaseCard(
                title = "Saatlik Akış",
                sizeBadge = if (wideHorizontalPreview) "5 × 1 Şerit" else "4×2 ↔ 5×1 Yatay",
                description = "Yatay genişletmede 6 saatlik akışa çıkar, dikey küçültmede tek satır şeride sığar.",
                testTag = "pin_widget_hourly",
                onPin = { pinWidget(HourlyWeatherWidgetReceiver::class.java, "Saatlik Akış") }
            ) {
                AnimatedContent(
                    targetState = wideHorizontalPreview,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "hourly_preview_mode"
                ) { isWide ->
                    HourlyPreview(
                        weather = previewWeather,
                        prefs = preferences,
                        palette = palette,
                        isHorizontalSlim = isWide,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Preview 3: Telemetry Panel (4x2 <-> 4x1 / 5x2 horizontal)
        item {
            WidgetShowcaseCard(
                title = "Detaylı Hava Paneli",
                sizeBadge = if (wideHorizontalPreview) "5 × 1 Veri" else "4×2 ↔ 5×1 Yatay",
                description = "Nem, rüzgar, basınç, yön ve geniş modda yağış verilerini tek bakışta izleyin.",
                testTag = "pin_widget_telemetry",
                onPin = { pinWidget(TelemetryWeatherWidgetReceiver::class.java, "Detaylı Hava Paneli") }
            ) {
                AnimatedContent(
                    targetState = wideHorizontalPreview,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "telemetry_preview_mode"
                ) { isWide ->
                    TelemetryPreview(
                        weather = previewWeather,
                        prefs = preferences,
                        palette = palette,
                        isHorizontalSlim = isWide,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Preview 4: Weekly / Multi-day Forecast (4x3 <-> 4x2 / 5x2 horizontal columns)
        item {
            WidgetShowcaseCard(
                title = "Haftalık Tahmin",
                sizeBadge = if (wideHorizontalPreview) "5 × 2 Sütun" else "4×3 ↔ 5×2 Yatay",
                description = "Dikeyde 6 günlük liste, yatay küçültmede yan yana gün sütunları olarak uyum sağlar.",
                testTag = "pin_widget_daily",
                onPin = { pinWidget(DailyWeatherWidgetReceiver::class.java, "Haftalık Tahmin") }
            ) {
                AnimatedContent(
                    targetState = wideHorizontalPreview,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "daily_preview_mode"
                ) { isWide ->
                    DailyPreview(
                        weather = previewWeather,
                        prefs = preferences,
                        palette = palette,
                        isHorizontalColumns = isWide,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun WidgetShowcaseCard(
    title: String,
    sizeBadge: String,
    description: String,
    testTag: String,
    onPin: () -> Unit,
    previewContent: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = sizeBadge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Wallpaper preview backdrop
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF1D4E89), Color(0xFF0B132B), Color(0xFF1C7293))
                        )
                    )
                    .padding(14.dp)
            ) {
                previewContent()
            }

            Button(
                onClick = onPin,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(testTag),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.AddToHomeScreen,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Ana Ekrana Ekle")
            }
        }
    }
}

@Composable
private fun CompactSquarePreview(
    weather: FullWeatherData?,
    prefs: AppPreferences,
    palette: WidgetPalette,
    modifier: Modifier = Modifier
) {
    val visual = weather?.let { MgmConditionMapper.resolve(it.current.conditionCode, WeatherRepository.isNightNow()) }
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.background,
        border = BorderStroke(1.dp, palette.divider),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = weather?.station?.shortTitle ?: "Ankara",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Image(
                    painter = painterResource(id = R.drawable.ic_w_refresh),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = weather?.current?.temperature?.let { "${it.roundToInt()}°" } ?: "—°",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.primaryText
                )
                Spacer(modifier = Modifier.width(8.dp))
                Image(
                    painter = painterResource(id = visual?.iconRes ?: R.drawable.ic_w_partly_cloudy),
                    contentDescription = null,
                    modifier = Modifier.size(38.dp)
                )
            }
            Column {
                Text(
                    text = visual?.labelTr ?: "MGM verisi bekleniyor",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = palette.primaryText,
                    maxLines = 1
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val hi = weather?.todayMaxTemp?.let { "${it}°" } ?: "—"
                    val lo = weather?.todayMinTemp?.let { "${it}°" } ?: "—"
                    Text(
                        text = "Y:$hi  D:$lo",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryText
                    )
                    if (prefs.widgetShowAttribution && weather != null) {
                        Text(
                            text = WeatherRepository.formatTimeMillis(weather.fetchedAtMillis),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.accent
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactHorizontalPreview(
    weather: FullWeatherData?,
    prefs: AppPreferences,
    palette: WidgetPalette,
    modifier: Modifier = Modifier
) {
    val visual = weather?.let { MgmConditionMapper.resolve(it.current.conditionCode, WeatherRepository.isNightNow()) }
    val hi = weather?.todayMaxTemp?.let { "${it}°" } ?: "—"
    val lo = weather?.todayMinTemp?.let { "${it}°" } ?: "—"

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.background,
        border = BorderStroke(1.dp, palette.divider),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                painter = painterResource(id = visual?.iconRes ?: R.drawable.ic_w_partly_cloudy),
                contentDescription = null,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = weather?.current?.temperature?.let { "${it.roundToInt()}°" } ?: "—°",
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = palette.primaryText
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = weather?.station?.shortTitle ?: "Ankara",
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.primaryText,
                    maxLines = 1
                )
                Text(
                    text = "${visual?.labelTr ?: "Yükleniyor"} • Y:$hi D:$lo",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.pillBackground
                ) {
                    Text(
                        text = weather?.current?.humidity?.let { "Nem %$it" }
                            ?: prefs.windUnit.format(weather?.current?.windSpeedKmh),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = palette.primaryText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                if (prefs.widgetShowAttribution && weather != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "MGM • ${WeatherRepository.formatTimeMillis(weather.fetchedAtMillis)}",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = palette.secondaryText
                    )
                }
            }
        }
    }
}

@Composable
private fun HourlyPreview(
    weather: FullWeatherData?,
    prefs: AppPreferences,
    palette: WidgetPalette,
    isHorizontalSlim: Boolean,
    modifier: Modifier = Modifier
) {
    val visual = weather?.let { MgmConditionMapper.resolve(it.current.conditionCode, WeatherRepository.isNightNow()) }
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.background,
        border = BorderStroke(1.dp, palette.divider),
        modifier = modifier
    ) {
        if (isHorizontalSlim) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.width(76.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = weather?.current?.temperature?.let { "${it.roundToInt()}°" } ?: "—°",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.primaryText
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Image(
                            painter = painterResource(id = visual?.iconRes ?: R.drawable.ic_w_partly_cloudy),
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = weather?.station?.shortTitle ?: "Ankara",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryText,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.cardBackground,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        val slots = weather?.hourly?.take(5).orEmpty()
                        if (slots.isEmpty()) {
                            Text(
                                text = "Saatlik veri bekleniyor",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondaryText
                            )
                        } else {
                            slots.forEach { slot ->
                                val sv = MgmConditionMapper.resolve(slot.conditionCode)
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = WeatherRepository.format24HourLabel(slot.hourLabel, slot.timestampIso),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = palette.secondaryText
                                    )
                                    Image(
                                        painter = painterResource(id = sv.iconRes),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .padding(vertical = 2.dp)
                                            .size(18.dp)
                                    )
                                    Text(
                                        text = slot.temperature?.let { "${it}°" } ?: "—",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.primaryText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val hi = weather?.todayMaxTemp?.let { "${it}°" } ?: "—"
            val lo = weather?.todayMinTemp?.let { "${it}°" } ?: "—"
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = weather?.station?.displayTitle ?: "Ankara",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryText
                    )
                    if (prefs.widgetShowAttribution) {
                        Text(
                            text = weather?.let { "MGM • ${WeatherRepository.formatTimeMillis(it.fetchedAtMillis)}" } ?: "MGM",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondaryText
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.width(84.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = weather?.current?.temperature?.let { "${it.roundToInt()}°" } ?: "—°",
                                fontSize = 28.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.primaryText
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Image(
                                painter = painterResource(id = visual?.iconRes ?: R.drawable.ic_w_partly_cloudy),
                                contentDescription = null,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            text = visual?.labelTr ?: "Yükleniyor",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondaryText,
                            maxLines = 1
                        )
                        Text(
                            text = "Y:$hi D:$lo",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = palette.cardBackground,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp, horizontal = 6.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            val slots = weather?.hourly?.take(5).orEmpty()
                            if (slots.isEmpty()) {
                                Text(
                                    text = "Saatlik tahmin yükleniyor",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.secondaryText
                                )
                            } else {
                                slots.forEach { slot ->
                                    val sv = MgmConditionMapper.resolve(slot.conditionCode)
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text(
                                            text = WeatherRepository.format24HourLabel(slot.hourLabel, slot.timestampIso),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.secondaryText
                                        )
                                        Image(
                                            painter = painterResource(id = sv.iconRes),
                                            contentDescription = null,
                                            modifier = Modifier
                                                .padding(vertical = 4.dp)
                                                .size(20.dp)
                                        )
                                        Text(
                                            text = slot.temperature?.let { "${it}°" } ?: "—",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = palette.primaryText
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
}

@Composable
private fun TelemetryPreview(
    weather: FullWeatherData?,
    prefs: AppPreferences,
    palette: WidgetPalette,
    isHorizontalSlim: Boolean,
    modifier: Modifier = Modifier
) {
    val visual = weather?.let { MgmConditionMapper.resolve(it.current.conditionCode, WeatherRepository.isNightNow()) }
    val rainText = weather?.current?.rainTodayMm?.let {
        String.format(Locale.forLanguageTag("tr-TR"), "%.1f mm", it)
    } ?: "0.0 mm"

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.background,
        border = BorderStroke(1.dp, palette.divider),
        modifier = modifier
    ) {
        if (isHorizontalSlim) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(id = visual?.iconRes ?: R.drawable.ic_w_partly_cloudy),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Column(modifier = Modifier.width(64.dp)) {
                    Text(
                        text = weather?.current?.temperature?.let { "${it.roundToInt()}°" } ?: "—°",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText
                    )
                    Text(
                        text = weather?.station?.shortTitle ?: "Ankara",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryText,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    PreviewStatBox("Nem", weather?.current?.humidity?.let { "%$it" } ?: "—", palette, Modifier.weight(1f), compact = true)
                    PreviewStatBox("Rüzgar", prefs.windUnit.format(weather?.current?.windSpeedKmh), palette, Modifier.weight(1f), compact = true)
                    PreviewStatBox("Basınç", prefs.pressureUnit.format(weather?.current?.pressureHpa), palette, Modifier.weight(1f), compact = true)
                    PreviewStatBox("Yağış", rainText, palette, Modifier.weight(1f), compact = true)
                }
            }
        } else {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = visual?.iconRes ?: R.drawable.ic_w_partly_cloudy),
                        contentDescription = null,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = weather?.station?.displayTitle ?: "Ankara",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primaryText
                        )
                        Text(
                            text = (visual?.labelTr ?: "Hava") + if (prefs.widgetShowAttribution && weather != null) {
                                " • MGM ${WeatherRepository.formatTimeMillis(weather.fetchedAtMillis)}"
                            } else {
                                ""
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondaryText
                        )
                    }
                    Text(
                        text = weather?.current?.temperature?.let { "${it.roundToInt()}°" } ?: "—°",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PreviewStatBox("Nem", weather?.current?.humidity?.let { "%$it" } ?: "—", palette, Modifier.weight(1f))
                    PreviewStatBox("Rüzgar", prefs.windUnit.format(weather?.current?.windSpeedKmh), palette, Modifier.weight(1f))
                    PreviewStatBox("Basınç", prefs.pressureUnit.format(weather?.current?.pressureHpa), palette, Modifier.weight(1f))
                    PreviewStatBox("Yön", MgmConditionMapper.windDirectionShort(weather?.current?.windDirectionDeg), palette, Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PreviewStatBox(
    label: String,
    value: String,
    palette: WidgetPalette,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = palette.cardBackground,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(
                vertical = if (compact) 6.dp else 8.dp,
                horizontal = if (compact) 3.dp else 4.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = if (compact) 10.sp else 11.sp),
                color = palette.secondaryText,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 11.sp else 12.sp
                ),
                color = palette.primaryText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DailyPreview(
    weather: FullWeatherData?,
    prefs: AppPreferences,
    palette: WidgetPalette,
    isHorizontalColumns: Boolean,
    modifier: Modifier = Modifier
) {
    val visual = weather?.let { MgmConditionMapper.resolve(it.current.conditionCode, WeatherRepository.isNightNow()) }
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = palette.background,
        border = BorderStroke(1.dp, palette.divider),
        modifier = modifier
    ) {
        if (isHorizontalColumns) {
            val days = weather?.daily?.take(6).orEmpty()
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = weather?.station?.displayTitle ?: "Ankara",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryText
                    )
                    Text(
                        text = "${weather?.current?.temperature?.let { "${it.roundToInt()}°" } ?: "—°"} • ${visual?.labelTr ?: "Tahmin"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.secondaryText
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = palette.cardBackground,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        if (days.isEmpty()) {
                            Text(
                                text = "Tahmin verisi bekleniyor",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.secondaryText
                            )
                        } else {
                            days.forEach { day ->
                                val dv = MgmConditionMapper.resolve(day.conditionCode)
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = day.dayShortLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.primaryText
                                    )
                                    Image(
                                        painter = painterResource(id = dv.iconRes),
                                        contentDescription = null,
                                        modifier = Modifier
                                            .padding(vertical = 4.dp)
                                            .size(20.dp)
                                    )
                                    Text(
                                        text = "${day.maxTemp?.let { "$it°" } ?: "—"} / ${day.minTemp?.let { "$it°" } ?: "—"}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.secondaryText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = weather?.station?.displayTitle ?: "Ankara",
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.primaryText
                        )
                        Text(
                            text = (visual?.labelTr ?: "Tahmin") + if (prefs.widgetShowAttribution && weather != null) {
                                " • MGM ${WeatherRepository.formatTimeMillis(weather.fetchedAtMillis)}"
                            } else {
                                ""
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.secondaryText
                        )
                    }
                    Text(
                        text = weather?.current?.temperature?.let { "${it.roundToInt()}°" } ?: "—°",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.primaryText
                    )
                }
                HorizontalDivider(
                    color = palette.divider,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                val days = weather?.daily?.take(6).orEmpty()
                if (days.isEmpty()) {
                    Text(
                        text = "Haftalık tahmin yükleniyor",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.secondaryText
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        days.forEach { day ->
                            val dv = MgmConditionMapper.resolve(day.conditionCode)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = day.dayShortLabel,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                    color = palette.primaryText,
                                    modifier = Modifier.width(64.dp)
                                )
                                Image(
                                    painter = painterResource(id = dv.iconRes),
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = dv.labelTr,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.secondaryText,
                                    maxLines = 1,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = day.minTemp?.let { "${it}°" } ?: "—",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.secondaryText,
                                    modifier = Modifier.width(32.dp)
                                )
                                Text(
                                    text = day.maxTemp?.let { "${it}°" } ?: "—",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.primaryText,
                                    modifier = Modifier.width(32.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
