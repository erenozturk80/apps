package com.example.data.repository

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import com.example.data.local.SavedCityEntity
import com.example.data.local.WeatherCacheEntity
import com.example.data.local.WeatherDao
import com.example.data.model.CityStation
import com.example.data.model.CurrentObservation
import com.example.data.model.DailyPoint
import com.example.data.model.FullWeatherData
import com.example.data.model.HourlyPoint
import com.example.data.model.MgmConditionMapper
import com.example.data.model.TurkeyProvinces
import com.example.data.remote.MgmApiService
import com.example.data.remote.MgmDailyDto
import com.example.data.remote.MgmStationDto
import com.example.data.remote.cleanMgm
import com.squareup.moshi.Moshi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

class WeatherRepository(
    private val api: MgmApiService,
    private val dao: WeatherDao,
    private val moshi: Moshi
) {
    private val weatherAdapter = moshi.adapter(FullWeatherData::class.java)
    private val trLocale = Locale.forLanguageTag("tr-TR")

    val savedCities: Flow<List<CityStation>> = dao.observeSavedCities().map { list ->
        list.map { it.toDomain() }
    }

    val cachedWeatherMap: Flow<Map<Int, FullWeatherData>> = dao.observeAllCaches().map { rows ->
        rows.mapNotNull { row ->
            runCatching {
                weatherAdapter.fromJson(row.payloadJson)?.copy(isFromCache = true)
            }.getOrNull()?.let { row.merkezId to it }
        }.toMap()
    }

    suspend fun ensureDefaultCitiesSeeded() = withContext(Dispatchers.IO) {
        if (dao.getSavedCitiesOnce().isEmpty()) {
            val defaults = listOf("Ankara", "İstanbul", "İzmir")
            defaults.forEach { name ->
                val seed = TurkeyProvinces.findByName(name) ?: return@forEach
                dao.upsertCity(
                    SavedCityEntity(
                        merkezId = seed.defaultMerkezId,
                        il = seed.name,
                        ilce = "Merkez",
                        ilPlaka = seed.plate,
                        sondurumIstNo = null,
                        saatlikIstNo = null,
                        gunlukIstNo = null,
                        latitude = seed.lat,
                        longitude = seed.lon,
                        altitudeMeters = null
                    )
                )
            }
        }
    }

    suspend fun getCachedWeather(merkezId: Int): FullWeatherData? = withContext(Dispatchers.IO) {
        val row = dao.getCache(merkezId) ?: return@withContext null
        runCatching {
            weatherAdapter.fromJson(row.payloadJson)?.copy(isFromCache = true)
        }.getOrNull()
    }

    suspend fun saveCity(station: CityStation) = withContext(Dispatchers.IO) {
        dao.upsertCity(station.toEntity())
    }

    suspend fun removeCity(merkezId: Int) = withContext(Dispatchers.IO) {
        dao.deleteCity(merkezId)
    }

    suspend fun fetchDistrictsForProvince(provinceName: String): Result<List<CityStation>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val list = api.getDistrictsOfProvince(provinceName)
                    .ifEmpty { api.searchProvince(provinceName) }
                list.mapNotNull { it.toDomain() }
                    .sortedBy { it.ilce }
            }
        }

    suspend fun resolveProvinceStation(provinceName: String): CityStation? =
        withContext(Dispatchers.IO) {
            val remote = runCatching {
                val results = api.searchProvince(provinceName)
                results.firstOrNull {
                    it.ilce.isNullOrBlank() || it.ilce.equals("Merkez", ignoreCase = true)
                } ?: results.firstOrNull()
            }.getOrNull()?.toDomain()

            if (remote != null) {
                return@withContext remote
            }

            TurkeyProvinces.findByName(provinceName)?.let { seed ->
                CityStation(
                    merkezId = seed.defaultMerkezId,
                    il = seed.name,
                    ilce = "Merkez",
                    ilPlaka = seed.plate,
                    sondurumIstNo = null,
                    saatlikIstNo = null,
                    gunlukIstNo = null,
                    latitude = seed.lat,
                    longitude = seed.lon
                )
            }
        }

    private data class GeocodedLocation(
        val province: String?,
        val districtCandidates: List<String>
    )

    suspend fun findNearestStationForLocation(
        lat: Double,
        lon: Double,
        context: Context? = null
    ): CityStation = withContext(Dispatchers.IO) {
        // 1. Reverse-geocode GPS coordinates collecting province + all district candidates
        val geocoded = context?.let { reverseGeocodeIlIlce(it, lat, lon) }
        val geocodedProvince = geocoded?.province?.let { raw ->
            val cleaned = cleanLocationToken(raw)
            TurkeyProvinces.findByName(cleaned)
                ?: TurkeyProvinces.all.firstOrNull { seed ->
                    val nSeed = TurkeyProvinces.normalizeForSearch(seed.name)
                    val nClean = TurkeyProvinces.normalizeForSearch(cleaned)
                    nClean.isNotBlank() && (nClean.contains(nSeed) || nSeed.contains(nClean))
                }
        }

        val normalizedCandidates = geocoded?.districtCandidates
            .orEmpty()
            .map { TurkeyProvinces.normalizeForSearch(cleanLocationToken(it)) }
            .filter { it.length >= 2 }
            .distinct()

        // If geocoder returned a province, search it first; otherwise search the 3 nearest provinces
        // so border-area districts (e.g. Keşan in Edirne near Tekirdağ/Çanakkale) are always found.
        val provincesToSearch = if (geocodedProvince != null) {
            listOf(geocodedProvince) +
                TurkeyProvinces.all
                    .filter { it.plate != geocodedProvince.plate }
                    .sortedBy { haversineKm(lat, lon, it.lat, it.lon) }
                    .take(1)
        } else {
            TurkeyProvinces.all
                .sortedBy { haversineKm(lat, lon, it.lat, it.lon) }
                .take(3)
        }

        val allDistricts = mutableListOf<CityStation>()
        for ((index, provinceSeed) in provincesToSearch.withIndex()) {
            val fetched = fetchDistrictsForProvince(provinceSeed.name).getOrDefault(emptyList())
            allDistricts += fetched
            if (index == 0 && geocodedProvince != null && fetched.isNotEmpty()) {
                // Fast exact match inside the geocoded province
                val match = matchDistrictByName(fetched, normalizedCandidates)
                if (match != null) return@withContext match
                // If we already have valid GPS-located districts in the exact geocoded province,
                // don't accidentally jump across province borders during coordinate matching.
                val coordMatch = pickClosestResidentialStation(fetched, lat, lon, normalizedCandidates)
                if (coordMatch != null) return@withContext coordMatch
            }
        }

        if (allDistricts.isNotEmpty()) {
            val nameMatch = matchDistrictByName(allDistricts, normalizedCandidates)
            if (nameMatch != null) return@withContext nameMatch

            val coordMatch = pickClosestResidentialStation(allDistricts, lat, lon, normalizedCandidates)
            if (coordMatch != null) return@withContext coordMatch
        }

        // 3. Fallback to primary province center station
        val fallbackProvince = geocodedProvince ?: TurkeyProvinces.findNearest(lat, lon)
        resolveProvinceStation(fallbackProvince.name) ?: CityStation(
            merkezId = fallbackProvince.defaultMerkezId,
            il = fallbackProvince.name,
            ilce = "Merkez",
            ilPlaka = fallbackProvince.plate,
            sondurumIstNo = null,
            saatlikIstNo = null,
            gunlukIstNo = null,
            latitude = fallbackProvince.lat,
            longitude = fallbackProvince.lon
        )
    }

    private fun matchDistrictByName(
        districts: List<CityStation>,
        normalizedCandidates: List<String>
    ): CityStation? {
        if (normalizedCandidates.isEmpty()) return null

        // Pass 1: Exact Turkish-normalized match on any candidate (in priority order)
        for (candidate in normalizedCandidates) {
            if (candidate == "merkez") continue
            val exact = districts.firstOrNull {
                TurkeyProvinces.normalizeForSearch(it.ilce) == candidate
            }
            if (exact != null) return exact
        }

        // Pass 2: Safe substring/partial match excluding special border/airport stations unless explicitly named
        for (candidate in normalizedCandidates) {
            if (candidate.length < 3 || candidate == "merkez") continue
            val partial = districts
                .filter { station ->
                    val dNorm = TurkeyProvinces.normalizeForSearch(station.ilce)
                    val isSpecial = isSpecialNonDistrictStation(dNorm) &&
                        !normalizedCandidates.any { c -> specialStationKeywords.any { kw -> c.contains(kw) } }
                    !isSpecial && dNorm.length >= 3 && dNorm != "merkez" &&
                        (candidate.contains(dNorm) || dNorm.contains(candidate))
                }
                .minByOrNull { abs(it.ilce.length - candidate.length) }
            if (partial != null) return partial
        }

        return null
    }

    private fun pickClosestResidentialStation(
        districts: List<CityStation>,
        lat: Double,
        lon: Double,
        normalizedCandidates: List<String>
    ): CityStation? {
        // Ignore stations whose coordinates fell back to Turkey's default (39.0, 35.0)
        val withRealCoords = districts.filter {
            !(abs(it.latitude - 39.0) < 0.01 && abs(it.longitude - 35.0) < 0.01) &&
                it.latitude in 35.0..43.0 &&
                it.longitude in 25.0..45.5
        }
        val pool = if (withRealCoords.isNotEmpty()) withRealCoords else return null

        val userExplicitlyNamedSpecial = normalizedCandidates.any { c ->
            specialStationKeywords.any { kw -> c.contains(kw) }
        }
        val residentialPool = if (userExplicitlyNamedSpecial) {
            pool
        } else {
            pool.filter { it.isGpsDistrict && !isSpecialNonDistrictStation(TurkeyProvinces.normalizeForSearch(it.ilce)) }
                .ifEmpty {
                    pool.filterNot { isSpecialNonDistrictStation(TurkeyProvinces.normalizeForSearch(it.ilce)) }
                        .ifEmpty { pool }
                }
        }

        // Always pick the true closest station by GPS distance (never jump away to a distant district like Lalapaşa)
        return residentialPool.minByOrNull {
            haversineKm(lat, lon, it.latitude, it.longitude)
        }
    }

    private fun isSpecialNonDistrictStation(normalizedIlce: String): Boolean =
        specialStationKeywords.any { kw -> normalizedIlce.contains(kw) }

    private fun cleanLocationToken(raw: String): String =
        raw.replace("Province", "", ignoreCase = true)
            .replace("District", "", ignoreCase = true)
            .replace("İlçesi", "", ignoreCase = true)
            .replace("Ilcesi", "", ignoreCase = true)
            .replace("Belediyesi", "", ignoreCase = true)
            .replace("Valiliği", "", ignoreCase = true)
            .replace("İli", "", ignoreCase = true)
            .trim()

    private suspend fun reverseGeocodeIlIlce(
        context: Context,
        lat: Double,
        lon: Double
    ): GeocodedLocation? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, trLocale)
        val addresses: List<Address> = withTimeoutOrNull(4_000L) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lon, 5) { list ->
                            if (cont.isActive) cont.resume(list)
                        }
                    }
                } else {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(lat, lon, 5).orEmpty()
                }
            }.getOrDefault(emptyList())
        }.orEmpty()

        if (addresses.isEmpty()) return null

        var province: String? = null
        val candidates = linkedSetOf<String>()
        val slashRegex = Regex("([^,/0-9]+?)\\s*/\\s*([^,/]+)")

        for (addr in addresses) {
            if (province.isNullOrBlank() && !addr.adminArea.isNullOrBlank()) {
                province = addr.adminArea
            }
            val adminNorm = addr.adminArea?.let { TurkeyProvinces.normalizeForSearch(cleanLocationToken(it)) }.orEmpty()

            fun addIfUseful(raw: String?) {
                val cleaned = raw?.let { cleanLocationToken(it) }.orEmpty()
                if (cleaned.length < 2) return
                val norm = TurkeyProvinces.normalizeForSearch(cleaned)
                if (norm == adminNorm || norm == "turkiye" || norm == "turkey") return
                candidates += cleaned
            }

            // Priority 1: subAdminArea (standard ilçe field on Android)
            addIfUseful(addr.subAdminArea)
            // Priority 2: locality (often holds actual ilçe like "Keşan" when subAdminArea is province or null)
            addIfUseful(addr.locality)
            // Priority 3: Turkish addressLine pattern like "22800 Keşan/Edirne, Türkiye"
            val line0 = addr.getAddressLine(0).orEmpty()
            slashRegex.findAll(line0).forEach { m ->
                val left = m.groupValues[1].trim()
                val right = m.groupValues[2].trim()
                addIfUseful(left)
                if (province.isNullOrBlank() && right.length >= 2) {
                    province = right
                }
            }
            // Priority 4: subLocality fallback
            addIfUseful(addr.subLocality)
        }

        if (province.isNullOrBlank() && candidates.isEmpty()) return null
        return GeocodedLocation(province = province, districtCandidates = candidates.toList())
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        return 2 * r * atan2(sqrt(a), sqrt(1 - a))
    }

    suspend fun fetchWeatherForCity(
        merkezId: Int,
        fallbackStation: CityStation? = null
    ): Result<FullWeatherData> = withContext(Dispatchers.IO) {
        val knownCity = fallbackStation ?: dao.getCityById(merkezId)?.toDomain()
            ?: TurkeyProvinces.all.firstOrNull { it.defaultMerkezId == merkezId }?.let { seed ->
                CityStation(
                    merkezId = seed.defaultMerkezId,
                    il = seed.name,
                    ilce = "Merkez",
                    ilPlaka = seed.plate,
                    sondurumIstNo = null,
                    saatlikIstNo = null,
                    gunlukIstNo = null,
                    latitude = seed.lat,
                    longitude = seed.lon
                )
            }

        try {
            // Resolve full MGM station metadata if station IDs are missing
            val resolvedStation = if (knownCity != null &&
                (knownCity.saatlikIstNo == null || knownCity.gunlukIstNo == null)
            ) {
                runCatching {
                    val response = if (knownCity.ilce.isNotBlank() &&
                        !knownCity.ilce.equals("Merkez", ignoreCase = true)
                    ) {
                        api.searchDistrict(knownCity.il, knownCity.ilce)
                    } else {
                        api.searchProvince(knownCity.il)
                    }
                    val knownNorm = TurkeyProvinces.normalizeForSearch(knownCity.ilce)
                    response.firstOrNull { it.merkezId == merkezId }?.toDomain()
                        ?: response.firstOrNull {
                            TurkeyProvinces.normalizeForSearch(it.ilce.orEmpty()) == knownNorm
                        }?.toDomain()
                        ?: knownCity
                }.getOrNull() ?: knownCity
            } else {
                knownCity ?: throw IllegalStateException("Şehir istasyon bilgisi bulunamadı.")
            }

            val fullData = coroutineScope {
                val currentDeferred = async {
                    val list = runCatching { api.getCurrentByMerkezId(resolvedStation.merkezId) }
                        .getOrNull()
                    if (!list.isNullOrEmpty()) {
                        list.first()
                    } else {
                        resolvedStation.sondurumIstNo?.let {
                            api.getCurrentByStationNo(it).firstOrNull()
                        }
                    }
                }

                val hourlyDeferred = async {
                    fetchHourlyWithFallback(resolvedStation)
                }

                val dailyDeferred = async {
                    val istNo = resolvedStation.gunlukIstNo ?: resolvedStation.merkezId
                    runCatching { api.getDailyForecast(istNo).firstOrNull() }.getOrNull()
                }

                val rawCurrent = currentDeferred.await()
                    ?: throw IllegalStateException("MGM anlık gözlem verisi alınamadı.")
                val rawHourly = hourlyDeferred.await()
                val rawDaily = dailyDeferred.await()

                val current = CurrentObservation(
                    temperature = rawCurrent.sicaklik.cleanMgm(),
                    humidity = rawCurrent.nem.cleanMgm()?.roundToInt(),
                    windSpeedKmh = rawCurrent.ruzgarHiz.cleanMgm(),
                    windDirectionDeg = rawCurrent.ruzgarYon.cleanMgm()?.roundToInt(),
                    pressureHpa = rawCurrent.aktuelBasinc.cleanMgm(),
                    seaLevelPressureHpa = rawCurrent.denizeIndirgenmisBasinc.cleanMgm(),
                    visibilityMeters = rawCurrent.gorus.cleanMgm()?.roundToInt(),
                    rainTodayMm = rawCurrent.yagis00Now.cleanMgm() ?: rawCurrent.yagis24Saat.cleanMgm(),
                    seaTemperature = rawCurrent.denizSicaklik.cleanMgm(),
                    cloudinessPercent = rawCurrent.kapalilik.cleanMgm()?.roundToInt(),
                    snowHeightCm = rawCurrent.karYukseklik.cleanMgm()?.roundToInt(),
                    conditionCode = rawCurrent.hadiseKodu?.trim().orEmpty().ifEmpty { "PB" },
                    observedAtIso = rawCurrent.veriZamani
                )

                val rawHourlyPoints = rawHourly.mapNotNull { item ->
                    val iso = item.tarih ?: return@mapNotNull null
                    val parsedDate = parseIsoDate(iso) ?: return@mapNotNull null
                    parsedDate to item
                }.sortedBy { it.first.time }

                // Expand MGM 3-hour blocks smoothly to 1-hour steps spanning today & tomorrow
                val hourlyPoints = buildHourlyTimeline(
                    rawPairs = rawHourlyPoints,
                    fallbackCondition = current.conditionCode
                )

                val dailyPoints = rawDaily?.toDailyPoints().orEmpty()

                FullWeatherData(
                    station = resolvedStation,
                    current = current,
                    hourly = hourlyPoints,
                    daily = dailyPoints,
                    fetchedAtMillis = System.currentTimeMillis(),
                    isFromCache = false
                )
            }

            // Persist resolved station metadata & weather payload in Room cache
            dao.upsertCity(resolvedStation.toEntity())
            val json = weatherAdapter.toJson(fullData)
            dao.upsertCache(
                WeatherCacheEntity(
                    merkezId = fullData.station.merkezId,
                    payloadJson = json,
                    fetchedAtMillis = fullData.fetchedAtMillis
                )
            )
            // Also index under requested merkezId if MGM returned a refined station ID
            if (resolvedStation.merkezId != merkezId) {
                dao.upsertCache(
                    WeatherCacheEntity(
                        merkezId = merkezId,
                        payloadJson = json,
                        fetchedAtMillis = fullData.fetchedAtMillis
                    )
                )
            }

            Result.success(fullData)
        } catch (t: Throwable) {
            val cached = getCachedWeather(merkezId)
                ?: knownCity?.let { getCachedWeather(it.merkezId) }
            if (cached != null) {
                Result.success(cached.copy(isFromCache = true))
            } else {
                Result.failure(t)
            }
        }
    }

    private suspend fun fetchHourlyWithFallback(
        station: CityStation
    ): List<com.example.data.remote.MgmHourlyItemDto> {
        val candidates = linkedSetOf<Int>()
        station.saatlikIstNo?.takeIf { it > 0 }?.let { candidates += it }
        station.sondurumIstNo?.takeIf { it > 0 }?.let { candidates += it }
        station.gunlukIstNo?.takeIf { it > 0 }?.let { candidates += it }
        candidates += station.merkezId

        for (istNo in candidates) {
            val items = runCatching { api.getHourlyForecast(istNo).firstOrNull()?.tahmin.orEmpty() }
                .getOrDefault(emptyList())
            if (items.isNotEmpty()) return items
        }

        // District may not have its own hourly station — fallback to province center's hourly station
        val provinceCenter = runCatching {
            val list = api.searchProvince(station.il)
            list.firstOrNull {
                it.ilce.isNullOrBlank() || it.ilce.equals("Merkez", ignoreCase = true)
            } ?: list.firstOrNull()
        }.getOrNull()

        val provinceCandidates = listOfNotNull(
            provinceCenter?.saatlikTahminIstNo?.takeIf { it > 0 },
            provinceCenter?.sondurumIstNo?.takeIf { it > 0 },
            provinceCenter?.gunlukTahminIstNo?.takeIf { it > 0 }
        )
        for (istNo in provinceCandidates) {
            val items = runCatching { api.getHourlyForecast(istNo).firstOrNull()?.tahmin.orEmpty() }
                .getOrDefault(emptyList())
            if (items.isNotEmpty()) return items
        }
        return emptyList()
    }

    private fun buildHourlyTimeline(
        rawPairs: List<Pair<java.util.Date, com.example.data.remote.MgmHourlyItemDto>>,
        fallbackCondition: String
    ): List<HourlyPoint> {
        if (rawPairs.isEmpty()) return emptyList()
        val nowMillis = System.currentTimeMillis()
        val todayCal = Calendar.getInstance(istanbulTimeZone)
        val todayYear = todayCal.get(Calendar.YEAR)
        val todayDay = todayCal.get(Calendar.DAY_OF_YEAR)
        val tomorrowCal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomorrowYear = tomorrowCal.get(Calendar.YEAR)
        val tomorrowDay = tomorrowCal.get(Calendar.DAY_OF_YEAR)
        val hourFmt = SimpleDateFormat("HH:mm", trLocale).apply { timeZone = istanbulTimeZone }
        val isoFmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).apply { timeZone = istanbulTimeZone }
        val dayFmt = SimpleDateFormat("EEE", trLocale).apply { timeZone = istanbulTimeZone }

        fun dayMeta(date: java.util.Date): Pair<String, Boolean> {
            val c = Calendar.getInstance(istanbulTimeZone).apply { time = date }
            val y = c.get(Calendar.YEAR)
            val d = c.get(Calendar.DAY_OF_YEAR)
            return when {
                y == todayYear && d == todayDay -> "Bugün" to false
                y == tomorrowYear && d == tomorrowDay -> "Yarın" to true
                else -> dayFmt.format(date).replaceFirstChar { it.uppercase(trLocale) } to true
            }
        }

        val expanded = mutableListOf<HourlyPoint>()
        for (i in rawPairs.indices) {
            val (startDate, item) = rawPairs[i]
            val startTemp = item.sicaklik.cleanMgm()
            val startFeels = item.hissedilenSicaklik.cleanMgm() ?: startTemp
            val startHum = item.nem.cleanMgm()
            val windSpeed = (item.ruzgarHiz ?: item.ruzgarHizi).cleanMgm()
            val windDir = (item.ruzgarYon ?: item.ruzgarYonu).cleanMgm()?.roundToInt()
            val cond = item.hadise?.trim().orEmpty().ifEmpty { fallbackCondition }
            val precip = item.yagis.cleanMgm()
            val apiProb = (item.yagisIhtimali ?: item.yagisOlasiligi).cleanMgm()?.roundToInt()

            val (dLabel, isNext) = dayMeta(startDate)
            val startHumInt = startHum?.roundToInt()
            expanded += HourlyPoint(
                timestampIso = item.tarih ?: isoFmt.format(startDate),
                hourLabel = hourFmt.format(startDate),
                temperature = startTemp?.roundToInt(),
                feelsLike = startFeels?.roundToInt(),
                humidity = startHumInt,
                windSpeedKmh = windSpeed,
                windDirectionDeg = windDir,
                maxWindSpeedKmh = item.maksimumRuzgarHiz.cleanMgm(),
                conditionCode = cond,
                dayLabel = dLabel,
                isNextDay = isNext,
                precipMm = precip,
                precipProbability = MgmConditionMapper.estimatePrecipitationProbability(
                    code = cond,
                    humidity = startHumInt,
                    precipMm = precip,
                    apiProbability = apiProb
                )
            )

            // Smoothly interpolate 1-hour steps if MGM sends 3-hour blocks
            val nextPair = rawPairs.getOrNull(i + 1) ?: continue
            val hoursBetween = ((nextPair.first.time - startDate.time) / 3_600_000L).toInt()
            if (hoursBetween in 2..4) {
                val endTemp = nextPair.second.sicaklik.cleanMgm() ?: startTemp
                val endFeels = nextPair.second.hissedilenSicaklik.cleanMgm() ?: endTemp
                val endHum = nextPair.second.nem.cleanMgm() ?: startHum
                for (step in 1 until hoursBetween) {
                    val t = step.toDouble() / hoursBetween.toDouble()
                    val stepDate = java.util.Date(startDate.time + step * 3_600_000L)
                    val (sLabel, sNext) = dayMeta(stepDate)
                    val stepHumInt = if (startHum != null && endHum != null) {
                        (startHum + (endHum - startHum) * t).roundToInt()
                    } else {
                        startHum?.roundToInt()
                    }
                    expanded += HourlyPoint(
                        timestampIso = isoFmt.format(stepDate),
                        hourLabel = hourFmt.format(stepDate),
                        temperature = if (startTemp != null && endTemp != null) {
                            (startTemp + (endTemp - startTemp) * t).roundToInt()
                        } else {
                            startTemp?.roundToInt()
                        },
                        feelsLike = if (startFeels != null && endFeels != null) {
                            (startFeels + (endFeels - startFeels) * t).roundToInt()
                        } else {
                            startFeels?.roundToInt()
                        },
                        humidity = stepHumInt,
                        windSpeedKmh = windSpeed,
                        windDirectionDeg = windDir,
                        maxWindSpeedKmh = item.maksimumRuzgarHiz.cleanMgm(),
                        conditionCode = cond,
                        dayLabel = sLabel,
                        isNextDay = sNext,
                        precipMm = precip,
                        precipProbability = MgmConditionMapper.estimatePrecipitationProbability(
                            code = cond,
                            humidity = stepHumInt,
                            precipMm = precip,
                            apiProbability = apiProb
                        )
                    )
                }
            }
        }

        val upcoming = expanded.filter { point ->
            val dt = parseIsoDate(point.timestampIso)
            dt == null || dt.time >= nowMillis - 30 * 60_000L
        }
        return (if (upcoming.isNotEmpty()) upcoming else expanded).take(48)
    }

    private fun MgmDailyDto.toDailyPoints(): List<DailyPoint> {
        val raw = listOf(
            RawDay(tarihGun0, hadiseGun0, enDusukGun0, enYuksekGun0, enDusukNemGun0, enYuksekNemGun0, ruzgarHizGun0, ruzgarYonGun0),
            RawDay(tarihGun1, hadiseGun1, enDusukGun1, enYuksekGun1, enDusukNemGun1, enYuksekNemGun1, ruzgarHizGun1, ruzgarYonGun1),
            RawDay(tarihGun2, hadiseGun2, enDusukGun2, enYuksekGun2, enDusukNemGun2, enYuksekNemGun2, ruzgarHizGun2, ruzgarYonGun2),
            RawDay(tarihGun3, hadiseGun3, enDusukGun3, enYuksekGun3, enDusukNemGun3, enYuksekNemGun3, ruzgarHizGun3, ruzgarYonGun3),
            RawDay(tarihGun4, hadiseGun4, enDusukGun4, enYuksekGun4, enDusukNemGun4, enYuksekNemGun4, ruzgarHizGun4, ruzgarYonGun4),
            RawDay(tarihGun5, hadiseGun5, enDusukGun5, enYuksekGun5, enDusukNemGun5, enYuksekNemGun5, ruzgarHizGun5, ruzgarYonGun5)
        )
        return raw.mapIndexedNotNull { idx, day ->
            val iso = day.date ?: return@mapIndexedNotNull null
            val (shortDay, fullDay) = formatDayFromIso(iso, idx)
            DailyPoint(
                dateIso = iso,
                dayShortLabel = shortDay,
                dayFullLabel = fullDay,
                minTemp = day.min.cleanMgm()?.roundToInt(),
                maxTemp = day.max.cleanMgm()?.roundToInt(),
                minHumidity = day.minHum.cleanMgm()?.roundToInt(),
                maxHumidity = day.maxHum.cleanMgm()?.roundToInt(),
                windSpeedKmh = day.wind.cleanMgm(),
                windDirectionDeg = day.windDir.cleanMgm()?.roundToInt(),
                conditionCode = day.code?.trim().orEmpty().ifEmpty { "PB" }
            )
        }
    }

    private data class RawDay(
        val date: String?,
        val code: String?,
        val min: Double?,
        val max: Double?,
        val minHum: Double?,
        val maxHum: Double?,
        val wind: Double?,
        val windDir: Double?
    )

    private fun formatHourFromIso(iso: String): String {
        val date = parseIsoDate(iso) ?: return iso.takeLast(5).ifEmpty { "—" }
        val fmt = SimpleDateFormat("HH:mm", trLocale).apply { timeZone = istanbulTimeZone }
        return fmt.format(date)
    }

    private fun formatDayFromIso(iso: String, index: Int): Pair<String, String> {
        val date = parseIsoDate(iso)
        if (date == null) return Pair("Gün ${index + 1}", "Gün ${index + 1}")
        val trTz = istanbulTimeZone
        val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = trTz }
        val todayCal = Calendar.getInstance(trTz)
        val todayKey = keyFmt.format(todayCal.time)
        val tomorrowKey = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }.let { keyFmt.format(it.time) }
        val itemKey = iso.take(10).takeIf { it.matches(Regex("\\d{4}-\\d{2}-\\d{2}")) } ?: keyFmt.format(date)

        val shortFmt = SimpleDateFormat("EEE", trLocale).apply { timeZone = trTz }
        val fullFmt = SimpleDateFormat("EEEE, d MMM", trLocale).apply { timeZone = trTz }
        val shortLabel = when (itemKey) {
            todayKey -> "Bugün"
            tomorrowKey -> "Yarın"
            else -> shortFmt.format(date).replaceFirstChar { it.uppercase(trLocale) }
        }
        val fullLabel = when (itemKey) {
            todayKey -> "Bugün"
            tomorrowKey -> "Yarın"
            else -> fullFmt.format(date).replaceFirstChar { it.uppercase(trLocale) }
        }
        return shortLabel to fullLabel
    }

    fun parseIsoDate(iso: String?): java.util.Date? = Companion.parseIsoDate(iso)

    private fun MgmStationDto.toDomain(): CityStation? {
        val id = merkezId ?: return null
        val province = il?.trim().orEmpty()
        if (province.isEmpty()) return null
        return CityStation(
            merkezId = id,
            il = province,
            ilce = ilce?.trim().orEmpty().ifEmpty { "Merkez" },
            ilPlaka = ilPlaka ?: 0,
            sondurumIstNo = sondurumIstNo,
            saatlikIstNo = saatlikTahminIstNo,
            gunlukIstNo = gunlukTahminIstNo,
            latitude = enlem ?: 39.0,
            longitude = boylam ?: 35.0,
            altitudeMeters = yukseklik,
            isGpsDistrict = gps != 0
        )
    }

    private fun CityStation.toEntity() = SavedCityEntity(
        merkezId = merkezId,
        il = il,
        ilce = ilce,
        ilPlaka = ilPlaka,
        sondurumIstNo = sondurumIstNo,
        saatlikIstNo = saatlikIstNo,
        gunlukIstNo = gunlukIstNo,
        latitude = latitude,
        longitude = longitude,
        altitudeMeters = altitudeMeters
    )

    private fun SavedCityEntity.toDomain() = CityStation(
        merkezId = merkezId,
        il = il,
        ilce = ilce,
        ilPlaka = ilPlaka,
        sondurumIstNo = sondurumIstNo,
        saatlikIstNo = saatlikIstNo,
        gunlukIstNo = gunlukIstNo,
        latitude = latitude,
        longitude = longitude,
        altitudeMeters = altitudeMeters
    )

    companion object {
        private val istanbulTimeZone: TimeZone = TimeZone.getTimeZone("Europe/Istanbul")

        private val specialStationKeywords = listOf(
            "kapikule", "sinir", "gumruk", "havalimani", "havaalani", "havacilik",
            "liman", "baraj", "radar", "fener", "tesis", "milli park", "kayak",
            "yayla", "kampus", "universite", "osb", "sanayi"
        )

        fun isNightNow(): Boolean {
            val hour = Calendar.getInstance(istanbulTimeZone).get(Calendar.HOUR_OF_DAY)
            return hour < 6 || hour >= 20
        }

        fun formatTimeMillis(millis: Long): String {
            val fmt = SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr-TR")).apply {
                timeZone = istanbulTimeZone
            }
            return fmt.format(java.util.Date(millis))
        }

        fun parseIsoDate(iso: String?): java.util.Date? {
            if (iso.isNullOrBlank()) return null
            val patterns = listOf(
                "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                "yyyy-MM-dd'T'HH:mm:ss",
                "yyyy-MM-dd"
            )
            for (pattern in patterns) {
                try {
                    val fmt = SimpleDateFormat(pattern, Locale.US).apply {
                        timeZone = if (pattern.endsWith("'Z'")) {
                            TimeZone.getTimeZone("UTC")
                        } else {
                            istanbulTimeZone
                        }
                    }
                    val parsed = fmt.parse(iso)
                    if (parsed != null) return parsed
                } catch (_: Exception) {
                }
            }
            return null
        }

        /**
         * Guarantees strict 24-hour HH:mm representation (00:00–23:59) in Europe/Istanbul time, never 12-hour AM/PM.
         */
        fun format24HourLabel(rawLabel: String?, timestampIso: String? = null): String {
            val fromIso = parseIsoDate(timestampIso)
            if (fromIso != null) {
                return SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr-TR")).apply {
                    timeZone = istanbulTimeZone
                }.format(fromIso)
            }
            val cleaned = rawLabel?.trim().orEmpty()
            if (cleaned.isEmpty()) return "—"
            val upper = cleaned.uppercase(Locale.US)
            if (upper.contains("AM") || upper.contains("PM")) {
                val parsed12 = runCatching {
                    SimpleDateFormat("h:mm a", Locale.US).apply {
                        timeZone = istanbulTimeZone
                    }.parse(upper)
                        ?: SimpleDateFormat("hh:mm a", Locale.US).apply {
                            timeZone = istanbulTimeZone
                        }.parse(upper)
                }.getOrNull()
                if (parsed12 != null) {
                    return SimpleDateFormat("HH:mm", Locale.forLanguageTag("tr-TR")).apply {
                        timeZone = istanbulTimeZone
                    }.format(parsed12)
                }
            }
            val match = Regex("^(\\d{1,2}):(\\d{2})").find(cleaned)
            if (match != null) {
                val hh = match.groupValues[1].toIntOrNull()?.coerceIn(0, 23) ?: return cleaned.take(5)
                val mm = match.groupValues[2]
                return String.format(Locale.US, "%02d:%s", hh, mm)
            }
            return cleaned.take(5)
        }
    }
}
