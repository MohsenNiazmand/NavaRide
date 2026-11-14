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
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.mnz.navaride.ui.components.shouldUseLightStatusBarIcons
import com.mnz.navaride.ui.navigation.MainNavigationRoot
import com.mnz.navaride.ui.theme.AppTheme
import com.mnz.navaride.ui.theme.NavaRideTheme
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

    override fun attachBaseContext(newBase: Context) {
        val tag = AppSettings(newBase).languageTag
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

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            permissionState = PermissionState.GRANTED
            triggerScan()
            promptBluetoothOnce()
        } else {
            val permission = getStoragePermission()
            val showRationale = ActivityCompat.shouldShowRequestPermissionRationale(this, permission)
            permissionState = if (!showRationale) {
                PermissionState.PERMANENTLY_DENIED
            } else {
                PermissionState.DENIED
            }
            promptBluetoothOnce()
        }
    }

    private var pendingBluetoothScan = false

    private val bluetoothPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        appContainer.bluetoothAudioAdapter.refreshState()
        if (pendingBluetoothScan && appContainer.bluetoothAudioAdapter.hasScanPermission()) {
            pendingBluetoothScan = false
            appContainer.bluetoothAudioAdapter.startScan()
        } else {
            pendingBluetoothScan = false
            maybeRequestEnableBluetooth()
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
    ) { /* handle notification permission result if needed */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        theme = appContainer.appSettings.theme
        languageTag = appContainer.appSettings.languageTag

        checkPermissionAndScan()

        setContent {
            NavaRideTheme(appTheme = theme) {
                val defaultBg = MaterialTheme.colorScheme.background
                var statusBarColor by remember { mutableStateOf<Color?>(null) }
                val activeStatusBarColor = statusBarColor ?: defaultBg
                val view = LocalView.current
                SideEffect {
                    @Suppress("DEPRECATION")
                    window.statusBarColor = activeStatusBarColor.toArgb()
                    WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars =
                        shouldUseLightStatusBarIcons(activeStatusBarColor)
                }

                val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    containerColor = activeStatusBarColor,
                    contentWindowInsets = WindowInsets.navigationBars,
                    snackbarHost = { androidx.compose.material3.SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    MainNavigationRoot(
                        appContainer = appContainer,
                        permissionState = permissionState,
                        onRequestPermission = { requestStoragePermission() },
                        onOpenSettings = { openAppSettings() },
                        snackbarHostState = snackbarHostState,
                        onExit = { finish() },
                        onRequestBluetoothPermission = { requestBluetoothPermission() },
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
                        onStatusBarColorChange = { statusBarColor = it },
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
            val controller = appContainer.playbackController
            val handled = when (appContainer.vehicleInputAdapter.mapKeyEvent(event.keyCode, event)) {
                VehicleAction.PLAY_PAUSE -> { controller.playPause(); true }
                VehicleAction.NEXT -> { controller.skipToNext(); true }
                VehicleAction.PREVIOUS -> { controller.skipToPrevious(); true }
                else -> false
            }
            if (handled) return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onResume() {
        super.onResume()
        appContainer.bluetoothAudioAdapter.refreshState()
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

    private fun getStoragePermission(): String {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
    }

    private fun checkPermissionAndScan() {
        val permission = getStoragePermission()
        if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
            permissionState = PermissionState.GRANTED
            triggerScan()
            promptBluetoothOnce()
        } else {
            requestStoragePermission()
        }
    }

    fun requestStoragePermission() {
        permissionLauncher.launch(getStoragePermission())
    }

    /** Asks for Bluetooth permission and enablement once, right after the storage prompt. */
    private fun promptBluetoothOnce() {
        val prefs = getSharedPreferences("app_prompts", Context.MODE_PRIVATE)
        if (prefs.getBoolean("bluetooth_prompted", false)) return
        prefs.edit().putBoolean("bluetooth_prompted", true).apply()
        if (!appContainer.bluetoothAudioAdapter.isSupported()) return
        if (appContainer.bluetoothAudioAdapter.hasPermission()) {
            maybeRequestEnableBluetooth()
        } else {
            requestBluetoothPermission()
        }
    }

    fun requestBluetoothPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            bluetoothPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_ADVERTISE
                )
            )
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
                bluetoothPermissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    }

    fun requestBluetoothDiscoverable() {
        if (!appContainer.bluetoothAudioAdapter.hasPermission()) {
            requestBluetoothPermission()
            return
        }
        try {
            val intent = Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                putExtra(android.bluetooth.BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
            }
            discoverableBluetoothLauncher.launch(intent)
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        }
    }

    private fun maybeRequestEnableBluetooth() {
        val adapter = appContainer.bluetoothAudioAdapter
        if (adapter.isSupported() && adapter.hasPermission() &&
            android.bluetooth.BluetoothAdapter.getDefaultAdapter()?.isEnabled == false
        ) {
            requestEnableBluetooth()
        }
    }

    fun requestEnableBluetooth() {
        try {
            enableBluetoothLauncher.launch(Intent(android.bluetooth.BluetoothAdapter.ACTION_REQUEST_ENABLE))
        } catch (_: Exception) {
            startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
        }
    }

    fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun openAppSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null)
        )
        startActivity(intent)
    }

    fun triggerScan() {
        lifecycleScope.launch(appContainer.dispatchers.io) {
            appContainer.mediaStoreScanner.scanMediaStore()
        }
    }
}
