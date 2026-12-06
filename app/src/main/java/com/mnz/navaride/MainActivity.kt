package com.mnz.navaride

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import java.util.Locale
import android.view.KeyEvent
import com.mnz.navaride.vehicle.keys.VehicleAction
import com.mnz.navaride.app.AppSettings
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.mnz.navaride.core.perf.LocalPerformanceProfile
import com.mnz.navaride.core.perf.PerformanceMode
import com.mnz.navaride.core.perf.VisualizerQuality
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.lifecycleScope
import com.mnz.navaride.app.AppContainer
import com.mnz.navaride.app.CarMusicApplication
import com.mnz.navaride.domain.model.SourceType
import com.mnz.navaride.domain.model.Track
import com.mnz.navaride.ui.components.shouldUseLightStatusBarIcons
import com.mnz.navaride.ui.navigation.MainNavigationRoot
import com.mnz.navaride.ui.theme.AppTheme
import com.mnz.navaride.ui.theme.NavaRideTheme
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch

enum class PermissionState {
    GRANTED,
    DENIED,
    PERMANENTLY_DENIED
}

class MainActivity : ComponentActivity() {
    private val appContainer: AppContainer
        get() = (application as CarMusicApplication).container

    private var theme by mutableStateOf(AppTheme.DARK)
    private var languageTag by mutableStateOf("")
    private var performanceMode by mutableStateOf(PerformanceMode.AUTO)
    private var visualizerQuality by mutableStateOf(VisualizerQuality.AUTO)

    override fun attachBaseContext(newBase: Context) {
        val tag = AppSettings.readLanguageTag(newBase)
        if (tag.isEmpty()) {
            super.attachBaseContext(newBase)
        } else {
            val locale = Locale.forLanguageTag(tag)
            Locale.setDefault(locale)
            val config = Configuration(newBase.resources.configuration)
            config.setLocale(locale)
            config.setLayoutDirection(locale)
            super.attachBaseContext(newBase.createConfigurationContext(config))
        }
    }

    var permissionState by mutableStateOf(PermissionState.DENIED)
        private set

    private var pendingBluetoothScan = false
    private var pendingBluetoothEnableAfterPermission = false
    private var hasCompletedInitialResume = false
    private var hasStartedPostGuideFlow = false
    private var isRunningStartupPermissionFlow = false

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            permissionState = PermissionState.GRANTED
        } else {
            val permission = getStoragePermission()
            val showRationale = ActivityCompat.shouldShowRequestPermissionRationale(this, permission)
            permissionState = if (!showRationale) {
                PermissionState.PERMANENTLY_DENIED
            } else {
                PermissionState.DENIED
            }
        }
        if (isRunningStartupPermissionFlow) {
            window.decorView.postDelayed({
                continueToNotificationPermissionAndScan()
            }, 450L)
        } else if (isGranted) {
            window.decorView.postDelayed({
                triggerScan()
            }, 450L)
        }
    }

    private val bluetoothPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        appContainer.bluetoothAudioAdapter.refreshState()
        if (pendingBluetoothScan && appContainer.bluetoothAudioAdapter.hasScanPermission()) {
            pendingBluetoothScan = false
            pendingBluetoothEnableAfterPermission = false
            appContainer.bluetoothAudioAdapter.startScan()
        } else if (pendingBluetoothEnableAfterPermission) {
            pendingBluetoothScan = false
            pendingBluetoothEnableAfterPermission = false
            maybeRequestEnableBluetooth()
        } else {
            pendingBluetoothScan = false
        }
    }

    private val enableBluetoothLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { appContainer.bluetoothAudioAdapter.refreshState() }

    private val discoverableBluetoothLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { appContainer.bluetoothAudioAdapter.refreshState() }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        if (isRunningStartupPermissionFlow) {
            isRunningStartupPermissionFlow = false
            if (permissionState == PermissionState.GRANTED) {
                window.decorView.postDelayed({
                    triggerScan()
                }, 500L)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        theme = appContainer.appSettings.theme
        languageTag = appContainer.appSettings.languageTag
        performanceMode = appContainer.appSettings.performanceMode
        visualizerQuality = appContainer.appSettings.visualizerQuality

        if (ContextCompat.checkSelfPermission(this, getStoragePermission()) == PackageManager.PERMISSION_GRANTED) {
            permissionState = PermissionState.GRANTED
        }

        setContent {
            val perfProfile = remember(performanceMode, visualizerQuality) {
                appContainer.performanceProfileProvider.resolve(performanceMode, visualizerQuality)
            }
            LaunchedEffect(perfProfile.isLite) {
                (appContainer.playbackController as? com.mnz.navaride.playback.controller.Media3PlaybackController)
                    ?.setLiteMode(perfProfile.isLite)
            }
            CompositionLocalProvider(LocalPerformanceProfile provides perfProfile) {
            NavaRideTheme(appTheme = theme) {
                val defaultBg = MaterialTheme.colorScheme.background
                var statusBarColor by remember { mutableStateOf<Color?>(null) }
                val activeStatusBarColor = statusBarColor ?: defaultBg
                val view = LocalView.current
                LaunchedEffect(activeStatusBarColor) {
                    @Suppress("DEPRECATION")
                    window.statusBarColor = activeStatusBarColor.toArgb()
                    WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
                        shouldUseLightStatusBarIcons(activeStatusBarColor)
                }

                val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }
                var isLeftHandDrive by remember { mutableStateOf(appContainer.appSettings.isLeftHandDrive) }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = activeStatusBarColor,
                    contentWindowInsets = WindowInsets.navigationBars,
                    snackbarHost = { androidx.compose.material3.SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    MainNavigationRoot(
                        appContainer = appContainer,
                        isLeftHandDrive = isLeftHandDrive,
                        onIsLeftHandDriveChange = {
                            isLeftHandDrive = it
                            appContainer.appSettings.isLeftHandDrive = it
                        },
                        permissionState = permissionState,
                        onRequestPermission = { requestStoragePermission() },
                        onOpenSettings = { openAppSettings() },
                        snackbarHostState = snackbarHostState,
                        onExit = { finish() },
                        onBluetoothTabSelected = { onBluetoothTabSelected() },
                        onRequestBluetoothPermission = {
                            pendingBluetoothEnableAfterPermission = true
                            requestBluetoothPermission()
                        },
                        onEnableBluetooth = { requestEnableBluetooth() },
                        onMakeBluetoothDiscoverable = { requestBluetoothDiscoverable() },
                        onStartBluetoothScan = { requestBluetoothScan() },
                        theme = theme,
                        onThemeChange = {
                            theme = it
                            appContainer.appSettings.theme = it
                        },
                        languageTag = languageTag,
                        onLanguageChange = {
                            appContainer.appSettings.languageTag = it
                            languageTag = it
                            recreate()
                        },
                        performanceMode = performanceMode,
                        onPerformanceModeChange = {
                            performanceMode = it
                            appContainer.appSettings.performanceMode = it
                        },
                        visualizerQuality = visualizerQuality,
                        onVisualizerQualityChange = {
                            visualizerQuality = it
                            appContainer.appSettings.visualizerQuality = it
                        },
                        autoDetectedLite = appContainer.performanceProfileProvider.autoDetectedLite,
                        onGestureGuideCompleted = { onHomeGestureGuideCompleted() },
                        onStatusBarColorChange = { statusBarColor = it },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
            }
        }

        handleIncomingIntent(intent)

        // First launch: wait until the user finishes or skips the Home gesture walkthrough
        // before prompting permissions or starting the media scan.
        if (appContainer.appSettings.hasSeenHomeGestureGuide) {
            hasStartedPostGuideFlow = true
            window.decorView.postDelayed({
                startStartupPermissionsSequence()
            }, 1200L)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        val uriString = uri.toString()
        lifecycleScope.launch {
            val allTracks = appContainer.trackRepository.observeAllTracks().firstOrNull().orEmpty()
            val existingIndex = allTracks.indexOfFirst { it.contentUri == uriString }
            if (existingIndex >= 0) {
                appContainer.playbackController.playTracks(allTracks, existingIndex)
            } else {
                val displayName = uri.lastPathSegment?.substringAfterLast('/')?.ifBlank { null } ?: uriString
                val title = displayName.substringBeforeLast('.').ifBlank { displayName }
                val transientTrack = Track(
                    id = -uriString.hashCode().toLong(),
                    contentUri = uriString,
                    sourceId = "external_intent",
                    sourceType = SourceType.OTHER,
                    displayName = displayName,
                    title = title,
                    artist = "",
                    album = "",
                    albumArtist = "",
                    genre = "",
                    year = null,
                    trackNumber = null,
                    discNumber = null,
                    durationMs = 0L,
                    mimeType = intent.type ?: "audio/*",
                    sizeBytes = 0L,
                    modifiedAt = System.currentTimeMillis(),
                    albumArtCacheKey = null
                )
                appContainer.playbackController.playTrack(transientTrack)
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val action = appContainer.vehicleInputAdapter.mapKeyEvent(event.keyCode, event)
            if (appContainer.playbackSourceCoordinator.dispatchVehicleAction(action)) {
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onStart() {
        super.onStart()
        (appContainer.playbackController as? com.mnz.navaride.playback.controller.Media3PlaybackController)
            ?.setUiVisible(true)
    }

    override fun onStop() {
        (appContainer.playbackController as? com.mnz.navaride.playback.controller.Media3PlaybackController)
            ?.setUiVisible(false)
        com.mnz.navaride.core.log.BtLog.buffer.flushNow()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        if (!hasCompletedInitialResume) {
            hasCompletedInitialResume = true
            // Defer Bluetooth Binder IPC off frame 0 on weak head units; initial scan is
            // already scheduled 1500ms after onCreate to avoid blocking first paint.
            window.decorView.postDelayed({
                appContainer.bluetoothAudioAdapter.refreshState()
            }, 400L)
            return
        }
        appContainer.bluetoothAudioAdapter.refreshState()
        // Do not scan while the first-launch gesture guide or sequential permission dialogs are active.
        if (!hasStartedPostGuideFlow || isRunningStartupPermissionFlow) {
            return
        }
        if (permissionState != PermissionState.GRANTED) {
            val permission = getStoragePermission()
            if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
                permissionState = PermissionState.GRANTED
                triggerScan()
            }
        } else {
            // Pick up songs added to storage while the app was in the background.
            triggerScan()
        }
    }

    private fun onHomeGestureGuideCompleted() {
        if (hasStartedPostGuideFlow) return
        hasStartedPostGuideFlow = true
        window.decorView.postDelayed({
            startStartupPermissionsSequence()
        }, 450L)
    }

    private fun startStartupPermissionsSequence() {
        val permission = getStoragePermission()
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            permissionState = PermissionState.GRANTED
            isRunningStartupPermissionFlow = true
            continueToNotificationPermissionAndScan()
        } else {
            isRunningStartupPermissionFlow = true
            requestStoragePermission()
        }
    }

    private fun continueToNotificationPermissionAndScan() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestNotificationPermission()
            return
        }
        isRunningStartupPermissionFlow = false
        if (permissionState == PermissionState.GRANTED) {
            window.decorView.postDelayed({
                triggerScan()
            }, 500L)
        }
    }

    private fun getStoragePermission(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    fun requestStoragePermission() {
        try {
            permissionLauncher.launch(getStoragePermission())
        } catch (_: Throwable) {}
    }

    /**
     * Triggered only when the user explicitly selects the Bluetooth tab in the sidebar,
     * so the app never prompts for Bluetooth on launch.
     */
    private fun onBluetoothTabSelected() {
        val adapter = appContainer.bluetoothAudioAdapter
        adapter.refreshState()
        if (!adapter.isSupported()) return
        window.decorView.post {
            if (!adapter.hasPermission()) {
                pendingBluetoothEnableAfterPermission = true
                requestBluetoothPermission()
            } else {
                maybeRequestEnableBluetooth()
            }
        }
    }

    fun requestBluetoothPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                bluetoothPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.BLUETOOTH_CONNECT,
                        Manifest.permission.BLUETOOTH_SCAN,
                        Manifest.permission.BLUETOOTH_ADVERTISE
                    )
                )
            } catch (_: Throwable) {}
        }
    }

    fun requestBluetoothScan() {
        val adapter = appContainer.bluetoothAudioAdapter
        if (adapter.hasPermission() && adapter.hasScanPermission()) {
            adapter.startScan()
        } else {
            pendingBluetoothScan = true
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                requestBluetoothPermission()
            } else {
                try {
                    bluetoothPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                } catch (_: Throwable) {}
            }
        }
    }

    fun requestBluetoothDiscoverable() {
        if (!appContainer.bluetoothAudioAdapter.hasPermission()) {
            pendingBluetoothEnableAfterPermission = true
            requestBluetoothPermission()
            return
        }
        try {
            val intent = Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                putExtra(android.bluetooth.BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
            }
            discoverableBluetoothLauncher.launch(intent)
        } catch (_: Throwable) {
            openBluetoothSettingsFallback()
        }
    }

    private fun maybeRequestEnableBluetooth() {
        val adapter = appContainer.bluetoothAudioAdapter
        val isDisabled = try {
            (getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager)
                ?.adapter?.isEnabled == false
        } catch (_: Throwable) {
            false
        }
        if (adapter.isSupported() && adapter.hasPermission() && isDisabled) {
            requestEnableBluetooth()
        }
    }

    fun requestEnableBluetooth() {
        try {
            enableBluetoothLauncher.launch(Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_ENABLE))
        } catch (_: Throwable) {
            openBluetoothSettingsFallback()
        }
    }

    private fun openBluetoothSettingsFallback() {
        try {
            startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        } catch (_: Throwable) {
            if (!appContainer.bluetoothAudioAdapter.openOemBluetoothApp()) {
                try {
                    startActivity(Intent(Settings.ACTION_SETTINGS))
                } catch (_: Throwable) {}
            }
        }
    }

    fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                try {
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } catch (_: Throwable) {}
            }
        }
    }

    fun openAppSettings() {
        try {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.fromParts("package", packageName, null)
            )
            startActivity(intent)
        } catch (_: Throwable) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (_: Throwable) {}
        }
    }

    fun triggerScan(force: Boolean = false) {
        lifecycleScope.launch(appContainer.dispatchers.io) {
            appContainer.mediaStoreScanner.scanMediaStore(force = force)
        }
    }
}
