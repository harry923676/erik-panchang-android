package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.alarms.PanchangAlarmScheduler
import com.example.data.firebase.AppThemeMode
import com.example.data.firebase.AuthManager
import com.example.data.firebase.LunarTradition
import com.example.data.firebase.PanchangCloudRepository
import com.example.ui.screens.AlarmsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.ExploreScreen
import com.example.ui.screens.LocationPickerSheet
import com.example.ui.screens.MuhuratScreen
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.TodayPanchangScreen
import com.example.ui.theme.ErikPanchangTheme
import com.example.viewmodel.ErikPanchangViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private enum class MainTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("Today", Icons.Filled.WbSunny, Icons.Outlined.WbSunny),
    CALENDAR("Calendar", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    MUHURAT("Muhurat", Icons.Filled.AccessTime, Icons.Outlined.AccessTime),
    ALARMS("Alarms", Icons.Filled.NotificationsActive, Icons.Outlined.NotificationsNone),
    EXPLORE("Explore", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        PanchangAlarmScheduler.ensureNotificationChannel(applicationContext)
        setContent {
            ErikPanchangRoot()
        }
    }
}

@Composable
private fun ErikPanchangRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        ErikPanchangTheme {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        }
    } else {
        val uid = currentUser!!.uid
        key(uid) {
            AuthenticatedErikPanchangShell(
                uid = uid,
                onSignedOut = { currentUser = null }
            )
        }
    }
}

@Composable
private fun AuthenticatedErikPanchangShell(
    uid: String,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: ErikPanchangViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                ErikPanchangViewModel(
                    appContext = appContext,
                    repository = PanchangCloudRepository(appContext)
                )
            }
        }
    )

    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val isDark = when (uiState.themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    var activeTab by remember { mutableStateOf(MainTab.TODAY) }
    var showLocationSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    var pendingQuickAlarm by remember { mutableStateOf<(() -> Unit)?>(null) }
    val notifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        pendingQuickAlarm?.invoke()
        pendingQuickAlarm = null
    }

    fun runWithNotifPermission(action: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                pendingQuickAlarm = action
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        action()
    }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            vm.clearSnackbar()
        }
    }

    LaunchedEffect(uiState.syncError) {
        uiState.syncError?.let { err ->
            snackbarHostState.showSnackbar("Cloud sync notice: $err")
            vm.clearSyncError()
        }
    }

    if (activeTab != MainTab.TODAY) {
        BackHandler { activeTab = MainTab.TODAY }
    }

    ErikPanchangTheme(darkTheme = isDark) {
        if (showLocationSheet) {
            LocationPickerSheet(
                uiState = uiState,
                onDismiss = { showLocationSheet = false },
                onSelectCity = { city, save -> vm.selectCity(city, persistToSavedList = save) },
                onDetectCoordinates = { lat, lon -> vm.applyDetectedCoordinates(lat, lon) },
                onDeleteSavedLocation = { id -> vm.deleteSavedLocation(id) }
            )
        }

        if (showSettingsSheet) {
            SettingsSheet(
                uiState = uiState,
                onDismiss = { showSettingsSheet = false },
                onSelectTradition = { vm.setTradition(it) },
                onSelectTheme = { vm.setThemeMode(it) },
                onSignOut = {
                    PanchangAlarmScheduler.clearAllLocalAlarms(appContext)
                    AuthManager.signOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = onSignedOut
                    )
                }
            )
        }

        val activeAlarmsCount = uiState.alarms.count { it.enabled }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 720.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            tonalElevation = 0.dp
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        if (tab == MainTab.ALARMS && activeAlarmsCount > 0) {
                                            BadgedBox(
                                                badge = {
                                                    Badge(containerColor = MaterialTheme.colorScheme.primary) {
                                                        Text("$activeAlarmsCount")
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = tab.label
                                                )
                                            }
                                        } else {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        }
                                    },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    ),
                                    modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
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
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 760.dp)
                                .fillMaxSize()
                        ) {
                            when (activeTab) {
                                MainTab.TODAY -> TodayPanchangScreen(
                                    uiState = uiState,
                                    onStepDay = { vm.stepDay(it) },
                                    onGoToToday = { vm.goToToday() },
                                    onSelectDate = { y, m, d -> vm.selectDate(y, m, d) },
                                    onOpenLocationPicker = { showLocationSheet = true },
                                    onToggleTradition = {
                                        val next = if (uiState.tradition == LunarTradition.PURNIMANTA) {
                                            LunarTradition.AMANTA
                                        } else LunarTradition.PURNIMANTA
                                        vm.setTradition(next)
                                    },
                                    onOpenSettings = { showSettingsSheet = true },
                                    onQuickAlarm = { cat, idx, name, transMs ->
                                        runWithNotifPermission {
                                            vm.scheduleAlarm(
                                                category = cat,
                                                targetIndex = idx,
                                                targetName = name,
                                                leadMinutes = 15,
                                                repeatNext = false,
                                                note = "Quick alert from Daily Panchang",
                                                explicitTransitionMillis = transMs
                                            )
                                        }
                                    }
                                )

                                MainTab.CALENDAR -> CalendarScreen(
                                    uiState = uiState,
                                    onStepMonth = { vm.stepCalendarMonth(it) },
                                    onSelectDay = { y, m, d -> vm.selectDate(y, m, d) },
                                    onOpenFullPanchang = { y, m, d ->
                                        vm.selectDate(y, m, d)
                                        activeTab = MainTab.TODAY
                                    }
                                )

                                MainTab.MUHURAT -> MuhuratScreen(
                                    uiState = uiState,
                                    onOpenDateInPanchang = { y, m, d ->
                                        vm.selectDate(y, m, d)
                                        activeTab = MainTab.TODAY
                                    }
                                )

                                MainTab.ALARMS -> AlarmsScreen(
                                    uiState = uiState,
                                    onScheduleAlarm = { cat, idx, name, lead, repeat, note, transMs ->
                                        vm.scheduleAlarm(cat, idx, name, lead, repeat, note, transMs)
                                    },
                                    onToggleAlarm = { vm.toggleAlarm(it) },
                                    onDeleteAlarm = { vm.deleteAlarm(it) }
                                )

                                MainTab.EXPLORE -> ExploreScreen(
                                    uiState = uiState,
                                    onSaveKundali = { vm.saveKundali(it) },
                                    onDeleteKundali = { vm.deleteKundali(it) },
                                    onToggleBookmark = { vm.toggleBookmark(it) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
