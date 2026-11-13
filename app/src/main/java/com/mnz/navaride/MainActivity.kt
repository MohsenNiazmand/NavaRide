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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.mnz.navaride.app.AppContainer
import com.mnz.navaride.app.CarMusicApplication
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
        } else {
            val permission = getStoragePermission()
            val showRationale = ActivityCompat.shouldShowRequestPermissionRationale(this, permission)
            permissionState = if (!showRationale) {
                PermissionState.PERMANENTLY_DENIED
            } else {
                PermissionState.DENIED
            }
        }
    }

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
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    MainNavigationRoot(
                        appContainer = appContainer,
                        permissionState = permissionState,
                        onRequestPermission = { requestStoragePermission() },
                        onOpenSettings = { openAppSettings() },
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
        if (permissionState != PermissionState.GRANTED) {
            val permission = getStoragePermission()
            if (ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED) {
                permissionState = PermissionState.GRANTED
                triggerScan()
            }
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
        } else {
            requestStoragePermission()
        }
    }

    fun requestStoragePermission() {
        permissionLauncher.launch(getStoragePermission())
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
