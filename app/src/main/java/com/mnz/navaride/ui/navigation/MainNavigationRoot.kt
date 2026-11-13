package com.mnz.navaride.ui.navigation

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.mnz.navaride.domain.model.SourceType
import com.mnz.navaride.domain.model.Track
import com.mnz.navaride.media.deletion.DeleteTrackResult
import com.mnz.navaride.ui.components.ConfirmDeleteDialog
import com.mnz.navaride.feature.settings.AppearanceScreen
import com.mnz.navaride.ui.theme.AppTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mnz.navaride.PermissionState
import com.mnz.navaride.R
import com.mnz.navaride.app.AppContainer
import com.mnz.navaride.domain.playback.RepeatMode
import com.mnz.navaride.feature.bluetooth.BluetoothScreen
import com.mnz.navaride.feature.equalizer.EqualizerScreen
import com.mnz.navaride.feature.library.LibraryScreen
import com.mnz.navaride.feature.nowplaying.NowPlayingScreen
import com.mnz.navaride.feature.queue.QueueScreen
import com.mnz.navaride.feature.settings.AdvancedPlaybackScreen
import com.mnz.navaride.feature.settings.DrivingUxScreen
import com.mnz.navaride.feature.settings.OnlineServicesScreen
import com.mnz.navaride.feature.settings.StartupSettingsScreen
import com.mnz.navaride.feature.settings.VehicleKeysScreen
import kotlinx.coroutines.launch

enum class NavTab(val labelRes: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    NOW_PLAYING(R.string.nav_home, Icons.Default.MusicNote),
    LIBRARY(R.string.nav_library, Icons.Default.LibraryMusic),
    QUEUE(R.string.action_queue, Icons.Default.QueueMusic),
    EQUALIZER(R.string.equalizer_title, Icons.Default.Equalizer),
    BLUETOOTH(R.string.source_bluetooth, Icons.Default.Bluetooth),
    SETTINGS(R.string.settings_title, Icons.Default.Settings)
}

enum class SettingsSubScreen {
    MAIN,
    DRIVING_UX,
    STARTUP,
    VEHICLE_KEYS,
    ADVANCED_PLAYBACK,
    ONLINE_SERVICES,
    APPEARANCE
}

@Composable
fun MainNavigationRoot(
    appContainer: AppContainer,
    modifier: Modifier = Modifier,
    permissionState: PermissionState = PermissionState.GRANTED,
    onRequestPermission: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    theme: AppTheme = AppTheme.DARK,
    onThemeChange: (AppTheme) -> Unit = {},
    languageTag: String = "",
    onLanguageChange: (String) -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(NavTab.NOW_PLAYING) }
    var settingsSubScreen by remember { mutableStateOf(SettingsSubScreen.MAIN) }

    val scope = rememberCoroutineScope()
    val playbackState by appContainer.playbackController.playbackState.collectAsState()
    val queue by appContainer.playbackController.queue.collectAsState()
    val currentIndex by appContainer.playbackController.currentIndex.collectAsState()
    val allTracks by appContainer.trackRepository.observeAllTracks().collectAsState(initial = emptyList())
    val scanProgress by appContainer.mediaStoreScanner.scanProgress.collectAsState()

    var pendingDelete by remember { mutableStateOf<Track?>(null) }
    var consentTrack by remember { mutableStateOf<Track?>(null) }

    fun removeFromPlayerQueue(track: Track) {
        val idx = queue.indexOfFirst { it.contentUri == track.contentUri }
        if (idx >= 0) appContainer.playbackController.removeFromQueue(idx)
    }

    val consentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val track = consentTrack
        consentTrack = null
        if (track != null && result.resultCode == Activity.RESULT_OK) {
            scope.launch {
                appContainer.trackDeletionManager.onSystemConsentGranted(track.id)
                removeFromPlayerQueue(track)
            }
        }
    }

    pendingDelete?.let { track ->
        ConfirmDeleteDialog(
            itemName = track.title.ifEmpty { track.displayName },
            onConfirm = {
                pendingDelete = null
                scope.launch {
                    when (val r = appContainer.trackDeletionManager.deleteTrack(track)) {
                        is DeleteTrackResult.Deleted -> removeFromPlayerQueue(track)
                        is DeleteTrackResult.RequiresUserConsent -> {
                            consentTrack = track
                            consentLauncher.launch(r.intentSenderRequest)
                        }
                        is DeleteTrackResult.Error -> Unit
                    }
                }
            },
            onDismiss = { pendingDelete = null }
        )
    }

    val currentTrack = queue.getOrNull(currentIndex)

    Row(modifier = modifier.fillMaxSize()) {
        NavigationRail(
            modifier = Modifier.fillMaxHeight()
        ) {
            NavTab.values().forEach { tab ->
                NavigationRailItem(
                    icon = { Icon(tab.icon, contentDescription = stringResource(tab.labelRes)) },
                    label = { Text(stringResource(tab.labelRes)) },
                    selected = selectedTab == tab,
                    onClick = {
                        selectedTab = tab
                        if (tab == NavTab.SETTINGS) {
                            settingsSubScreen = SettingsSubScreen.MAIN
                        }
                    }
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        ) {
            when (selectedTab) {
                NavTab.NOW_PLAYING -> {
                    NowPlayingScreen(
                        playbackState = playbackState,
                        onPlayPause = { appContainer.playbackController.playPause() },
                        onSkipNext = { appContainer.playbackController.skipToNext() },
                        onSkipPrevious = { appContainer.playbackController.skipToPrevious() },
                        onSeekTo = { pos -> appContainer.playbackController.seekTo(pos) },
                        onShuffleToggle = {
                            appContainer.playbackController.setShuffle(!playbackState.shuffleMode)
                        },
                        onRepeatToggle = {
                            val nextMode = when (playbackState.repeatMode) {
                                RepeatMode.OFF -> RepeatMode.ALL
                                RepeatMode.ALL -> RepeatMode.ONE
                                RepeatMode.ONE -> RepeatMode.OFF
                            }
                            appContainer.playbackController.setRepeatMode(nextMode)
                        },
                        onDeleteClick = currentTrack
                            ?.takeIf { it.sourceType != SourceType.BLUETOOTH && it.sourceType != SourceType.REMOTE }
                            ?.let { t -> { pendingDelete = t } },
                        onOpenQueue = { selectedTab = NavTab.QUEUE }
                    )
                }
                NavTab.LIBRARY -> {
                    LibraryScreen(
                        tracks = allTracks,
                        onTrackClick = { track -> appContainer.playbackController.playTrack(track) },
                        onFavoriteToggle = { track ->
                            scope.launch {
                                appContainer.trackRepository.setFavorite(track.id, !track.isFavorite)
                            }
                        },
                        onDeleteTrack = { track -> pendingDelete = track },
                        permissionState = permissionState,
                        onRequestPermission = onRequestPermission,
                        onOpenSettings = onOpenSettings,
                        scanProgress = scanProgress,
                        onRescan = {
                            scope.launch(appContainer.dispatchers.io) {
                                appContainer.mediaStoreScanner.scanMediaStore()
                            }
                        }
                    )
                }
                NavTab.QUEUE -> {
                    QueueScreen(
                        queueTracks = queue,
                        currentTrackIndex = currentIndex,
                        onTrackClick = { index ->
                            appContainer.playbackController.seekToQueueItem(index)
                        },
                        onRemoveFromQueue = { index ->
                            appContainer.playbackController.removeFromQueue(index)
                        },
                        onMoveItem = { from, to ->
                            appContainer.playbackController.moveQueueItem(from, to)
                        },
                        onClearQueue = {
                            appContainer.playbackController.clearQueue()
                        }
                    )
                }
                NavTab.EQUALIZER -> {
                    EqualizerScreen(
                        manager = appContainer.equalizerManager
                    )
                }
                NavTab.BLUETOOTH -> {
                    BluetoothScreen(
                        adapter = appContainer.bluetoothAudioAdapter
                    )
                }
                NavTab.SETTINGS -> {
                    when (settingsSubScreen) {
                        SettingsSubScreen.MAIN -> {
                            SettingsMenu(
                                onNavigate = { sub -> settingsSubScreen = sub }
                            )
                        }
                        SettingsSubScreen.DRIVING_UX -> DrivingUxScreen()
                        SettingsSubScreen.STARTUP -> StartupSettingsScreen(
                            prefs = appContainer.startupPreferences
                        )
                        SettingsSubScreen.VEHICLE_KEYS -> VehicleKeysScreen(
                            adapter = appContainer.vehicleInputAdapter as com.mnz.navaride.vehicle.keys.DefaultVehicleInputAdapter,
                            onReset = { appContainer.vehicleInputAdapter.resetMappings() }
                        )
                        SettingsSubScreen.ADVANCED_PLAYBACK -> AdvancedPlaybackScreen()
                        SettingsSubScreen.ONLINE_SERVICES -> OnlineServicesScreen()
                        SettingsSubScreen.APPEARANCE -> AppearanceScreen(
                            languageTag = languageTag,
                            theme = theme,
                            onLanguageChange = onLanguageChange,
                            onThemeChange = onThemeChange
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsMenu(
    onNavigate: (SettingsSubScreen) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 16.dp),
                color = MaterialTheme.colorScheme.primary
            )
        }
        item {
            ListItem(
                headlineContent = { Text(stringResource(R.string.appearance_title)) },
                modifier = Modifier.clickable { onNavigate(SettingsSubScreen.APPEARANCE) }
            )
        }
        item {
            ListItem(
                headlineContent = { Text(stringResource(R.string.driving_ux_title)) },
                modifier = Modifier.clickable { onNavigate(SettingsSubScreen.DRIVING_UX) }
            )
        }
        item {
            ListItem(
                headlineContent = { Text(stringResource(R.string.startup_settings_title)) },
                modifier = Modifier.clickable { onNavigate(SettingsSubScreen.STARTUP) }
            )
        }
        item {
            ListItem(
                headlineContent = { Text(stringResource(R.string.vehicle_keys_title)) },
                modifier = Modifier.clickable { onNavigate(SettingsSubScreen.VEHICLE_KEYS) }
            )
        }
        item {
            ListItem(
                headlineContent = { Text(stringResource(R.string.advanced_playback_title)) },
                modifier = Modifier.clickable { onNavigate(SettingsSubScreen.ADVANCED_PLAYBACK) }
            )
        }
        item {
            ListItem(
                headlineContent = { Text(stringResource(R.string.online_services_title)) },
                modifier = Modifier.clickable { onNavigate(SettingsSubScreen.ONLINE_SERVICES) }
            )
        }
    }
}
