package com.example

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import kotlin.math.abs
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.MainViewModel
import com.example.ui.WeatherLoadState
import com.example.ui.components.LiquidGlassNavBar
import com.example.ui.components.LiquidNavItem
import com.example.ui.screens.CitiesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WeatherHomeScreen
import com.example.ui.screens.WidgetStudioScreen
import com.example.ui.theme.GokyuzuTheme
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority

private enum class AppDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    WEATHER("weather", "Hava", Icons.Rounded.Cloud, Icons.Outlined.Cloud),
    CITIES("cities", "Şehirler", Icons.Rounded.LocationCity, Icons.Outlined.LocationCity),
    WIDGETS("widgets", "Widget'lar", Icons.Rounded.Widgets, Icons.Outlined.Widgets),
    SETTINGS("settings", "Ayarlar", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        enforce60HzRefreshRate()
        setContent {
            GokyuzuApp()
        }
    }

    override fun onResume() {
        super.onResume()
        enforce60HzRefreshRate()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            enforce60HzRefreshRate()
        }
    }

    @Suppress("DEPRECATION")
    private fun enforce60HzRefreshRate() {
        val activeDisplay: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display ?: windowManager.defaultDisplay
        } else {
            windowManager.defaultDisplay
        }
        val currentMode = activeDisplay?.mode ?: return
        val supportedModes = activeDisplay.supportedModes
        val sameResModes = supportedModes.filter {
            it.physicalWidth == currentMode.physicalWidth &&
                it.physicalHeight == currentMode.physicalHeight
        }.ifEmpty { supportedModes.toList() }

        val targetMode = sameResModes
            .firstOrNull { it.refreshRate in 58.5f..61.5f }
            ?: sameResModes
                .filter { it.refreshRate <= 61.5f }
                .minByOrNull { abs(it.refreshRate - 60f) }
            ?: sameResModes
                .minByOrNull { abs(it.refreshRate - 60f) }
            ?: currentMode

        val targetRate = if (targetMode.refreshRate in 58.5f..61.5f) 60f else targetMode.refreshRate
        val params = window.attributes
        val modeDiffers = params.preferredDisplayModeId != targetMode.modeId
        val rateDiffers = abs(params.preferredRefreshRate - targetRate) > 0.1f
        if (modeDiffers || rateDiffers) {
            params.preferredDisplayModeId = targetMode.modeId
            params.preferredRefreshRate = targetRate
            window.attributes = params
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            window.decorView.setRequestedFrameRate(60f)
        }
    }
}

@Composable
private fun GokyuzuApp(viewModel: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: AppDestination.WEATHER.route
    val snackbarHostState = remember { SnackbarHostState() }
    var launchLocateAttempted by rememberSaveable { mutableStateOf(false) }

    @SuppressLint("MissingPermission")
    fun resolveCurrentLocationOnLaunch() {
        viewModel.setLocating(true)
        val client = LocationServices.getFusedLocationProviderClient(context)
        val request = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_HIGH_ACCURACY)
            .setMaxUpdateAgeMillis(30_000L)
            .setDurationMillis(10_000L)
            .build()
        client.getCurrentLocation(request, null)
            .addOnSuccessListener { loc ->
                if (loc != null) {
                    viewModel.locateAndSelectNearestCity(
                        lat = loc.latitude,
                        lon = loc.longitude,
                        syncWidgetCity = true,
                        accuracyMeters = loc.accuracy
                    )
                } else {
                    client.lastLocation.addOnSuccessListener { last ->
                        if (last != null) {
                            viewModel.locateAndSelectNearestCity(
                                lat = last.latitude,
                                lon = last.longitude,
                                syncWidgetCity = true,
                                accuracyMeters = last.accuracy
                            )
                        } else {
                            viewModel.setLocating(false)
                        }
                    }.addOnFailureListener {
                        viewModel.setLocating(false)
                    }
                }
            }
            .addOnFailureListener {
                client.lastLocation.addOnSuccessListener { last ->
                    if (last != null) {
                        viewModel.locateAndSelectNearestCity(
                            lat = last.latitude,
                            lon = last.longitude,
                            syncWidgetCity = true,
                            accuracyMeters = last.accuracy
                        )
                    } else {
                        viewModel.setLocating(false)
                    }
                }.addOnFailureListener {
                    viewModel.setLocating(false)
                }
            }
    }

    val launchLocationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            resolveCurrentLocationOnLaunch()
        } else {
            viewModel.showMessage("Konum izni verilmedi. Kayıtlı il/ilçe gösteriliyor.")
        }
    }

    // Automatically locate exact district on launch once per session unless the user manually picked a city
    LaunchedEffect(uiState.prefsLoaded, uiState.preferences.autoLocateOnLaunch, uiState.preferences.manualCitySelected) {
        if (uiState.prefsLoaded &&
            !launchLocateAttempted &&
            uiState.preferences.autoLocateOnLaunch &&
            !uiState.preferences.manualCitySelected
        ) {
            launchLocateAttempted = true
            val hasFine = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
            val hasCoarse = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

            if (hasFine || hasCoarse) {
                resolveCurrentLocationOnLaunch()
            } else {
                launchLocationPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    fun navigateTo(dest: AppDestination) {
        navController.navigate(dest.route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    GokyuzuTheme(themeMode = uiState.preferences.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        val isHomeRoute = currentRoute == AppDestination.WEATHER.route
                        val navItems = remember {
                            AppDestination.entries.map { dest ->
                                LiquidNavItem(
                                    route = dest.route,
                                    label = dest.label,
                                    selectedIcon = dest.selectedIcon,
                                    unselectedIcon = dest.unselectedIcon
                                )
                            }
                        }
                        val selectedIdx = AppDestination.entries.indexOfFirst { it.route == currentRoute }
                            .coerceAtLeast(0)

                        LiquidGlassNavBar(
                            items = navItems,
                            selectedIndex = selectedIdx,
                            isDarkGlass = isHomeRoute,
                            onSelectIndex = { idx ->
                                navigateTo(AppDestination.entries[idx])
                            }
                        )
                    }
                }
            ) { _ ->
                val isHomeRoute = currentRoute == AppDestination.WEATHER.route
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = if (isHomeRoute) {
                                Color(0x26061224)
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)
                            },
                            contentColor = if (isHomeRoute) {
                                Color.White
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        ) {
                            AppDestination.entries.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(dest) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) },
                                    colors = if (isHomeRoute) {
                                        NavigationRailItemDefaults.colors(
                                            selectedIconColor = Color.White,
                                            selectedTextColor = Color.White,
                                            unselectedIconColor = Color.White.copy(alpha = 0.68f),
                                            unselectedTextColor = Color.White.copy(alpha = 0.68f),
                                            indicatorColor = Color(0x2EFFFFFF)
                                        )
                                    } else {
                                        NavigationRailItemDefaults.colors(
                                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        )
                                    },
                                    modifier = Modifier.testTag("rail_${dest.route}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        val previewWeather = uiState.cachedWeatherMap[uiState.preferences.widgetMerkezId]
                            ?: (uiState.weatherState as? WeatherLoadState.Success)?.data

                        NavHost(
                            navController = navController,
                            startDestination = AppDestination.WEATHER.route,
                            enterTransition = { fadeIn(animationSpec = tween(140)) },
                            exitTransition = { fadeOut(animationSpec = tween(110)) },
                            popEnterTransition = { fadeIn(animationSpec = tween(140)) },
                            popExitTransition = { fadeOut(animationSpec = tween(110)) },
                            modifier = Modifier.fillMaxSize()
                        ) {
                            composable(AppDestination.WEATHER.route) {
                                WeatherHomeScreen(
                                    weatherState = uiState.weatherState,
                                    preferences = uiState.preferences,
                                    nextDayAlertReport = uiState.nextDayAlertReport,
                                    savedCities = uiState.savedCities,
                                    cachedWeatherMap = uiState.cachedWeatherMap,
                                    isRefreshing = uiState.isRefreshing,
                                    isLocating = uiState.isLocating,
                                    onRefresh = viewModel::refreshActiveWeather,
                                    onSelectSavedCity = viewModel::selectSavedCityBySwipe,
                                    onOpenCities = { navigateTo(AppDestination.CITIES) },
                                    onOpenWidgets = { navigateTo(AppDestination.WIDGETS) },
                                    onOpenSettings = { navigateTo(AppDestination.SETTINGS) }
                                )
                            }
                            composable(AppDestination.CITIES.route) {
                                CitiesScreen(
                                    savedCities = uiState.savedCities,
                                    cachedWeatherMap = uiState.cachedWeatherMap,
                                    preferences = uiState.preferences,
                                    searchQuery = uiState.searchQuery,
                                    provinceResults = uiState.provinceResults,
                                    expandedProvince = uiState.expandedProvince,
                                    districtResults = uiState.districtResults,
                                    isLoadingDistricts = uiState.isLoadingDistricts,
                                    isLocating = uiState.isLocating,
                                    onSearchChanged = viewModel::onSearchQueryChanged,
                                    onSelectCity = { station ->
                                        viewModel.selectCity(station)
                                        navigateTo(AppDestination.WEATHER)
                                    },
                                    onSelectProvince = { name ->
                                        viewModel.selectProvince(name)
                                        navigateTo(AppDestination.WEATHER)
                                    },
                                    onToggleDistricts = viewModel::toggleProvinceDistricts,
                                    onRemoveCity = viewModel::removeSavedCity,
                                    onLocationResolved = { lat, lon ->
                                        viewModel.locateAndSelectNearestCity(
                                            lat = lat,
                                            lon = lon,
                                            syncWidgetCity = true,
                                            resetManualOverride = true
                                        )
                                        navigateTo(AppDestination.WEATHER)
                                    },
                                    onSetLocating = viewModel::setLocating,
                                    onShowMessage = viewModel::showMessage
                                )
                            }
                            composable(AppDestination.WIDGETS.route) {
                                WidgetStudioScreen(
                                    preferences = uiState.preferences,
                                    savedCities = uiState.savedCities,
                                    previewWeather = previewWeather,
                                    isRefreshing = uiState.isRefreshing,
                                    onSelectWidgetCity = viewModel::setWidgetCity,
                                    onSelectTheme = viewModel::setWidgetTheme,
                                    onChangeOpacity = viewModel::setWidgetOpacity,
                                    onToggleAttribution = viewModel::setWidgetShowAttribution,
                                    onRefreshAllWidgets = viewModel::refreshAllWidgetsNow,
                                    onShowMessage = viewModel::showMessage
                                )
                            }
                            composable(AppDestination.SETTINGS.route) {
                                SettingsScreen(
                                    preferences = uiState.preferences,
                                    nextDayAlertReport = uiState.nextDayAlertReport,
                                    onChangeThemeMode = viewModel::setThemeMode,
                                    onChangeRefreshInterval = viewModel::setRefreshIntervalMinutes,
                                    onChangeWindUnit = viewModel::setWindUnit,
                                    onChangePressureUnit = viewModel::setPressureUnit,
                                    onSetAutoLocateOnLaunch = viewModel::setAutoLocateOnLaunch,
                                    onSetAlertsEnabled = viewModel::setAlertsEnabled,
                                    onSetAlertRainEnabled = viewModel::setAlertRainEnabled,
                                    onSetAlertSnowEnabled = viewModel::setAlertSnowEnabled,
                                    onSetAlertFogEnabled = viewModel::setAlertFogEnabled,
                                    onSetAlertTempSwingEnabled = viewModel::setAlertTempSwingEnabled,
                                    onSetTempSwingThresholdC = viewModel::setTempSwingThresholdC,
                                    onShowMessage = viewModel::showMessage
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
