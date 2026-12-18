package com.superdenot.powerguard

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.pm.PackageManager
import android.os.Build
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.os.Bundle
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.superdenot.powerguard.ui.*
import com.superdenot.powerguard.ui.components.InfoLongPressContentFactory
import com.superdenot.powerguard.ui.components.InfoLongPressDialog
import com.superdenot.powerguard.ui.components.InfoLongPressContent
import com.superdenot.powerguard.ui.components.infoLongPress
import com.superdenot.powerguard.ui.dashboard.selectDashboardLiveState
import com.superdenot.powerguard.ui.analytics.PopupDetectorOpenTrigger
import com.superdenot.powerguard.ui.analytics.popupDetectorLaunchRoute
import com.superdenot.powerguard.ui.theme.PowerGuardTheme
import com.superdenot.powerguard.ui.theme.ThemePackConfig
import com.superdenot.powerguard.ui.theme.AmberThermal
import com.superdenot.powerguard.ui.theme.EmeraldCharge
import com.superdenot.powerguard.ui.theme.StatusReadyGreen
import com.superdenot.powerguard.ui.theme.StatusErrorRed
import com.superdenot.powerguard.ui.viewmodel.PowerGuardViewModel
import com.superdenot.powerguard.data.ThemePreferences
import com.superdenot.powerguard.data.repository.ChargerProfileStore
import com.superdenot.powerguard.ui.widget.BluetoothWidgetSync
import com.superdenot.powerguard.ui.widget.WidgetBenchmarkSnapshot
import com.superdenot.powerguard.ui.widget.WidgetDeepLinkContract
import com.superdenot.powerguard.ui.widget.WidgetPalette
import com.superdenot.powerguard.ui.widget.WidgetStyleResolver
import com.superdenot.powerguard.ui.widget.WidgetRefreshDispatcher
import com.superdenot.powerguard.ui.widget.WidgetSnapshotStore
import com.superdenot.powerguard.ui.widget.WidgetTelemetrySnapshot
import com.superdenot.powerguard.ui.widget.WidgetDiagnosticsBuffer

class MainActivity : ComponentActivity() {
    private val popupDetectorOpenTrigger = mutableStateOf(PopupDetectorOpenTrigger())
    private val widgetActionRequest = mutableStateOf(0)
    private val lastWidgetAction = mutableStateOf<WidgetDeepLinkContract.Action?>(null)
    private val permissionSetupRequest = mutableStateOf(false)

    private fun consumePermissionSetupExtra(source: Intent?): Boolean {
        val open = source?.getBooleanExtra(EXTRA_OPEN_PERMISSIONS, false) == true
        source?.removeExtra(EXTRA_OPEN_PERMISSIONS)
        if (open) permissionSetupRequest.value = true
        return open
    }

    companion object {
        const val EXTRA_OPEN_POPUP_DETECTOR = "com.superdenot.powerguard.extra.OPEN_POPUP_DETECTOR"
        const val EXTRA_OPEN_PERMISSIONS = WidgetDeepLinkContract.EXTRA_OPEN_PERMISSIONS
    }

    private fun consumePopupDetectorLaunchExtra(source: Intent?): Boolean {
        val shouldOpen = source?.getBooleanExtra(EXTRA_OPEN_POPUP_DETECTOR, false) == true
        source?.removeExtra(EXTRA_OPEN_POPUP_DETECTOR)
        return shouldOpen
    }

    private fun dispatchWidgetAction(action: WidgetDeepLinkContract.Action) {
        lastWidgetAction.value = action
        widgetActionRequest.value += 1
        if (action == WidgetDeepLinkContract.Action.POPUP_DETECTOR) {
            popupDetectorOpenTrigger.value = popupDetectorOpenTrigger.value.issue()
        }
    }

    private fun consumeWidgetLaunchIntent(source: Intent?): Boolean {
        val action = WidgetDeepLinkContract.consumeAction(source)
        val legacyPopupAction = action == null && consumePopupDetectorLaunchExtra(source)
        if (action != null) dispatchWidgetAction(action)
        else if (legacyPopupAction) dispatchWidgetAction(WidgetDeepLinkContract.Action.POPUP_DETECTOR)
        return action != null || legacyPopupAction
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val hasWidgetAction = consumeWidgetLaunchIntent(intent)
        WidgetDiagnosticsBuffer.recordAction("main_activity_on_new_intent", "hasWidgetAction" to hasWidgetAction)
        consumePermissionSetupExtra(intent)
    }

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val hasWidgetAction = consumeWidgetLaunchIntent(intent)
        WidgetDiagnosticsBuffer.recordAction("main_activity_on_create", "hasWidgetAction" to hasWidgetAction)
        consumePermissionSetupExtra(intent)
        setContent {
            val vm: PowerGuardViewModel = viewModel()
            val themePackConfig by vm.themePackConfig.collectAsState()
            PowerGuardTheme(config = themePackConfig) {
                val context = LocalContext.current
                val systemDark = isSystemInDarkTheme()
                val widgetSnapshotStore = remember(context) { WidgetSnapshotStore(context) }
                var widgetUiActive by remember { mutableStateOf(false) }
                var lastWidgetThemeSync by remember { mutableStateOf<Pair<ThemePackConfig, Boolean>?>(null) }
                val latestHealth by vm.latestHealth.collectAsState()
                val standbyAudit by vm.standbyAuditHistory.collectAsState()
                val chargerProfiles by ChargerProfileStore.observe(context).collectAsState(initial = emptyList())
                val popupDetectorRequest = popupDetectorOpenTrigger.value.pendingRequestId
                val popupDetectorRoute = popupDetectorLaunchRoute(popupDetectorRequest)
                // Initial-only: select Analisis before the first frame on a tile cold start.
                val activeWidgetAction = lastWidgetAction.value
                val activeWidgetActionRequest = widgetActionRequest.value
                var currentTab by remember {
                    mutableIntStateOf(
                        when {
                            popupDetectorRoute != null -> popupDetectorRoute.bottomNavigationTab
                            activeWidgetAction != null -> activeWidgetAction.destinationTab
                            else -> 0
                        }
                    )
                }
                LaunchedEffect(popupDetectorRequest, activeWidgetActionRequest) {
                    when {
                        activeWidgetAction?.opensPopupDetector == true ->
                            popupDetectorLaunchRoute(popupDetectorRequest)?.let { currentTab = it.bottomNavigationTab }
                        activeWidgetAction != null -> currentTab = activeWidgetAction.destinationTab
                        else -> popupDetectorLaunchRoute(popupDetectorRequest)?.let { currentTab = it.bottomNavigationTab }
                    }
                }
                var headerLongPressInfo by remember { mutableStateOf<InfoLongPressContent?>(null) }
                var setupDismissedThisSession by rememberSaveable { mutableStateOf(false) }
                var setupOpenedFromSettings by rememberSaveable { mutableStateOf(permissionSetupRequest.value) }
                var notificationGranted by remember {
                    mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
                }
                val batteryOptimizationIgnored by vm.isBatteryOptimizationIgnored.collectAsState()
                val usageAccessGranted by vm.hasUsagePermission.collectAsState()
                var bluetoothGranted by remember { mutableStateOf(Build.VERSION.SDK_INT < Build.VERSION_CODES.S || ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED) }
                var bluetoothEnabled by remember { mutableStateOf(runCatching { BluetoothAdapter.getDefaultAdapter()?.isEnabled == true }.getOrDefault(false)) }
                LaunchedEffect(permissionSetupRequest.value) { if (permissionSetupRequest.value) setupOpenedFromSettings = true }
                val bluetoothLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                    bluetoothGranted = granted
                    if (granted) BluetoothWidgetSync.refresh(context) else {
                        val prefs = context.getSharedPreferences("spg_permission_attempts", android.content.Context.MODE_PRIVATE)
                        prefs.edit().putInt("bluetooth_denials", prefs.getInt("bluetooth_denials", 0) + 1).apply()
                    }
                }
                val systemReadinessGranted = isSystemReadinessGranted(
                    notificationPermissionGranted = notificationGranted,
                    batteryOptimizationIgnored = batteryOptimizationIgnored,
                    usageAccessGranted = usageAccessGranted
                )
                val showPermissionSetup = shouldShowInitialPermissionSetup(
                    systemReadinessGranted = systemReadinessGranted,
                    dismissedThisSession = setupDismissedThisSession,
                    manuallyRequested = setupOpenedFromSettings
                )
                val notificationLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                    notificationGranted = it
                    vm.startMonitorIfCharging()
                }
                LifecycleEventEffect(Lifecycle.Event.ON_START) {
                    widgetUiActive = true
                    vm.setAppForeground(true)
                }
                LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
                    widgetUiActive = false
                    vm.setAppForeground(false)
                }
                LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                    // Reconcile an older task instance with the last saved theme before it becomes visible.
                    val persistedTheme = ThemePreferences(context).read()
                    if (persistedTheme != themePackConfig) vm.setThemePackConfig(persistedTheme)
                    vm.startMonitorIfCharging()
                    BluetoothWidgetSync.refresh(context)
                    vm.refreshSystemReadinessPermissions()
                    notificationGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
                    bluetoothGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
                    bluetoothEnabled = runCatching { BluetoothAdapter.getDefaultAdapter()?.isEnabled == true }.getOrDefault(false)
                    if (bluetoothGranted) BluetoothWidgetSync.refresh(context)
                }

                val labels = listOf("Ringkasan", "Pengisian", "Analisis", "Riwayat", "Setelan")
                val headerServiceRunning by vm.isServiceRunning.collectAsState()
                val headerServiceState by vm.liveState.collectAsState()
                val headerFallbackState by vm.fallbackState.collectAsState()
                val headerServiceAt by vm.lastSensorUpdateElapsedRealtime.collectAsState()
                val headerFallbackAt by vm.fallbackUpdatedAtElapsedRealtime.collectAsState()
                val headerBatteryState = selectDashboardLiveState(
                    headerServiceRunning, headerServiceState, headerFallbackState,
                    headerServiceAt, headerFallbackAt, SystemClock.elapsedRealtime()
                )
                LaunchedEffect(widgetUiActive, headerBatteryState, latestHealth) {
                    if (!widgetUiActive) return@LaunchedEffect
                    widgetSnapshotStore.updateTelemetry(
                        WidgetTelemetrySnapshot.from(headerBatteryState, latestHealth?.healthPercentage)
                    )
                }
                LaunchedEffect(widgetUiActive, chargerProfiles) {
                    if (!widgetUiActive) return@LaunchedEffect
                    val topProfile = chargerProfiles.firstOrNull()
                    widgetSnapshotStore.updateBenchmark(
                        WidgetBenchmarkSnapshot(
                            topChargerName = topProfile?.name,
                            topSustainedPowerW = topProfile?.sustainedPowerW,
                            stabilityPercent = topProfile?.stabilityPercent
                        )
                    )
                }
                LaunchedEffect(widgetUiActive, standbyAudit) {
                    if (!widgetUiActive) return@LaunchedEffect
                    val sleepPercent = standbyAudit.deepSleepSinceBoot?.deepSleepPercent
                        ?: standbyAudit.evaluation?.activeWindowDeepSleepPercent
                        ?: standbyAudit.evaluation?.summary?.lastWindow?.deepSleepPercent
                    widgetSnapshotStore.updateStandbyAudit(sleepPercent)
                }
                LaunchedEffect(widgetUiActive, themePackConfig, systemDark) {
                    if (!widgetUiActive) return@LaunchedEffect
                    val themeSyncKey = themePackConfig to systemDark
                    if (lastWidgetThemeSync == themeSyncKey) return@LaunchedEffect
                    val appPalette = WidgetPalette.fromTheme(themePackConfig, systemDark)
                    val synchronizedPalette = appPalette.copy(
                        surface = WidgetStyleResolver.resolveFollowAppSurface(appPalette)
                    )
                    widgetSnapshotStore.updateTheme(synchronizedPalette)
                    WidgetRefreshDispatcher.refreshAll(context)
                    lastWidgetThemeSync = themeSyncKey
                }
                val monitoringEnabled by vm.batteryMonitoringEnabled.collectAsState()
                val headerStatus = resolveMonitoringHeaderStatus(
                    monitoringEnabled = monitoringEnabled,
                    systemReadinessGranted = systemReadinessGranted
                )
                val headerLabel = headerStatus.label
                val headerPillContainer = when (headerStatus) {
                    MonitoringHeaderStatus.ACTIVE -> MaterialTheme.colorScheme.surfaceContainerLow
                    MonitoringHeaderStatus.PERMISSION_REQUIRED -> MaterialTheme.colorScheme.tertiaryContainer
                    MonitoringHeaderStatus.INACTIVE -> MaterialTheme.colorScheme.surfaceVariant
                }
                val headerPillContent = when (headerStatus) {
                    MonitoringHeaderStatus.PERMISSION_REQUIRED -> MaterialTheme.colorScheme.onTertiaryContainer
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val headerStatusColor = when (headerStatus) {
                    MonitoringHeaderStatus.ACTIVE -> StatusReadyGreen
                    MonitoringHeaderStatus.PERMISSION_REQUIRED -> AmberThermal
                    MonitoringHeaderStatus.INACTIVE -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                val navColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    topBar = {
                        Column(Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().statusBarsPadding().height(38.dp).padding(horizontal = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("SUPERD POWER GUARD", modifier = Modifier.weight(1f),
                                    fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, letterSpacing = 0.35.sp,
                                    maxLines = 1, softWrap = false, color = MaterialTheme.colorScheme.onBackground)
                                Surface(
                                    modifier = Modifier.infoLongPress(
                                        onLongPress = {
                                            headerLongPressInfo = InfoLongPressContentFactory.headerStatus(
                                                statusLabel = headerLabel,
                                                isServiceRunning = headerServiceRunning,
                                                isChargingStatusAvailable = headerBatteryState.isChargingStatusAvailable,
                                                isCharging = headerBatteryState.isCharging
                                            )
                                        },
                                        onClick = {}
                                    ),
                                    color = headerPillContainer,
                                    contentColor = headerPillContent,
                                    border = if (headerLabel == "Mengisi") null else
                                        androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(Modifier.padding(horizontal = 9.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(Modifier.size(7.dp).clip(CircleShape).background(headerStatusColor))
                                        Text(headerLabel, style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false,
                                            color = headerPillContent)
                                    }
                                }
                            }
                            HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    },
                    bottomBar = {
                        NavigationBar(
                            modifier = Modifier.height(64.dp),
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            tonalElevation = 0.dp
                        ) {
                            NavigationBarItem(
                                selected = currentTab == 0,
                                onClick = { currentTab = 0 },
                                icon = { Icon(Icons.Rounded.Home, contentDescription = "Ringkasan", modifier = Modifier.size(21.dp)) },
                                label = { Text(labels[0], fontSize = 11.sp, maxLines = 1) },
                                colors = navColors
                            )
                            NavigationBarItem(
                                selected = currentTab == 1,
                                onClick = { currentTab = 1 },
                                icon = { Icon(Icons.Rounded.BatteryChargingFull, contentDescription = "Pengisian", modifier = Modifier.size(21.dp)) },
                                label = { Text(labels[1], fontSize = 11.sp, maxLines = 1) },
                                colors = navColors
                            )
                            NavigationBarItem(
                                selected = currentTab == 2,
                                onClick = { currentTab = 2 },
                                icon = { Icon(Icons.Rounded.Insights, contentDescription = "Analisis", modifier = Modifier.size(21.dp)) },
                                label = { Text(labels[2], fontSize = 11.sp, maxLines = 1) },
                                colors = navColors
                            )
                            NavigationBarItem(
                                selected = currentTab == 3,
                                onClick = { currentTab = 3 },
                                icon = { Icon(Icons.Rounded.History, contentDescription = "Riwayat", modifier = Modifier.size(21.dp)) },
                                label = { Text(labels[3], fontSize = 11.sp, maxLines = 1) },
                                colors = navColors
                            )
                            NavigationBarItem(
                                selected = currentTab == 4,
                                onClick = { currentTab = 4 },
                                icon = { Icon(Icons.Rounded.Settings, contentDescription = "Setelan", modifier = Modifier.size(21.dp)) },
                                label = { Text(labels[4], fontSize = 11.sp, maxLines = 1) },
                                colors = navColors
                            )
                        }
                    }
                ) { padding ->
                    when (currentTab) {
                        0 -> SuperdDashboardScreen(vm, padding, isActive = !showPermissionSetup)
                        1 -> ChargingScreen(
                            vm,
                            padding,
                            openChargerBenchmarkRequest = activeWidgetActionRequest.takeIf {
                                activeWidgetAction?.opensChargerBenchmark == true
                            } ?: 0,
                            benchmarkProfiles = chargerProfiles
                        )
                        2 -> InsightsScreen(
                            vm,
                            padding,
                            openPopupDetectorRequest = popupDetectorRequest,
                            onConsumeOpenPopupDetector = {
                                popupDetectorOpenTrigger.value =
                                    popupDetectorOpenTrigger.value.consume(popupDetectorRequest)
                            }
                        )
                        3 -> HistoryScreen(vm, padding)
                        else -> SettingsScreen(vm, padding, onOpenPermissionSetup = { setupOpenedFromSettings = true })
                    }
                }
                headerLongPressInfo?.let { info ->
                    InfoLongPressDialog(
                        title = info.title,
                        body = info.body,
                        onDismiss = { headerLongPressInfo = null }
                    )
                }
                if (showPermissionSetup) {
                    InitialPermissionSetup(
                        notificationGranted = notificationGranted,
                        batteryOptimizationIgnored = batteryOptimizationIgnored,
                        usageAccessGranted = usageAccessGranted,
                        bluetoothGranted = bluetoothGranted,
                        bluetoothEnabled = bluetoothEnabled,
                        onRequestBluetooth = {
                            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) bluetoothGranted = true
                            else if (bluetoothGranted) runCatching { context.startActivity(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) }
                            else {
                                val prefs = context.getSharedPreferences("spg_permission_attempts", android.content.Context.MODE_PRIVATE)
                                val denials = prefs.getInt("bluetooth_denials", 0)
                                if (denials >= 2) runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))) }
                                else bluetoothLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                            }
                        },
                        onRequestNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationGranted) {
                                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else notificationGranted = true
                        },
                        onOpenBatteryOptimization = {
                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:" + context.packageName)
                            }
                            runCatching { context.startActivity(intent) }
                        },
                        onOpenUsageAccess = {
                            runCatching { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                        },
                        onContinue = {
                            setupOpenedFromSettings = false
                            setupDismissedThisSession = true
                            permissionSetupRequest.value = false
                        }
                    )
                }
            }
        }

    }
}

@Composable
private fun InitialPermissionSetup(
    notificationGranted: Boolean,
    batteryOptimizationIgnored: Boolean,
    usageAccessGranted: Boolean,
    bluetoothGranted: Boolean,
    bluetoothEnabled: Boolean,
    onRequestBluetooth: () -> Unit,
    onRequestNotifications: () -> Unit,
    onOpenBatteryOptimization: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onContinue: () -> Unit
) {
    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth().heightIn(max = 680.dp)
        ) {
            Column(
                Modifier.fillMaxWidth().padding(16.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("PERSIAPAN AWAL", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text("Siapkan Superd Power Guard", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Atur akses yang mendukung notifikasi pemantauan, auto-start saat charger tersambung, dan analisis penggunaan. Anda tetap bisa melanjutkan tanpa memberikan akses opsional.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SetupPermissionRow("Notifikasi pemantauan", "Disarankan agar kartu layanan terlihat di panel notifikasi.", notificationGranted, "IZINKAN", onRequestNotifications)
                SetupPermissionRow("Optimasi baterai", "Pengecualian membantu Android mengizinkan auto-start saat charger tersambung.", batteryOptimizationIgnored, "ATUR", onOpenBatteryOptimization)
                SetupPermissionRow("Akses penggunaan", "Opsional — diperlukan untuk analisis penggunaan aplikasi.", usageAccessGranted, "ATUR", onOpenUsageAccess)
                SetupPermissionRow("Perangkat terdekat (Bluetooth)", "Opsional — untuk memantau baterai TWS dan aksesori di widget.", bluetoothGranted, "ATUR", onRequestBluetooth)
                if (bluetoothGranted && !bluetoothEnabled) SetupPermissionRow("Bluetooth sistem", "Bluetooth sedang mati.", false, "AKTIFKAN", onRequestBluetooth)
                Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) { Text("Lanjut ke aplikasi") }
                Text("Akses opsional tidak akan dipaksakan. Anda dapat mengubahnya kapan saja melalui Setelan.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            }
        }
    }
}

@Composable
private fun SetupPermissionRow(
    title: String,
    description: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant), shape = RoundedCornerShape(14.dp)) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                if (granted) Text("PASS", color = StatusReadyGreen, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                else TextButton(onClick = onAction) { Text(if (actionLabel == "AKTIFKAN") "AKTIFKAN ›" else "ATUR ›", color = AmberThermal, fontWeight = FontWeight.Bold) }
            }
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
