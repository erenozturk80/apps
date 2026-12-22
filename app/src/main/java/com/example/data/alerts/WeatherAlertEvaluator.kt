package com.example.data.alerts

import com.example.data.model.AppPreferences
import com.example.data.model.DailyPoint
import com.example.data.model.FullWeatherData
import com.example.data.model.HourlyPoint
import com.example.data.model.MgmConditionMapper
import com.example.data.repository.WeatherRepository
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

enum class WeatherAlertType(val titleTr: String) {
    RAIN("Yağmur"),
    SNOW("Kar"),
    FOG("Sis"),
    TEMP_DROP("Ani Sıcaklık Düşüşü"),
    TEMP_RISE("Ani Sıcaklık Yükselişi")
}

data class NextDayAlertItem(
    val type: WeatherAlertType,
    val detailTr: String,
    val startTimeLabel: String? = null,
    val startContextTr: String? = null,
    val isToday: Boolean = false,
    val hoursUntilStart: Int? = null
) {
    val dayPrefixTr: String
        get() = if (isToday) "Bugün" else "Yarın"

    fun formattedStartLine(): String {
        if (startTimeLabel == null) {
            return "Başlangıç: $dayPrefixTr (saatlik veri bekleniyor)"
        }
        val relative = if (isToday && hoursUntilStart != null && hoursUntilStart >= 1) {
            " ($hoursUntilStart saat sonra)"
        } else {
            ""
        }
        val ctx = startContextTr?.let { " • $it" }.orEmpty()
        return "Başlangıç: $dayPrefixTr $startTimeLabel$relative$ctx"
    }
}

data class NextDayAlertReport(
    val cityTitle: String,
    val tomorrowDateKey: String,
    val tomorrowMin: Int?,
    val tomorrowMax: Int?,
    val alerts: List<NextDayAlertItem>,
    val dedupKey: String
) {
    val shouldNotify: Boolean
        get() = alerts.isNotEmpty()
}

/**
 * Scans the upcoming 24 hours of MGM hourly & daily forecasts and triggers alerts exclusively for:
 *  - Rain / Showers / Storm / Hail onset
 *  - Snow / Sleet onset
 *  - Fog / Mist / Haze / Dust storm onset
 *  - Sudden temperature drop or rise
 *
 * Clearly distinguishes whether an event begins today (including hours remaining, e.g. "2 saat sonra")
 * or tomorrow ("Yarın saat HH:mm").
 */
object WeatherAlertEvaluator {

    private val rainCodes = setOf("HY", "Y", "YY", "KY", "HSY", "SY", "KSY", "MSY", "GSY", "KGY", "DY")
    private val snowCodes = setOf("KKY", "HKY", "K", "YKY")
    private val fogCodes = setOf("S", "PUS", "DMN", "KF")

    private val turkeyTimeZone: TimeZone = TimeZone.getTimeZone("Europe/Istanbul")

    fun evaluateNextDay(
        weather: FullWeatherData,
        prefs: AppPreferences
    ): NextDayAlertReport {
        val nowMillis = System.currentTimeMillis()
        val windowEndMillis = nowMillis + 24L * 3_600_000L
        val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = turkeyTimeZone }
        val todayCal = Calendar.getInstance(turkeyTimeZone).apply { timeInMillis = nowMillis }
        val todayKeyTr = dateFmt.format(todayCal.time)
        val tomorrowKeyTr = (todayCal.clone() as Calendar).apply {
            add(Calendar.DAY_OF_YEAR, 1)
        }.let { dateFmt.format(it.time) }

        val tomorrow = weather.daily.firstOrNull { it.dateIso.take(10) == tomorrowKeyTr }
            ?: weather.daily.firstOrNull { toIstanbulDateKey(it.dateIso) == tomorrowKeyTr }
            ?: weather.daily.firstOrNull { it.dateIso.take(10) > todayKeyTr }
            ?: weather.daily.getOrNull(1)
            ?: weather.daily.firstOrNull()

        val today = weather.daily.firstOrNull {
            it != tomorrow && (it.dateIso.take(10) == todayKeyTr || toIstanbulDateKey(it.dateIso) == todayKeyTr)
        } ?: weather.daily.firstOrNull()?.takeIf {
            tomorrow != null && it != tomorrow && it.dateIso.take(10) < tomorrow.dateIso.take(10)
        }

        // Build chronological next-24-hour slice in Europe/Istanbul time
        val window24h = weather.hourly.filter { point ->
            val dt = WeatherRepository.parseIsoDate(point.timestampIso)
            dt == null || dt.time in (nowMillis - 30L * 60_000L)..windowEndMillis
        }.ifEmpty { weather.hourly.take(24) }

        val tomorrowDateKey = tomorrow?.dateIso?.take(10)?.ifEmpty { tomorrowKeyTr } ?: tomorrowKeyTr
        val tomorrowHourly = filterHourlyForDate(weather.hourly, tomorrowDateKey)

        val currentConditionCode = weather.current.conditionCode.trim().uppercase(Locale.US)
        val tomorrowConditionCode = tomorrow?.conditionCode?.trim()?.uppercase(Locale.US).orEmpty()

        val alerts = mutableListOf<NextDayAlertItem>()

        // 1. Rain / Showers / Storm onset within 24h (or tomorrow daily fallback)
        var rainTriggered = false
        if (prefs.alertRainEnabled) {
            val hourlyRainPoint = window24h.firstOrNull {
                it.conditionCode.trim().uppercase(Locale.US) in rainCodes
            }
            val highProbPrecipPoint = if (hourlyRainPoint == null) {
                window24h.firstOrNull { point ->
                    val temp = point.temperature ?: weather.current.temperature?.toInt()
                    val prob = hourlyPrecipProb(point)
                    val code = point.conditionCode.trim().uppercase(Locale.US)
                    code !in snowCodes && (prob >= 55 || (point.precipMm ?: 0.0) >= 0.3) && (temp == null || temp > 2)
                }
            } else {
                null
            }
            val hasTomorrowDailyRain = tomorrowConditionCode in rainCodes

            if (hourlyRainPoint != null || highProbPrecipPoint != null || hasTomorrowDailyRain) {
                rainTriggered = true
                val onset = findChronologicalOnset(
                    window24h = window24h,
                    fallbackHourly = tomorrowHourly,
                    targetCodes = rainCodes,
                    currentCode = currentConditionCode
                )
                val codeForLabel = onset?.point?.conditionCode?.trim()?.uppercase(Locale.US)
                    ?.takeIf { it in rainCodes }
                    ?: hourlyRainPoint?.conditionCode?.trim()?.uppercase(Locale.US)
                    ?: tomorrowConditionCode.takeIf { it in rainCodes }
                val label = if (codeForLabel != null) {
                    MgmConditionMapper.resolve(codeForLabel).labelTr
                } else {
                    "Yağış"
                }

                alerts += buildOnsetAlert(
                    type = WeatherAlertType.RAIN,
                    eventLabelTr = label,
                    onset = onset,
                    nowMillis = nowMillis,
                    todayKeyTr = todayKeyTr,
                    tomorrowKeyTr = tomorrowKeyTr
                )
            }
        }

        // 2. Snow / Sleet onset within 24h (or tomorrow daily fallback)
        if (prefs.alertSnowEnabled) {
            val hourlySnowPoint = window24h.firstOrNull {
                it.conditionCode.trim().uppercase(Locale.US) in snowCodes
            }
            val highProbColdPoint = if (hourlySnowPoint == null && !rainTriggered) {
                window24h.firstOrNull { point ->
                    val temp = point.temperature ?: weather.current.temperature?.toInt()
                    val prob = hourlyPrecipProb(point)
                    (prob >= 55 || (point.precipMm ?: 0.0) >= 0.3) && temp != null && temp <= 2
                }
            } else {
                null
            }
            val hasTomorrowDailySnow = tomorrowConditionCode in snowCodes

            if (hourlySnowPoint != null || highProbColdPoint != null || hasTomorrowDailySnow) {
                val onset = findChronologicalOnset(
                    window24h = window24h,
                    fallbackHourly = tomorrowHourly,
                    targetCodes = snowCodes,
                    currentCode = currentConditionCode
                )
                val codeForLabel = onset?.point?.conditionCode?.trim()?.uppercase(Locale.US)
                    ?.takeIf { it in snowCodes }
                    ?: hourlySnowPoint?.conditionCode?.trim()?.uppercase(Locale.US)
                    ?: tomorrowConditionCode.takeIf { it in snowCodes }
                val label = if (codeForLabel != null) {
                    MgmConditionMapper.resolve(codeForLabel).labelTr
                } else {
                    "Kar Yağışı"
                }

                alerts += buildOnsetAlert(
                    type = WeatherAlertType.SNOW,
                    eventLabelTr = label,
                    onset = onset,
                    nowMillis = nowMillis,
                    todayKeyTr = todayKeyTr,
                    tomorrowKeyTr = tomorrowKeyTr
                )
            }
        }

        // 3. Fog / Mist / Haze onset within 24h (or tomorrow daily fallback)
        if (prefs.alertFogEnabled) {
            val hourlyFogPoint = window24h.firstOrNull {
                it.conditionCode.trim().uppercase(Locale.US) in fogCodes
            }
            val hasTomorrowDailyFog = tomorrowConditionCode in fogCodes

            if (hourlyFogPoint != null || hasTomorrowDailyFog) {
                val onsetPoint = hourlyFogPoint ?: tomorrowHourly.firstOrNull {
                    it.conditionCode.trim().uppercase(Locale.US) in fogCodes
                }
                val codeForLabel = onsetPoint?.conditionCode?.trim()?.uppercase(Locale.US)
                    ?.takeIf { it in fogCodes }
                    ?: tomorrowConditionCode.takeIf { it in fogCodes }
                    ?: "S"
                val label = MgmConditionMapper.resolve(codeForLabel).labelTr

                val onset = onsetPoint?.let { pt ->
                    OnsetMatch(point = pt, contextLabel = pt.humidity?.let { "Nem %$it" })
                }

                alerts += buildOnsetAlert(
                    type = WeatherAlertType.FOG,
                    eventLabelTr = label,
                    onset = onset,
                    nowMillis = nowMillis,
                    todayKeyTr = todayKeyTr,
                    tomorrowKeyTr = tomorrowKeyTr
                )
            }
        }

        // 4. Sudden Temperature Drop or Rise (tomorrow vs today)
        if (prefs.alertTempSwingEnabled && today != null && tomorrow != null) {
            val threshold = prefs.tempSwingThresholdC.coerceAtLeast(3)
            val swingItem = detectTemperatureSwing(
                today = today,
                tomorrow = tomorrow,
                searchHourly = tomorrowHourly.ifEmpty { window24h },
                threshold = threshold,
                nowMillis = nowMillis,
                todayKeyTr = todayKeyTr,
                tomorrowKeyTr = tomorrowKeyTr
            )
            if (swingItem != null) {
                alerts += swingItem
            }
        }

        val dedupDate = alerts.firstOrNull()?.let { if (it.isToday) todayKeyTr else tomorrowDateKey }
            ?: tomorrowDateKey
        val dedupKey = if (alerts.isNotEmpty()) {
            val typeList = alerts.joinToString(",") { "${it.type.name}:${it.dayPrefixTr}" }
            "$dedupDate|${weather.station.merkezId}|$typeList"
        } else {
            ""
        }

        return NextDayAlertReport(
            cityTitle = weather.station.displayTitle,
            tomorrowDateKey = tomorrowDateKey,
            tomorrowMin = tomorrow?.minTemp,
            tomorrowMax = tomorrow?.maxTemp,
            alerts = alerts,
            dedupKey = dedupKey
        )
    }

    private data class OnsetMatch(
        val point: HourlyPoint,
        val contextLabel: String?
    )

    private fun buildOnsetAlert(
        type: WeatherAlertType,
        eventLabelTr: String,
        onset: OnsetMatch?,
        nowMillis: Long,
        todayKeyTr: String,
        tomorrowKeyTr: String
    ): NextDayAlertItem {
        if (onset == null) {
            return NextDayAlertItem(
                type = type,
                detailTr = "Yarın $eventLabelTr bekleniyor.",
                startTimeLabel = null,
                startContextTr = null,
                isToday = false,
                hoursUntilStart = null
            )
        }

        val pt = onset.point
        val timeLabel = WeatherRepository.format24HourLabel(pt.hourLabel, pt.timestampIso)
        val parsedDate = WeatherRepository.parseIsoDate(pt.timestampIso)
        val dateKey = toIstanbulDateKey(pt.timestampIso).ifEmpty {
            if (pt.isNextDay) tomorrowKeyTr else todayKeyTr
        }
        val isToday = dateKey == todayKeyTr
        val diffMinutes = parsedDate?.let { ((it.time - nowMillis) / 60_000L) }
        val hoursUntil = diffMinutes?.let { mins ->
            if (mins < 45L) 0 else ((mins + 30L) / 60L).toInt().coerceAtLeast(1)
        }

        val detailTr = if (isToday) {
            when {
                hoursUntil != null && hoursUntil >= 1 ->
                    "Bugün saat $timeLabel ($hoursUntil saat sonra) $eventLabelTr bekleniyor."
                else ->
                    "Bugün saat $timeLabel itibarıyla $eventLabelTr bekleniyor."
            }
        } else {
            "Yarın saat $timeLabel $eventLabelTr bekleniyor."
        }

        return NextDayAlertItem(
            type = type,
            detailTr = detailTr,
            startTimeLabel = timeLabel,
            startContextTr = onset.contextLabel,
            isToday = isToday,
            hoursUntilStart = hoursUntil
        )
    }

    /**
     * Scans the 24h timeline chronologically to pinpoint the EARLIEST weather onset.
     * Prioritizes exact matching condition codes, then falls back to earliest probability surge.
     */
    private fun findChronologicalOnset(
        window24h: List<HourlyPoint>,
        fallbackHourly: List<HourlyPoint>,
        targetCodes: Set<String>,
        currentCode: String
    ): OnsetMatch? {
        val timeline = window24h.ifEmpty { fallbackHourly }
        if (timeline.isEmpty()) return null

        data class SurgeCandidate(
            val index: Int,
            val point: HourlyPoint,
            val prevProb: Int?,
            val currProb: Int,
            val delta: Int,
            val matchesCode: Boolean
        )

        val candidates = timeline.mapIndexed { idx, point ->
            val currProb = hourlyPrecipProb(point)
            val prevPoint = if (idx > 0) timeline[idx - 1] else null
            val prevProb = prevPoint?.let { hourlyPrecipProb(it) }
            val delta = if (prevProb != null) currProb - prevProb else 0
            val matchesCode = point.conditionCode.trim().uppercase(Locale.US) in targetCodes
            SurgeCandidate(
                index = idx,
                point = point,
                prevProb = prevProb,
                currProb = currProb,
                delta = delta,
                matchesCode = matchesCode
            )
        }

        val chosen =
            // 1. Earliest hour where condition transitions into target precipitation (or starts right away)
            candidates.firstOrNull { cand ->
                cand.matchesCode && (cand.index > 0 || currentCode in targetCodes || cand.currProb >= 30)
            }
            ?: candidates.firstOrNull { it.matchesCode }
            // 2. Earliest sharp jump (>= +25%) into high probability (>= 50%)
            ?: candidates.firstOrNull { it.currProb >= 50 && it.delta >= 25 }
            // 3. Earliest strong probability (>= 55%) or measurable precip
            ?: candidates.firstOrNull { it.currProb >= 55 || (it.point.precipMm ?: 0.0) >= 0.3 }
            // 4. Earliest significant jump (>= +20%) into elevated probability (>= 40%)
            ?: candidates.firstOrNull { it.currProb >= 40 && it.delta >= 20 }
            // 5. Fallback: earliest jump >= +10% into >= 20%
            ?: candidates.firstOrNull { it.currProb >= 20 && it.delta >= 10 }
            // 6. Fallback: first hour where probability increases
            ?: candidates.firstOrNull { it.delta > 0 }
            // 7. Peak probability hour if at least 10%
            ?: candidates.filter { it.currProb >= 10 }.maxByOrNull { it.currProb }
            ?: return null

        val contextLabel = if (chosen.prevProb != null && chosen.delta > 0) {
            "%${chosen.prevProb} → %${chosen.currProb}"
        } else {
            "%${chosen.currProb}"
        }
        return OnsetMatch(point = chosen.point, contextLabel = contextLabel)
    }

    private fun detectTemperatureSwing(
        today: DailyPoint,
        tomorrow: DailyPoint,
        searchHourly: List<HourlyPoint>,
        threshold: Int,
        nowMillis: Long,
        todayKeyTr: String,
        tomorrowKeyTr: String
    ): NextDayAlertItem? {
        val maxDelta = if (today.maxTemp != null && tomorrow.maxTemp != null) {
            tomorrow.maxTemp - today.maxTemp
        } else {
            0
        }
        val minDelta = if (today.minTemp != null && tomorrow.minTemp != null) {
            tomorrow.minTemp - today.minTemp
        } else {
            0
        }

        val primaryDelta = if (abs(maxDelta) >= abs(minDelta)) maxDelta else minDelta
        if (abs(primaryDelta) < threshold) return null

        val isMax = abs(maxDelta) >= abs(minDelta)
        val kindLabel = if (isMax) "en yüksek" else "en düşük"
        val baseline = if (isMax) today.maxTemp else today.minTemp

        val triggerPoint = if (searchHourly.isNotEmpty()) {
            if (primaryDelta < 0) {
                val thresholdHit = baseline?.let { b ->
                    searchHourly.firstOrNull { h -> h.temperature != null && h.temperature <= b - threshold }
                }
                thresholdHit ?: searchHourly.minByOrNull { it.temperature ?: Int.MAX_VALUE }
            } else {
                val thresholdHit = baseline?.let { b ->
                    searchHourly.firstOrNull { h -> h.temperature != null && h.temperature >= b + threshold }
                }
                thresholdHit ?: searchHourly.maxByOrNull { it.temperature ?: Int.MIN_VALUE }
            }
        } else {
            null
        }

        val startTime = triggerPoint?.let {
            WeatherRepository.format24HourLabel(it.hourLabel, it.timestampIso)
        }
        val isToday = triggerPoint?.let { pt ->
            val key = toIstanbulDateKey(pt.timestampIso).ifEmpty {
                if (pt.isNextDay) tomorrowKeyTr else todayKeyTr
            }
            key == todayKeyTr
        } ?: false
        val hoursUntil = triggerPoint?.let { pt ->
            WeatherRepository.parseIsoDate(pt.timestampIso)?.let { dt ->
                val mins = (dt.time - nowMillis) / 60_000L
                if (mins < 45L) 0 else ((mins + 30L) / 60L).toInt().coerceAtLeast(1)
            }
        }

        val detailTr = if (primaryDelta < 0) {
            "Yarın $kindLabel sıcaklık bugüne göre ${abs(primaryDelta)}°C düşecek."
        } else {
            "Yarın $kindLabel sıcaklık bugüne göre ${primaryDelta}°C yükselecek."
        }

        return NextDayAlertItem(
            type = if (primaryDelta < 0) WeatherAlertType.TEMP_DROP else WeatherAlertType.TEMP_RISE,
            detailTr = detailTr,
            startTimeLabel = startTime,
            isToday = isToday,
            hoursUntilStart = hoursUntil
        )
    }

    private fun hourlyPrecipProb(point: HourlyPoint): Int =
        point.precipProbability ?: MgmConditionMapper.estimatePrecipitationProbability(
            code = point.conditionCode,
            humidity = point.humidity,
            precipMm = point.precipMm
        )

    private fun filterHourlyForDate(
        hourly: List<HourlyPoint>,
        targetDateKey: String
    ): List<HourlyPoint> {
        if (targetDateKey.length < 10) return emptyList()
        return hourly.filter { item ->
            toIstanbulDateKey(item.timestampIso) == targetDateKey ||
                item.timestampIso.startsWith(targetDateKey)
        }
    }

    private fun toIstanbulDateKey(iso: String): String {
        val parsed = WeatherRepository.parseIsoDate(iso) ?: return ""
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = turkeyTimeZone
        }
        return fmt.format(parsed)
    }
}
