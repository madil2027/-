package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTimeFilled
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.domain.PrayerAlertConfig
import com.example.domain.PrayerType
import com.example.ui.MainViewModel
import com.example.ui.components.LocationPickerSheet
import com.example.ui.components.PrayerAlertSheet
import com.example.ui.screens.CalendarAstronomyScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.MihrabTheme

private data class NavTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private const val ROUTE_TODAY = "today"
private const val ROUTE_QIBLA = "qibla"
private const val ROUTE_CALENDAR = "calendar"
private const val ROUTE_SETTINGS = "settings"

private val APP_TABS = listOf(
    NavTab(ROUTE_TODAY, R.string.nav_today, Icons.Filled.AccessTimeFilled, Icons.Outlined.AccessTime, "nav_today"),
    NavTab(ROUTE_QIBLA, R.string.nav_qibla, Icons.Filled.Explore, Icons.Outlined.Explore, "nav_qibla"),
    NavTab(ROUTE_CALENDAR, R.string.nav_calendar, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth, "nav_calendar"),
    NavTab(ROUTE_SETTINGS, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
)

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            MihrabTheme(themeMode = uiState.settings.themeMode) {
                MihrabAppRoot(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun MihrabAppRoot(viewModel: MainViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_TODAY
    val snackbarHostState = remember { SnackbarHostState() }

    var showLocationSheet by remember { mutableStateOf(false) }
    var editingPrayerAlert by remember { mutableStateOf<PrayerType?>(null) }

    // Refresh exact-alarm & notification permission status when returning from System Settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissionFlags()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Location runtime permission launcher
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            viewModel.requestGpsLocation()
        } else {
            showLocationSheet = true
        }
    }

    // Notification runtime permission launcher (Android 13+)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshPermissionFlags()
    }

    val requestGpsWithPermission: () -> Unit = {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            viewModel.requestGpsLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    val requestNotificationPerm: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Request notification permission once on initial launch if Android 13+
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Show user-facing feedback snackbars
    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearStatusMessage()
    }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 8.dp
                    ) {
                        APP_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        APP_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_TODAY,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_TODAY) {
                        TodayScreen(
                            uiState = uiState,
                            onOpenLocationPicker = { showLocationSheet = true },
                            onRefreshGps = requestGpsWithPermission,
                            onOpenPrayerAlert = { editingPrayerAlert = it },
                            onQuickCycleAlert = { viewModel.cyclePrayerQuickAlert(it) }
                        )
                    }
                    composable(ROUTE_QIBLA) {
                        QiblaScreen(
                            uiState = uiState,
                            onStartCompass = { viewModel.startCompass() },
                            onStopCompass = { viewModel.stopCompass() },
                            onToggleTrueNorth = { viewModel.setUseTrueNorth(it) },
                            onOpenLocationPicker = { showLocationSheet = true }
                        )
                    }
                    composable(ROUTE_CALENDAR) {
                        CalendarAstronomyScreen(
                            uiState = uiState,
                            onShiftMonth = { viewModel.shiftMonth(it) },
                            onSelectMethod = { viewModel.setCalculationMethod(it) }
                        )
                    }
                    composable(ROUTE_SETTINGS) {
                        SettingsScreen(
                            uiState = uiState,
                            onOpenPrayerAlert = { editingPrayerAlert = it },
                            onOpenLocationPicker = { showLocationSheet = true },
                            onSelectMethod = { viewModel.setCalculationMethod(it) },
                            onSelectAsrMethod = { viewModel.setAsrMethod(it) },
                            onSelectHighLatRule = { viewModel.setHighLatitudeRule(it) },
                            onUpdateCustomAngles = { f, i -> viewModel.setCustomAngles(f, i) },
                            onToggleRamadanPlus30 = { viewModel.setRamadanPlus30(it) },
                            onUpdatePrayerOffset = { p, m -> viewModel.setPrayerOffset(p, m) },
                            onApplyPreAlertToAll = { enabled, min -> viewModel.applyPreAlertToAllObligatory(enabled, min) },
                            onToggle24Hour = { viewModel.setUse24HourFormat(it) },
                            onSelectTheme = { viewModel.setThemeMode(it) },
                            onUpdateHijriAdjust = { viewModel.setHijriAdjustment(it) },
                            onRequestNotificationPermission = requestNotificationPerm
                        )
                    }
                }
            }
        }
    }

    // Location & Coordinates Modal Sheet
    if (showLocationSheet) {
        LocationPickerSheet(
            currentLocation = uiState.settings.location,
            isLocatingGps = uiState.isLocatingGps,
            onDismiss = { showLocationSheet = false },
            onRequestGps = requestGpsWithPermission,
            onSelectCity = { viewModel.selectCityPreset(it) },
            onSaveManual = { name, lat, lon, elev, tz ->
                viewModel.saveManualCoordinates(name, lat, lon, elev, tz)
            }
        )
    }

    // Advanced Per-Prayer Adhan Sound & Pre-Alert Modal Sheet
    editingPrayerAlert?.let { prayer ->
        val config = uiState.settings.prayerAlerts[prayer] ?: PrayerAlertConfig(prayer)
        PrayerAlertSheet(
            prayer = prayer,
            initialConfig = config,
            playingSoundKey = uiState.playingSoundKey,
            onDismiss = { editingPrayerAlert = null },
            onSave = { viewModel.updatePrayerAlertConfig(it) },
            onPreviewSound = { soundId, uri, vol, override, tag ->
                viewModel.togglePreviewSound(soundId, uri, vol, override, tag)
            },
            onStopPreview = { viewModel.stopPreviewSound() },
            onTestAdhan = { draft ->
                viewModel.updatePrayerAlertConfig(draft)
                viewModel.testPrayerAdhanNotification(prayer)
            },
            onTestPreAlert = { draft ->
                viewModel.updatePrayerAlertConfig(draft)
                viewModel.testPreAlertNotification(prayer)
            },
            onApplySoundToAll = { soundId, uri, title ->
                viewModel.applySoundToAllObligatory(soundId, uri, title)
            }
        )
    }
}
