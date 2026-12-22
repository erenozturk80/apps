package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.GokyuzuApplication
import com.example.data.alerts.NextDayAlertReport
import com.example.data.alerts.WeatherAlertEvaluator
import com.example.data.alerts.WeatherNotificationHelper
import com.example.data.model.AppPreferences
import com.example.data.model.CityStation
import com.example.data.model.FullWeatherData
import com.example.data.model.PressureUnit
import com.example.data.model.ProvinceSeed
import com.example.data.model.ThemeMode
import com.example.data.model.TurkeyProvinces
import com.example.data.model.WidgetThemeStyle
import com.example.data.model.WindUnit
import com.example.widget.WidgetSupport
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface WeatherLoadState {
    data object Loading : WeatherLoadState
    data class Success(val data: FullWeatherData) : WeatherLoadState
    data class Error(val message: String) : WeatherLoadState
}

data class MainUiState(
    val weatherState: WeatherLoadState = WeatherLoadState.Loading,
    val savedCities: List<CityStation> = emptyList(),
    val cachedWeatherMap: Map<Int, FullWeatherData> = emptyMap(),
    val preferences: AppPreferences = AppPreferences(),
    val searchQuery: String = "",
    val provinceResults: List<ProvinceSeed> = TurkeyProvinces.all,
    val expandedProvince: String? = null,
    val districtResults: List<CityStation> = emptyList(),
    val isLoadingDistricts: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLocating: Boolean = false,
    val snackbarMessage: String? = null,
    val nextDayAlertReport: NextDayAlertReport? = null,
    val prefsLoaded: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as GokyuzuApplication
    private val repository = app.weatherRepository
    private val prefsRepo = app.preferencesRepository

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()
    private var activeWeatherJob: Job? = null

    init {
        viewModelScope.launch {
            prefsRepo.preferences.collect { prefs ->
                _uiState.update { state ->
                    val currentWeather = (state.weatherState as? WeatherLoadState.Success)?.data
                    state.copy(
                        preferences = prefs,
                        prefsLoaded = true,
                        nextDayAlertReport = currentWeather?.let {
                            WeatherAlertEvaluator.evaluateNextDay(it, prefs)
                        }
                    )
                }
            }
        }
        viewModelScope.launch {
            repository.savedCities.collect { cities ->
                _uiState.update { it.copy(savedCities = cities) }
            }
        }
        viewModelScope.launch {
            repository.cachedWeatherMap.collect { map ->
                _uiState.update { it.copy(cachedWeatherMap = map) }
            }
        }
        viewModelScope.launch {
            val initialPrefs = prefsRepo.getOnce()
            loadWeather(initialPrefs.activeMerkezId, showLoadingIfEmpty = true)
            // Pre-warm saved cities quietly so horizontal city swiping is instant
            val saved = repository.savedCities
            launch {
                saved.collect { list ->
                    if (list.isNotEmpty()) {
                        list.take(10).forEach { city ->
                            if (city.merkezId != _uiState.value.preferences.activeMerkezId &&
                                !_uiState.value.cachedWeatherMap.containsKey(city.merkezId)
                            ) {
                                repository.fetchWeatherForCity(city.merkezId, city)
                            }
                        }
                    }
                }
            }
        }
    }

    fun loadWeather(
        merkezId: Int,
        fallbackStation: CityStation? = null,
        showLoadingIfEmpty: Boolean = false
    ) {
        activeWeatherJob?.cancel()
        activeWeatherJob = viewModelScope.launch {
            val cached = repository.getCachedWeather(merkezId)
            if (cached != null && _uiState.value.weatherState !is WeatherLoadState.Success) {
                _uiState.update { it.copy(weatherState = WeatherLoadState.Success(cached)) }
            } else if (showLoadingIfEmpty && cached == null) {
                _uiState.update { it.copy(weatherState = WeatherLoadState.Loading) }
            }

            _uiState.update { it.copy(isRefreshing = true) }
            val result = repository.fetchWeatherForCity(merkezId, fallbackStation)
            result.fold(
                onSuccess = { data ->
                    val currentPrefs = _uiState.value.preferences
                    val report = WeatherAlertEvaluator.evaluateNextDay(data, currentPrefs)
                    _uiState.update {
                        it.copy(
                            weatherState = WeatherLoadState.Success(data),
                            isRefreshing = false,
                            nextDayAlertReport = report
                        )
                    }
                    if (!data.isFromCache &&
                        currentPrefs.alertsEnabled &&
                        report.shouldNotify &&
                        report.dedupKey != currentPrefs.lastAlertSentKey
                    ) {
                        val sent = WeatherNotificationHelper.showNextDayAlert(app, report)
                        if (sent) {
                            prefsRepo.setLastAlertSentKey(report.dedupKey)
                        }
                    }
                    // If this is also the widget city (or widget city matches active), refresh widgets
                    if (data.station.merkezId == currentPrefs.widgetMerkezId ||
                        merkezId == currentPrefs.widgetMerkezId
                    ) {
                        WidgetSupport.updateAllWidgets(app)
                    }
                },
                onFailure = { error ->
                    val msg = error.message?.takeIf { it.isNotBlank() }
                        ?: "MGM servisine şu an ulaşılamıyor. İnternet bağlantınızı kontrol edin."
                    _uiState.update { state ->
                        val nextWeatherState = if (state.weatherState is WeatherLoadState.Success) {
                            state.weatherState
                        } else {
                            WeatherLoadState.Error(msg)
                        }
                        state.copy(
                            weatherState = nextWeatherState,
                            isRefreshing = false,
                            snackbarMessage = if (state.weatherState is WeatherLoadState.Success) {
                                "Güncellenemedi • Önbellek gösteriliyor"
                            } else {
                                null
                            }
                        )
                    }
                }
            )
        }
    }

    fun refreshActiveWeather() {
        val activeId = _uiState.value.preferences.activeMerkezId
        loadWeather(activeId, showLoadingIfEmpty = false)
    }

    fun selectCity(
        station: CityStation,
        markAsManual: Boolean = true,
        syncWidget: Boolean = true,
        accuracyMeters: Float? = null
    ) {
        viewModelScope.launch {
            repository.saveCity(station)
            prefsRepo.setActiveMerkezId(station.merkezId)
            if (syncWidget) {
                prefsRepo.setWidgetMerkezId(station.merkezId)
            }
            if (markAsManual) {
                prefsRepo.setManualCitySelected(true)
            }
            val cached = repository.getCachedWeather(station.merkezId)
            if (cached != null) {
                _uiState.update { it.copy(weatherState = WeatherLoadState.Success(cached)) }
            } else {
                _uiState.update { it.copy(weatherState = WeatherLoadState.Loading) }
            }
            loadWeather(station.merkezId, fallbackStation = station, showLoadingIfEmpty = true)
            if (syncWidget) {
                WidgetSupport.enqueueImmediateRefresh(app)
            }
            val msg = if (accuracyMeters != null && accuracyMeters > 3_000f) {
                val km = (accuracyMeters / 1000f).toInt().coerceAtLeast(1)
                "${station.displayTitle} seçildi (konum hassasiyeti düşük: ±$km km). Farklıysa Şehirler'den seçin."
            } else {
                "${station.displayTitle} seçildi"
            }
            _uiState.update { it.copy(snackbarMessage = msg) }
        }
    }

    fun selectSavedCityBySwipe(target: CityStation) {
        val state = _uiState.value
        val currentId = (state.weatherState as? WeatherLoadState.Success)?.data?.station?.merkezId
            ?: state.preferences.activeMerkezId
        if (target.merkezId == currentId && state.preferences.activeMerkezId == target.merkezId) return

        viewModelScope.launch {
            prefsRepo.setActiveMerkezId(target.merkezId)
            prefsRepo.setManualCitySelected(true)
            val cached = state.cachedWeatherMap[target.merkezId]
                ?: repository.getCachedWeather(target.merkezId)
            if (cached != null) {
                val report = WeatherAlertEvaluator.evaluateNextDay(cached, state.preferences)
                _uiState.update {
                    it.copy(
                        weatherState = WeatherLoadState.Success(cached),
                        nextDayAlertReport = report
                    )
                }
            }
            loadWeather(target.merkezId, fallbackStation = target, showLoadingIfEmpty = cached == null)
        }
    }

    fun selectProvince(provinceName: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            val station = repository.resolveProvinceStation(provinceName)
            if (station != null) {
                selectCity(station)
            } else {
                _uiState.update {
                    it.copy(
                        isRefreshing = false,
                        snackbarMessage = "$provinceName istasyon bilgisi alınamadı"
                    )
                }
            }
        }
    }

    fun onSearchQueryChanged(query: String) {
        val normalized = TurkeyProvinces.normalizeForSearch(query)
        val filtered = if (normalized.isEmpty()) {
            TurkeyProvinces.all
        } else {
            TurkeyProvinces.all.filter {
                TurkeyProvinces.normalizeForSearch(it.name).contains(normalized) ||
                    it.plate.toString().padStart(2, '0').contains(normalized)
            }
        }
        _uiState.update {
            it.copy(
                searchQuery = query,
                provinceResults = filtered
            )
        }
    }

    fun toggleProvinceDistricts(provinceName: String) {
        val currentExpanded = _uiState.value.expandedProvince
        if (currentExpanded == provinceName) {
            _uiState.update {
                it.copy(expandedProvince = null, districtResults = emptyList(), isLoadingDistricts = false)
            }
            return
        }
        viewModelScope.launch {
            _uiState.update {
                it.copy(expandedProvince = provinceName, districtResults = emptyList(), isLoadingDistricts = true)
            }
            val result = repository.fetchDistrictsForProvince(provinceName)
            result.fold(
                onSuccess = { list ->
                    _uiState.update {
                        it.copy(districtResults = list, isLoadingDistricts = false)
                    }
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            districtResults = emptyList(),
                            isLoadingDistricts = false,
                            snackbarMessage = "İlçe listesi şu an alınamıyor."
                        )
                    }
                }
            )
        }
    }

    fun removeSavedCity(merkezId: Int) {
        viewModelScope.launch {
            repository.removeCity(merkezId)
            _uiState.update { it.copy(snackbarMessage = "Şehir kaydedilenlerden kaldırıldı") }
        }
    }

    fun setWidgetCity(merkezId: Int, displayName: String? = null) {
        viewModelScope.launch {
            prefsRepo.setWidgetMerkezId(merkezId)
            val data = repository.fetchWeatherForCity(merkezId)
            WidgetSupport.updateAllWidgets(app)
            val label = displayName ?: data.getOrNull()?.station?.displayTitle ?: "Seçili şehir"
            _uiState.update { it.copy(snackbarMessage = "Widget şehri güncellendi: $label") }
        }
    }

    fun locateAndSelectNearestCity(
        lat: Double,
        lon: Double,
        syncWidgetCity: Boolean = false,
        resetManualOverride: Boolean = false,
        accuracyMeters: Float? = null
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLocating = true) }
            if (resetManualOverride) {
                prefsRepo.setManualCitySelected(false)
            }
            val station = repository.findNearestStationForLocation(lat, lon, context = app)
            _uiState.update { it.copy(isLocating = false) }
            selectCity(
                station = station,
                markAsManual = false,
                syncWidget = syncWidgetCity,
                accuracyMeters = accuracyMeters
            )
        }
    }

    fun setAutoLocateOnLaunch(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAutoLocateOnLaunch(enabled)
            if (enabled) {
                prefsRepo.setManualCitySelected(false)
            }
        }
    }

    fun setLocating(locating: Boolean) {
        _uiState.update { it.copy(isLocating = locating) }
    }

    fun setWidgetTheme(style: WidgetThemeStyle) {
        viewModelScope.launch {
            prefsRepo.setWidgetTheme(style)
            WidgetSupport.updateAllWidgets(app)
        }
    }

    fun setWidgetOpacity(percent: Int) {
        viewModelScope.launch {
            prefsRepo.setWidgetOpacity(percent)
            WidgetSupport.updateAllWidgets(app)
        }
    }

    fun setWidgetShowAttribution(show: Boolean) {
        viewModelScope.launch {
            prefsRepo.setWidgetShowAttribution(show)
            WidgetSupport.updateAllWidgets(app)
        }
    }

    fun setRefreshIntervalMinutes(minutes: Int) {
        viewModelScope.launch {
            prefsRepo.setRefreshIntervalMinutes(minutes)
            WidgetSupport.schedulePeriodicUpdates(app, minutes)
            _uiState.update { it.copy(snackbarMessage = "Otomatik yenileme: $minutes dakikada bir") }
        }
    }

    fun setWindUnit(unit: WindUnit) {
        viewModelScope.launch {
            prefsRepo.setWindUnit(unit)
            WidgetSupport.updateAllWidgets(app)
        }
    }

    fun setPressureUnit(unit: PressureUnit) {
        viewModelScope.launch {
            prefsRepo.setPressureUnit(unit)
            WidgetSupport.updateAllWidgets(app)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepo.setThemeMode(mode)
        }
    }

    fun setAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setAlertsEnabled(enabled)
            if (enabled) {
                WeatherNotificationHelper.ensureChannel(app)
                val currentWeather = (_uiState.value.weatherState as? WeatherLoadState.Success)?.data
                val prefs = prefsRepo.getOnce()
                if (currentWeather != null) {
                    val report = WeatherAlertEvaluator.evaluateNextDay(currentWeather, prefs)
                    if (report.shouldNotify && report.dedupKey != prefs.lastAlertSentKey) {
                        val sent = WeatherNotificationHelper.showNextDayAlert(app, report)
                        if (sent) {
                            prefsRepo.setLastAlertSentKey(report.dedupKey)
                        }
                    } else if (!report.shouldNotify) {
                        _uiState.update {
                            it.copy(snackbarMessage = "Bildirimler açıldı. Önümüzdeki 24 saat için riskli hava yok, sessiz kalınacak.")
                        }
                    }
                } else {
                    _uiState.update {
                        it.copy(snackbarMessage = "Akıllı hava bildirimleri etkinleştirildi.")
                    }
                }
            } else {
                _uiState.update { it.copy(snackbarMessage = "Hava bildirimleri kapatıldı.") }
            }
        }
    }

    fun setAlertRainEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAlertRainEnabled(enabled) }
    }

    fun setAlertSnowEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAlertSnowEnabled(enabled) }
    }

    fun setAlertFogEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAlertFogEnabled(enabled) }
    }

    fun setAlertTempSwingEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setAlertTempSwingEnabled(enabled) }
    }

    fun setTempSwingThresholdC(degrees: Int) {
        viewModelScope.launch { prefsRepo.setTempSwingThresholdC(degrees) }
    }

    fun refreshAllWidgetsNow() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            WidgetSupport.refreshAndUpdateAll(app)
            _uiState.update {
                it.copy(
                    isRefreshing = false,
                    snackbarMessage = "Tüm ana ekran widget'ları güncellendi"
                )
            }
        }
    }

    fun showMessage(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
