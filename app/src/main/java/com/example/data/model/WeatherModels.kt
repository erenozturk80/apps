package com.example.data.model

import androidx.annotation.DrawableRes
import com.example.R

enum class SkyMood {
    CLEAR_DAY,
    CLEAR_NIGHT,
    PARTLY_CLOUDY,
    CLOUDY,
    RAIN,
    STORM,
    SNOW,
    FOG
}

enum class WidgetThemeStyle(val displayName: String, val key: String) {
    DYNAMIC("Dinamik", "dynamic"),
    MIDNIGHT("Gece", "midnight"),
    FROST("Buzul", "frost"),
    TRANSPARENT("Şeffaf", "transparent");

    companion object {
        fun fromKey(key: String?): WidgetThemeStyle =
            entries.firstOrNull { it.key == key } ?: DYNAMIC
    }
}

enum class WindUnit(val label: String, val key: String) {
    KMH("km/sa", "kmh"),
    MS("m/sn", "ms"),
    KNOT("knot", "knot");

    fun format(kmh: Double?): String {
        if (kmh == null) return "—"
        return when (this) {
            KMH -> "${kmh.toInt()} km/sa"
            MS -> String.format("%.1f m/sn", kmh / 3.6)
            KNOT -> "${(kmh * 0.539957).toInt()} knot"
        }
    }

    companion object {
        fun fromKey(key: String?): WindUnit =
            entries.firstOrNull { it.key == key } ?: KMH
    }
}

enum class PressureUnit(val label: String, val key: String) {
    HPA("hPa", "hpa"),
    MMHG("mmHg", "mmhg");

    fun format(hpa: Double?): String {
        if (hpa == null) return "—"
        return when (this) {
            HPA -> "${hpa.toInt()} hPa"
            MMHG -> "${(hpa * 0.750062).toInt()} mmHg"
        }
    }

    companion object {
        fun fromKey(key: String?): PressureUnit =
            entries.firstOrNull { it.key == key } ?: HPA
    }
}

enum class ThemeMode(val label: String, val key: String) {
    SYSTEM("Sistem", "system"),
    DARK("Koyu", "dark"),
    LIGHT("Açık", "light");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class AppPreferences(
    val activeMerkezId: Int = 90601, // Ankara Çankaya / Merkez default
    val widgetMerkezId: Int = 90601,
    val widgetTheme: WidgetThemeStyle = WidgetThemeStyle.DYNAMIC,
    val widgetOpacityPercent: Int = 88,
    val widgetShowAttribution: Boolean = true,
    val refreshIntervalMinutes: Int = 60,
    val windUnit: WindUnit = WindUnit.KMH,
    val pressureUnit: PressureUnit = PressureUnit.HPA,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val alertsEnabled: Boolean = false,
    val alertRainEnabled: Boolean = true,
    val alertSnowEnabled: Boolean = true,
    val alertFogEnabled: Boolean = true,
    val alertTempSwingEnabled: Boolean = true,
    val tempSwingThresholdC: Int = 6,
    val lastAlertSentKey: String = "",
    val autoLocateOnLaunch: Boolean = true,
    val manualCitySelected: Boolean = false
)

data class CityStation(
    val merkezId: Int,
    val il: String,
    val ilce: String,
    val ilPlaka: Int,
    val sondurumIstNo: Int?,
    val saatlikIstNo: Int?,
    val gunlukIstNo: Int?,
    val latitude: Double,
    val longitude: Double,
    val altitudeMeters: Int? = null,
    val isGpsDistrict: Boolean = true
) {
    val displayTitle: String
        get() = when {
            ilce.isBlank() ||
                ilce.equals("Merkez", ignoreCase = true) ||
                ilce.equals(il, ignoreCase = true) -> il
            else -> ilce
        }

    val shortTitle: String
        get() = displayTitle
}

data class CurrentObservation(
    val temperature: Double?,
    val humidity: Int?,
    val windSpeedKmh: Double?,
    val windDirectionDeg: Int?,
    val pressureHpa: Double?,
    val seaLevelPressureHpa: Double?,
    val visibilityMeters: Int?,
    val rainTodayMm: Double?,
    val seaTemperature: Double?,
    val cloudinessPercent: Int?,
    val snowHeightCm: Int?,
    val conditionCode: String,
    val observedAtIso: String?
)

data class HourlyPoint(
    val timestampIso: String,
    val hourLabel: String,
    val temperature: Int?,
    val feelsLike: Int?,
    val humidity: Int?,
    val windSpeedKmh: Double?,
    val windDirectionDeg: Int?,
    val maxWindSpeedKmh: Double?,
    val conditionCode: String,
    val dayLabel: String = "Bugün",
    val isNextDay: Boolean = false,
    val precipMm: Double? = null,
    val precipProbability: Int? = null
)

enum class PrecipitationType(val shortLabel: String) {
    NONE("Yağışsız"),
    RAIN("Yağmur"),
    SHOWERS("Sağanak"),
    STORM("Fırtına"),
    SNOW("Kar"),
    SLEET("K. Karışık"),
    FOG("Sis")
}

data class DailyPoint(
    val dateIso: String,
    val dayShortLabel: String,
    val dayFullLabel: String,
    val minTemp: Int?,
    val maxTemp: Int?,
    val minHumidity: Int?,
    val maxHumidity: Int?,
    val windSpeedKmh: Double?,
    val windDirectionDeg: Int?,
    val conditionCode: String
)

data class FullWeatherData(
    val station: CityStation,
    val current: CurrentObservation,
    val hourly: List<HourlyPoint>,
    val daily: List<DailyPoint>,
    val fetchedAtMillis: Long,
    val isFromCache: Boolean = false
) {
    val todayMinTemp: Int?
        get() = daily.firstOrNull()?.minTemp
    val todayMaxTemp: Int?
        get() = daily.firstOrNull()?.maxTemp
}

data class WeatherVisual(
    val labelTr: String,
    @DrawableRes val iconRes: Int,
    val mood: SkyMood
)

object MgmConditionMapper {
    fun resolve(code: String?, isNight: Boolean = false): WeatherVisual {
        val clean = code?.trim()?.uppercase().orEmpty()
        return when (clean) {
            "A", "G" -> WeatherVisual(
                labelTr = if (clean == "G") "Güneşli" else "Açık",
                iconRes = if (isNight) R.drawable.ic_w_moon else R.drawable.ic_w_sun,
                mood = if (isNight) SkyMood.CLEAR_NIGHT else SkyMood.CLEAR_DAY
            )
            "AB" -> WeatherVisual(
                labelTr = "Az Bulutlu",
                iconRes = if (isNight) R.drawable.ic_w_moon else R.drawable.ic_w_partly_cloudy,
                mood = if (isNight) SkyMood.CLEAR_NIGHT else SkyMood.PARTLY_CLOUDY
            )
            "PB" -> WeatherVisual(
                labelTr = "Parçalı Bulutlu",
                iconRes = R.drawable.ic_w_partly_cloudy,
                mood = SkyMood.PARTLY_CLOUDY
            )
            "CB" -> WeatherVisual(
                labelTr = "Çok Bulutlu",
                iconRes = R.drawable.ic_w_cloudy,
                mood = SkyMood.CLOUDY
            )
            "HY" -> WeatherVisual("Hafif Yağmurlu", R.drawable.ic_w_rain, SkyMood.RAIN)
            "Y", "YY" -> WeatherVisual("Yağmurlu", R.drawable.ic_w_rain, SkyMood.RAIN)
            "KY" -> WeatherVisual("Kuvvetli Yağmurlu", R.drawable.ic_w_rain, SkyMood.RAIN)
            "HSY" -> WeatherVisual("Hafif Sağanak", R.drawable.ic_w_rain, SkyMood.RAIN)
            "SY" -> WeatherVisual("Sağanak Yağışlı", R.drawable.ic_w_rain, SkyMood.RAIN)
            "KSY" -> WeatherVisual("Kuvvetli Sağanak", R.drawable.ic_w_rain, SkyMood.RAIN)
            "MSY" -> WeatherVisual("Mevzi Sağanak", R.drawable.ic_w_rain, SkyMood.RAIN)
            "GSY" -> WeatherVisual("Gökgürültülü Sağanak", R.drawable.ic_w_storm, SkyMood.STORM)
            "KGY" -> WeatherVisual("Kuvvetli Gökgürültülü", R.drawable.ic_w_storm, SkyMood.STORM)
            "DY" -> WeatherVisual("Dolu", R.drawable.ic_w_storm, SkyMood.STORM)
            "KKY" -> WeatherVisual("Karla Karışık Yağmur", R.drawable.ic_w_snow, SkyMood.SNOW)
            "HKY" -> WeatherVisual("Hafif Kar Yağışlı", R.drawable.ic_w_snow, SkyMood.SNOW)
            "K" -> WeatherVisual("Kar Yağışlı", R.drawable.ic_w_snow, SkyMood.SNOW)
            "YKY" -> WeatherVisual("Yoğun Kar Yağışlı", R.drawable.ic_w_snow, SkyMood.SNOW)
            "S" -> WeatherVisual("Sisli", R.drawable.ic_w_fog, SkyMood.FOG)
            "PUS" -> WeatherVisual("Puslu", R.drawable.ic_w_fog, SkyMood.FOG)
            "DMN" -> WeatherVisual("Dumanlı", R.drawable.ic_w_fog, SkyMood.FOG)
            "KF" -> WeatherVisual("Toz / Kum Fırtınası", R.drawable.ic_w_fog, SkyMood.FOG)
            "R" -> WeatherVisual("Rüzgarlı", R.drawable.ic_w_cloudy, SkyMood.CLOUDY)
            "SG" -> WeatherVisual("Soğuk", R.drawable.ic_w_cloudy, SkyMood.CLOUDY)
            "SCK" -> WeatherVisual("Sıcak", R.drawable.ic_w_sun, SkyMood.CLEAR_DAY)
            else -> WeatherVisual(
                labelTr = if (clean.isEmpty()) "Bilinmiyor" else clean,
                iconRes = if (isNight) R.drawable.ic_w_moon else R.drawable.ic_w_partly_cloudy,
                mood = if (isNight) SkyMood.CLEAR_NIGHT else SkyMood.PARTLY_CLOUDY
            )
        }
    }

    fun resolvePrecipitation(code: String?): PrecipitationType {
        val clean = code?.trim()?.uppercase().orEmpty()
        return when (clean) {
            "HY", "Y", "YY", "KY" -> PrecipitationType.RAIN
            "HSY", "SY", "KSY", "MSY" -> PrecipitationType.SHOWERS
            "GSY", "KGY", "DY" -> PrecipitationType.STORM
            "HKY", "K", "YKY" -> PrecipitationType.SNOW
            "KKY" -> PrecipitationType.SLEET
            "S", "PUS", "DMN", "KF" -> PrecipitationType.FOG
            else -> PrecipitationType.NONE
        }
    }

    /**
     * Uses explicit API probability when available; otherwise derives a realistic
     * precipitation likelihood estimate from MGM condition code, humidity, and mm amount.
     */
    fun estimatePrecipitationProbability(
        code: String?,
        humidity: Int? = null,
        precipMm: Double? = null,
        apiProbability: Int? = null
    ): Int {
        if (apiProbability != null) return apiProbability.coerceIn(0, 100)
        if (precipMm != null && precipMm > 0.0) {
            return when {
                precipMm >= 2.0 -> 95
                precipMm >= 0.5 -> 90
                else -> 80
            }
        }
        val clean = code?.trim()?.uppercase().orEmpty()
        val h = humidity ?: 55
        return when (clean) {
            "KGY", "KSY", "KY", "YKY" -> if (h >= 85) 95 else 90
            "Y", "YY", "SY", "GSY", "K", "KKY", "DY" -> when {
                h >= 85 -> 90
                h >= 70 -> 80
                else -> 75
            }
            "MSY" -> when {
                h >= 80 -> 65
                h >= 65 -> 55
                else -> 50
            }
            "HY", "HSY", "HKY" -> when {
                h >= 85 -> 65
                h >= 70 -> 55
                else -> 45
            }
            "S", "PUS", "DMN" -> if (h >= 90) 20 else 10
            "CB" -> when {
                h >= 85 -> 30
                h >= 75 -> 20
                else -> 15
            }
            "PB" -> when {
                h >= 85 -> 15
                h >= 70 -> 10
                else -> 5
            }
            "AB" -> if (h >= 85) 5 else 0
            "A", "G", "SCK" -> 0
            else -> if (h >= 85) 10 else 0
        }
    }

    fun windDirectionLabel(degrees: Int?): String {
        if (degrees == null || degrees < 0) return "—"
        val normalized = ((degrees % 360) + 360) % 360
        return when (normalized) {
            in 0..22, in 338..360 -> "K (Yıldız)"
            in 23..67 -> "KD (Poyraz)"
            in 68..112 -> "D (Gündoğusu)"
            in 113..157 -> "GD (Keşişleme)"
            in 158..202 -> "G (Kıble)"
            in 203..247 -> "GB (Lodos)"
            in 248..292 -> "B (Günbatısı)"
            else -> "KB (Karayel)"
        }
    }

    fun windDirectionShort(degrees: Int?): String {
        if (degrees == null || degrees < 0) return "—"
        val normalized = ((degrees % 360) + 360) % 360
        return when (normalized) {
            in 0..22, in 338..360 -> "K"
            in 23..67 -> "KD"
            in 68..112 -> "D"
            in 113..157 -> "GD"
            in 158..202 -> "G"
            in 203..247 -> "GB"
            in 248..292 -> "B"
            else -> "KB"
        }
    }
}
