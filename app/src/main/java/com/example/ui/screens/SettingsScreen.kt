package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.alerts.NextDayAlertReport
import com.example.data.alerts.WeatherNotificationHelper
import com.example.data.model.AppPreferences
import com.example.data.model.PressureUnit
import com.example.data.model.ThemeMode
import com.example.data.model.WindUnit
import com.example.ui.theme.AnatolianAmber
import com.example.ui.theme.BreezeEmerald

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    nextDayAlertReport: NextDayAlertReport?,
    onChangeThemeMode: (ThemeMode) -> Unit,
    onChangeRefreshInterval: (Int) -> Unit,
    onChangeWindUnit: (WindUnit) -> Unit,
    onChangePressureUnit: (PressureUnit) -> Unit,
    onSetAutoLocateOnLaunch: (Boolean) -> Unit,
    onSetAlertsEnabled: (Boolean) -> Unit,
    onSetAlertRainEnabled: (Boolean) -> Unit,
    onSetAlertSnowEnabled: (Boolean) -> Unit,
    onSetAlertFogEnabled: (Boolean) -> Unit,
    onSetAlertTempSwingEnabled: (Boolean) -> Unit,
    onSetTempSwingThresholdC: (Int) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onSetAlertsEnabled(true)
        } else {
            onSetAlertsEnabled(false)
            onShowMessage("Bildirim izni verilmediği için hava uyarıları açılamadı.")
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.statusBars)
            .widthIn(max = 640.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Text(
                    text = "Ayarlar & Bilgi",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Bildirimler, birimler, görünüm ve MGM veri kaynağı",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Auto Locate on Launch Card
        item {
            SettingSectionCard(
                icon = Icons.Rounded.MyLocation,
                title = "Konum"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Açılışta konumumu otomatik bul",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Uygulama açıldığında GPS ile bulunduğunuz il ve ilçenin MGM verilerini gösterir.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = preferences.autoLocateOnLaunch,
                        onCheckedChange = onSetAutoLocateOnLaunch,
                        modifier = Modifier.testTag("auto_locate_launch_switch")
                    )
                }
            }
        }

        // Smart Next-Day Weather Alerts Card
        item {
            SettingSectionCard(
                icon = if (preferences.alertsEnabled) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsOff,
                title = "Akıllı Hava Bildirimleri"
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "24 saatlik hava uyarılarını aç",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Önümüzdeki 24 saati tarar; yağmur, kar, sis veya ani sıcaklık değişimi başlamadan önce saat bilgisiyle uyarır.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = preferences.alertsEnabled,
                        onCheckedChange = { wantEnabled ->
                            if (!wantEnabled) {
                                onSetAlertsEnabled(false)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                !WeatherNotificationHelper.hasNotificationPermission(context)
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                onSetAlertsEnabled(true)
                            }
                        },
                        modifier = Modifier.testTag("alerts_master_switch")
                    )
                }

                AnimatedVisibility(visible = preferences.alertsEnabled) {
                    Column(
                        modifier = Modifier.padding(top = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Bildirim Tetikleyicileri",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = preferences.alertRainEnabled,
                                onClick = { onSetAlertRainEnabled(!preferences.alertRainEnabled) },
                                label = { Text("Yağmur") },
                                modifier = Modifier.testTag("alert_chip_rain")
                            )
                            FilterChip(
                                selected = preferences.alertSnowEnabled,
                                onClick = { onSetAlertSnowEnabled(!preferences.alertSnowEnabled) },
                                label = { Text("Kar") },
                                modifier = Modifier.testTag("alert_chip_snow")
                            )
                            FilterChip(
                                selected = preferences.alertFogEnabled,
                                onClick = { onSetAlertFogEnabled(!preferences.alertFogEnabled) },
                                label = { Text("Sis") },
                                modifier = Modifier.testTag("alert_chip_fog")
                            )
                            FilterChip(
                                selected = preferences.alertTempSwingEnabled,
                                onClick = { onSetAlertTempSwingEnabled(!preferences.alertTempSwingEnabled) },
                                label = { Text("Ani Sıcaklık") },
                                modifier = Modifier.testTag("alert_chip_temp")
                            )
                        }

                        if (preferences.alertTempSwingEnabled) {
                            Column {
                                Text(
                                    text = "Ani sıcaklık değişimi eşiği",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(4, 6, 8).forEach { deg ->
                                        FilterChip(
                                            selected = preferences.tempSwingThresholdC == deg,
                                            onClick = { onSetTempSwingThresholdC(deg) },
                                            label = { Text("±${deg}°C") },
                                            modifier = Modifier.testTag("alert_threshold_$deg")
                                        )
                                    }
                                }
                            }
                        }

                        // Live Tomorrow Preview Status
                        if (nextDayAlertReport != null && nextDayAlertReport.tomorrowDateKey.isNotEmpty()) {
                            val hasAlert = nextDayAlertReport.shouldNotify
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (hasAlert) {
                                    AnatolianAmber.copy(alpha = 0.14f)
                                } else {
                                    BreezeEmerald.copy(alpha = 0.12f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (hasAlert) AnatolianAmber.copy(alpha = 0.4f) else BreezeEmerald.copy(alpha = 0.35f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    if (hasAlert) {
                                        Icon(
                                            imageVector = Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = AnatolianAmber,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Column {
                                        Text(
                                            text = if (hasAlert) {
                                                "Önümüzdeki 24 saat (${nextDayAlertReport.cityTitle}): uyarı tespit edildi"
                                            } else {
                                                "Önümüzdeki 24 saat (${nextDayAlertReport.cityTitle}) için risk yok"
                                            },
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (hasAlert) {
                                            nextDayAlertReport.alerts.forEach { alert ->
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(
                                                    text = alert.detailTr,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = alert.formattedStartLine(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = AnatolianAmber
                                                )
                                            }
                                        } else {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = "Diğer hava koşullarında bildirim gönderilmez.",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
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

        item {
            SettingSectionCard(
                icon = Icons.Rounded.Palette,
                title = "Uygulama Teması"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = preferences.themeMode == mode,
                            onClick = { onChangeThemeMode(mode) },
                            label = { Text(mode.label) },
                            modifier = Modifier.testTag("theme_mode_${mode.key}")
                        )
                    }
                }
            }
        }

        item {
            SettingSectionCard(
                icon = Icons.Rounded.Schedule,
                title = "Widget ve Bildirim Kontrol Sıklığı"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(15 to "15 dk", 30 to "30 dk", 60 to "60 dk", 180 to "3 saat").forEach { (mins, label) ->
                        FilterChip(
                            selected = preferences.refreshIntervalMinutes == mins,
                            onClick = { onChangeRefreshInterval(mins) },
                            label = { Text(label) },
                            modifier = Modifier.testTag("refresh_interval_$mins")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Ana ekran widget'ları ekran kapalıyken de internet olduğunda canlı MGM verisini günceller. Kesintisiz güncelleme için cihaz ayarlarından pil kısıtlamasını kapatmanız önerilir.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item {
            SettingSectionCard(
                icon = Icons.Rounded.Air,
                title = "Rüzgar Hızı Birimi"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WindUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = preferences.windUnit == unit,
                            onClick = { onChangeWindUnit(unit) },
                            label = { Text(unit.label) },
                            modifier = Modifier.testTag("wind_unit_${unit.key}")
                        )
                    }
                }
            }
        }

        item {
            SettingSectionCard(
                icon = Icons.Rounded.Compress,
                title = "Basınç Birimi"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PressureUnit.entries.forEach { unit ->
                        FilterChip(
                            selected = preferences.pressureUnit == unit,
                            onClick = { onChangePressureUnit(unit) },
                            label = { Text(unit.label) },
                            modifier = Modifier.testTag("pressure_unit_${unit.key}")
                        )
                    }
                }
            }
        }

        // Source Attribution & Legal Independence Disclaimer
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Veri Kaynağı & Bilgilendirme",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = "Gökyüzü, meteorolojik gözlem ve tahmin verilerini T.C. Meteoroloji Genel Müdürlüğü (mgm.gov.tr) kamuya açık web servislerinden (servis.mgm.gov.tr) alır ve cihazınızda çevrimdışı kullanım için önbelleğe kaydeder.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Text(
                        text = "Bu uygulama bağımsız bir geliştirici uygulamasıdır; Meteoroloji Genel Müdürlüğü veya herhangi bir resmi kurum ile bağlantılı değildir.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("open_mgm_website")
                            .clickable {
                                runCatching {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW, Uri.parse("https://www.mgm.gov.tr"))
                                    )
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "mgm.gov.tr web sitesini aç",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = "Dış bağlantıyı aç",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSectionCard(
    icon: ImageVector,
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}
