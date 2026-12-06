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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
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
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import com.mnz.navaride.domain.playback.PlaybackState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.graphics.Color
import com.mnz.navaride.core.perf.LocalPerformanceProfile
import com.mnz.navaride.core.perf.PerfMonitor
import com.mnz.navaride.core.perf.PerformanceMode
import com.mnz.navaride.core.perf.VisualizerQuality
import com.mnz.navaride.ui.components.PerfHudOverlay
import com.mnz.navaride.ui.components.MiniPlayer
import com.mnz.navaride.ui.components.ScanLoadingOverlay
import com.mnz.navaride.ui.components.computeStatusBarColor
import com.mnz.navaride.ui.components.isPlayerTrackLoaded
import com.mnz.navaride.ui.components.rememberArtworkAccent
import com.mnz.navaride.ui.components.shouldShowInitialScanOverlay
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mnz.navaride.ui.theme.NavaElectricCyan
import com.mnz.navaride.ui.theme.NavaBlue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mnz.navaride.PermissionState
import com.mnz.navaride.R
import com.mnz.navaride.app.AppContainer
import com.mnz.navaride.domain.playback.ActiveAudioSource
import com.mnz.navaride.domain.playback.PlayOrderMode
import com.mnz.navaride.feature.bluetooth.BluetoothScreen
import com.mnz.navaride.feature.equalizer.EqualizerScreen
import com.mnz.navaride.feature.library.LibraryScreen
import com.mnz.navaride.feature.nowplaying.NowPlayingScreen
import com.mnz.navaride.feature.settings.AppLogsScreen
import com.mnz.navaride.feature.settings.DeviceInfoScreen
import com.mnz.navaride.feature.settings.DrivingUxScreen
import com.mnz.navaride.feature.settings.StartupSettingsScreen
import com.mnz.navaride.feature.settings.VehicleKeysScreen
import com.mnz.navaride.vehicle.keys.VehicleAction
import kotlinx.coroutines.launch

enum class NavTab(val labelRes: Int, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    NOW_PLAYING(R.string.nav_home, Icons.Default.MusicNote),
    LIBRARY(R.string.nav_library, Icons.Default.LibraryMusic),
    EQUALIZER(R.string.equalizer_title, Icons.Default.Equalizer),
    BLUETOOTH(R.string.source_bluetooth, Icons.Default.Bluetooth),
    SETTINGS(R.string.settings_title, Icons.Default.Settings)
}

enum class SettingsSubScreen {
    MAIN,
    DRIVING_UX,
    STARTUP,
    VEHICLE_KEYS,
    APPEARANCE,
    DEVICE_INFO,
    LOGS
}

@Composable
fun MainNavigationRoot(
    appContainer: AppContainer,
    modifier: Modifier = Modifier,
    isLeftHandDrive: Boolean = true,
    onIsLeftHandDriveChange: (Boolean) -> Unit = {},
    permissionState: PermissionState = PermissionState.GRANTED,
    onRequestPermission: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    snackbarHostState: androidx.compose.material3.SnackbarHostState? = null,
    onExit: () -> Unit = {},
    onBluetoothTabSelected: () -> Unit = {},
    onRequestBluetoothPermission: () -> Unit = {},
    onEnableBluetooth: () -> Unit = {},
    onMakeBluetoothDiscoverable: () -> Unit = {},
    onStartBluetoothScan: () -> Unit = {},
    theme: AppTheme = AppTheme.DARK,
    onThemeChange: (AppTheme) -> Unit = {},
    languageTag: String = "",
    onLanguageChange: (String) -> Unit = {},
    performanceMode: PerformanceMode = PerformanceMode.AUTO,
    onPerformanceModeChange: (PerformanceMode) -> Unit = {},
    visualizerQuality: VisualizerQuality = VisualizerQuality.AUTO,
    onVisualizerQualityChange: (VisualizerQuality) -> Unit = {},
    autoDetectedLite: Boolean = false,
    onGestureGuideCompleted: () -> Unit = {},
    onStatusBarColorChange: (Color) -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf(NavTab.NOW_PLAYING) }
    var openHomeFromMiniPlayer by remember { mutableStateOf(false) }
    var settingsSubScreen by remember { mutableStateOf(SettingsSubScreen.MAIN) }

    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        androidx.compose.runtime.withFrameNanos {
            PerfMonitor.markFirstFrameDrawn()
        }
    }
    // Library UI state lives here so it survives switching to other tabs; a fresh start resets it.
    var libraryTab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(0) }
    var librarySearch by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var libraryGroupKey by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    var lastBackPressMs by remember { mutableStateOf(0L) }
    val exitMessage = stringResource(R.string.exit_press_back_again)
    androidx.activity.compose.BackHandler(enabled = true) {
        when {
            selectedTab == NavTab.SETTINGS && settingsSubScreen != SettingsSubScreen.MAIN ->
                settingsSubScreen = SettingsSubScreen.MAIN
            selectedTab != NavTab.NOW_PLAYING -> selectedTab = NavTab.NOW_PLAYING
            else -> {
                val now = android.os.SystemClock.elapsedRealtime()
                if (shouldExit(lastBackPressMs, now)) {
                    onExit()
                } else {
                    lastBackPressMs = now
                    scope.launch {
                        snackbarHostState?.currentSnackbarData?.dismiss()
                        snackbarHostState?.showSnackbar(exitMessage)
                    }
                }
            }
        }
    }
    var sleepJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    // The playback position ticks every 500 ms. It is split out of the state that drives this
    // screen, so only the progress bars recompose on a tick instead of the whole UI (important
    // on slow head units with long song lists).
    val controller = appContainer.playbackController
    val playbackState by remember(controller) {
        controller.playbackState.map { it.copy(currentPositionMs = 0L) }.distinctUntilChanged()
    }.collectAsState(initial = PlaybackState())
    val positionFlow = remember(controller) {
        controller.playbackState.map { it.currentPositionMs }.distinctUntilChanged()
    }
    val queue by appContainer.playbackController.queue.collectAsState()
    val currentIndex by appContainer.playbackController.currentIndex.collectAsState()
    // Emit the initial Room snapshot immediately (0ms delay) so weak head units show the library
    // without waiting, then debounce rapid multi-chunk scan updates by 350ms.
    @OptIn(kotlinx.coroutines.FlowPreview::class)
    val allTracks by remember {
        var emittedInitial = false
        appContainer.trackRepository.observeAllTracks().debounce { list ->
            if (!emittedInitial && list.isNotEmpty()) {
                emittedInitial = true
                0L
            } else {
                350L
            }
        }
    }.collectAsState(initial = emptyList())
    val scanProgress by appContainer.mediaStoreScanner.scanProgress.collectAsState()

    val activeSource by appContainer.playbackSourceCoordinator.activeSource.collectAsState()
    val btStatus by appContainer.bluetoothAudioAdapter.status.collectAsState(initial = null)
    val headUnitProfile by produceState(initialValue = appContainer.headUnitDetector.getCachedProfile()) {
        if (value == null) {
            value = appContainer.headUnitDetector.detect(forceRefresh = false)
        }
    }
    var customOemPackage by remember { mutableStateOf(appContainer.appSettings.oemBtPackage) }
    val showBluetoothReceiver = remember(headUnitProfile, btStatus, customOemPackage) {
        val fromProfile = headUnitProfile?.shouldShowBluetoothReceiverUi(customOemPackage) == true
        val fromLiveBt = btStatus?.a2dpSinkSupported == true || btStatus?.hasOemBluetoothApp == true
        fromProfile || fromLiveBt || customOemPackage.isNotBlank()
    }
    val visibleTabs = remember(showBluetoothReceiver) {
        if (showBluetoothReceiver) NavTab.entries else NavTab.entries.filter { it != NavTab.BLUETOOTH }
    }
    LaunchedEffect(showBluetoothReceiver, selectedTab) {
        if (!showBluetoothReceiver && selectedTab == NavTab.BLUETOOTH) {
            selectedTab = NavTab.NOW_PLAYING
        }
    }
    val isBluetoothActive = showBluetoothReceiver && activeSource == ActiveAudioSource.BLUETOOTH && btStatus?.connectedDeviceName != null
    val btBannerText = stringResource(
        R.string.bluetooth_playing_from,
        btStatus?.connectedDeviceName ?: stringResource(R.string.source_bluetooth)
    )
    val effectivePlaybackState = if (isBluetoothActive && btStatus != null) {
        val btMeta = btStatus!!.mediaMetadata
        PlaybackState(
            currentTrackUri = null,
            title = btMeta.title.ifBlank { btBannerText },
            artist = if (btMeta.title.isNotBlank()) {
                if (btMeta.artist.isNotBlank()) "${btMeta.artist} • $btBannerText" else btBannerText
            } else {
                btMeta.artist
            },
            album = btMeta.album,
            isPlaying = btMeta.isPlaying || btStatus!!.a2dpSinkStreaming,
            hasNext = true,
            hasPrevious = true
        )
    } else if (playbackState.title.isEmpty() && allTracks.isNotEmpty() && !isPlayerTrackLoaded(playbackState.currentTrackUri, queue.size)) {
        playbackState.copy(
            title = stringResource(R.string.player_preparing),
            isLoading = true
        )
    } else {
        playbackState
    }

    var showHomeGestureGuide by remember {
        mutableStateOf(!appContainer.appSettings.hasSeenHomeGestureGuide)
    }
    var initialLoadCompleted by rememberSaveable { mutableStateOf(false) }
    val playerHasTrack = isPlayerTrackLoaded(playbackState.currentTrackUri, queue.size)
    if (playerHasTrack || allTracks.isNotEmpty() || appContainer.appSettings.lastFullScanAt > 0L) {
        initialLoadCompleted = true
    }
    val showInitialOverlay = !showHomeGestureGuide && !initialLoadCompleted && shouldShowInitialScanOverlay(
        isScanning = scanProgress.isScanning,
        hasTracksInDb = allTracks.isNotEmpty(),
        playerHasTrack = playerHasTrack
    )
    var gestureSwipeTrackEnabled by remember {
        mutableStateOf(appContainer.appSettings.gestureSwipeTrackEnabled)
    }
    var gestureTwoFingerVolumeEnabled by remember {
        mutableStateOf(appContainer.appSettings.gestureTwoFingerVolumeEnabled)
    }
    var gestureTwoFingerSeekEnabled by remember {
        mutableStateOf(appContainer.appSettings.gestureTwoFingerSeekEnabled)
    }
    var gestureFolderSwipeEnabled by remember {
        mutableStateOf(appContainer.appSettings.gestureTwoFingerFolderEnabled)
    }
    var gestureDoubleTapPlayPauseEnabled by remember {
        mutableStateOf(appContainer.appSettings.gestureDoubleTapPlayPauseEnabled)
    }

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
    // Library rows carry the live favorite flag; queue items are snapshots taken at play time.
    val liveCurrentTrack = remember(allTracks, playbackState.currentTrackUri, currentTrack) {
        allTracks.firstOrNull { it.contentUri == playbackState.currentTrackUri } ?: currentTrack
    }

    val perf = LocalPerformanceProfile.current
    val artColor by rememberArtworkAccent(playbackState.currentTrackUri)
    val targetAccent = artColor ?: NavaElectricCyan
    val unifiedAccent = if (perf.animateAccent) {
        animateColorAsState(targetAccent, tween(250), label = "unifiedAccent").value
    } else {
        targetAccent
    }
    val targetStatusBarColor = computeStatusBarColor(
        isNowPlayingTab = selectedTab == NavTab.NOW_PLAYING,
        themeBackground = MaterialTheme.colorScheme.background,
        nowPlayingAccent = targetAccent
    )
    LaunchedEffect(targetStatusBarColor) {
        onStatusBarColorChange(targetStatusBarColor)
    }

    val realDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
    val navFocusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val navKeyboardController = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    var isSidebarCollapsed by rememberSaveable { mutableStateOf(false) }
    val isHomeTab = selectedTab == NavTab.NOW_PLAYING
    val effectiveSidebarCollapsed = isSidebarCollapsed && isHomeTab
    val targetSidebarWidth = if (effectiveSidebarCollapsed) 0.dp else 104.dp
    val sidebarWidth = if (perf.enableTransitions) {
        animateDpAsState(
            targetValue = targetSidebarWidth,
            animationSpec = tween(200),
            label = "sidebarWidth"
        ).value
    } else {
        targetSidebarWidth
    }

    val navigationRailContent = @Composable {
        if (sidebarWidth > 0.dp) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(sidebarWidth)
                    .clipToBounds()
            ) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight().width(104.dp),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Spacer(Modifier.weight(1f))
                    visibleTabs.forEach { tab ->
                        NavigationRailItem(
                            modifier = Modifier
                                .padding(vertical = 4.dp)
                                .defaultMinSize(minHeight = 64.dp),
                            icon = {
                                Icon(
                                    tab.icon,
                                    contentDescription = stringResource(tab.labelRes),
                                    modifier = Modifier.size(30.dp)
                                )
                            },
                            label = {
                                Text(
                                    stringResource(tab.labelRes),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            },
                            selected = selectedTab == tab,
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                            ),
                            onClick = {
                                navFocusManager.clearFocus()
                                navKeyboardController?.hide()
                                openHomeFromMiniPlayer = false
                                selectedTab = tab
                                if (tab == NavTab.SETTINGS) {
                                    settingsSubScreen = SettingsSubScreen.MAIN
                                } else if (tab == NavTab.BLUETOOTH) {
                                    onBluetoothTabSelected()
                                }
                            }
                        )
                    }
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }

    val baseColorScheme = MaterialTheme.colorScheme
    val themedColorScheme = remember(baseColorScheme, targetAccent) {
        baseColorScheme.copy(
            primary = targetAccent,
            secondary = targetAccent
        )
    }

    MaterialTheme(
        colorScheme = themedColorScheme,
        typography = MaterialTheme.typography
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Ltr
        ) {
            Box(modifier = modifier.fillMaxSize()) {
                Row(modifier = Modifier.fillMaxSize()) {
                if (isLeftHandDrive) {
                    navigationRailContent()
                }

                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.compose.ui.platform.LocalLayoutDirection provides realDirection
                ) {
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clipToBounds()
                        ) {
                            val renderTab: @Composable (NavTab) -> Unit = { tab ->
                                when (tab) {
                                    NavTab.NOW_PLAYING -> {
                                        NowPlayingScreen(
                                            playbackState = effectivePlaybackState,
                                            positionFlow = positionFlow,
                                            onPlayPause = {
                                                appContainer.playbackSourceCoordinator.dispatchVehicleAction(VehicleAction.PLAY_PAUSE)
                                            },
                                            onSkipNext = {
                                                appContainer.playbackSourceCoordinator.dispatchVehicleAction(VehicleAction.NEXT)
                                            },
                                            onSkipPrevious = {
                                                appContainer.playbackSourceCoordinator.dispatchVehicleAction(VehicleAction.PREVIOUS)
                                            },
                                            onSeekTo = { pos ->
                                                if (!isBluetoothActive) appContainer.playbackController.seekTo(pos)
                                            },
                                            isFavorite = !isBluetoothActive && liveCurrentTrack?.isFavorite == true,
                                            onFavoriteToggle = if (isBluetoothActive) null else liveCurrentTrack?.let { t ->
                                                { scope.launch { appContainer.trackRepository.setFavorite(t.id, !t.isFavorite) } }
                                            },
                                            onPlayOrderClick = {
                                                if (!isBluetoothActive) {
                                                    val next = PlayOrderMode.from(playbackState.shuffleMode, playbackState.repeatMode).next()
                                                    appContainer.playbackController.setShuffle(next.shuffle)
                                                    appContainer.playbackController.setRepeatMode(next.repeatMode)
                                                }
                                            },
                                            onDeleteClick = if (isBluetoothActive) null else currentTrack
                                                ?.takeIf { it.sourceType != SourceType.BLUETOOTH && it.sourceType != SourceType.REMOTE }
                                                ?.let { t -> { pendingDelete = t } },
                                            accentOverride = unifiedAccent,
                                            currentFolderName = if (isBluetoothActive) null else {
                                                liveCurrentTrack?.folderPath
                                                    ?.replace('\\', '/')
                                                    ?.trim()
                                                    ?.trim('/')
                                                    ?.substringAfterLast('/')
                                                    ?.ifBlank { null }
                                                    ?: stringResource(R.string.label_root_folder)
                                            },
                                            onNextFolder = if (isBluetoothActive) null else {
                                                { appContainer.playbackController.skipToNextFolder() }
                                            },
                                            onPreviousFolder = if (isBluetoothActive) null else {
                                                { appContainer.playbackController.skipToPreviousFolder() }
                                            },
                                            swipeTrackEnabled = gestureSwipeTrackEnabled,
                                            twoFingerVolumeEnabled = gestureTwoFingerVolumeEnabled,
                                            twoFingerSeekEnabled = gestureTwoFingerSeekEnabled && !isBluetoothActive,
                                            folderSwipeEnabled = gestureFolderSwipeEnabled,
                                            doubleTapPlayPauseEnabled = gestureDoubleTapPlayPauseEnabled,
                                            showGestureGuide = showHomeGestureGuide && !showInitialOverlay,
                                            onDismissGestureGuide = {
                                                showHomeGestureGuide = false
                                                appContainer.appSettings.hasSeenHomeGestureGuide = true
                                                onGestureGuideCompleted()
                                            }
                                        )
                                    }
                                    NavTab.LIBRARY -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(MaterialTheme.colorScheme.background)
                                                .statusBarsPadding()
                                        ) {
                                            LibraryScreen(
                                                tracks = allTracks,
                                                selectedTabIndex = libraryTab,
                                                onTabSelected = { libraryTab = it },
                                                searchQuery = librarySearch,
                                                onSearchChange = { librarySearch = it },
                                                openedGroupKey = libraryGroupKey,
                                                onOpenedGroupChange = { libraryGroupKey = it },
                                                currentTrackUri = playbackState.currentTrackUri,
                                                isPlaying = playbackState.isPlaying,
                                                onTrackClick = { list, index -> appContainer.playbackController.playTracks(list, index) },
                                                onFolderTrackClick = { folderGroups, currentFolderIdx, trackIdx ->
                                                    appContainer.playbackController.playFolder(folderGroups, currentFolderIdx, trackIdx)
                                                },
                                                onShuffleAll = {
                                                    if (allTracks.isNotEmpty()) {
                                                        appContainer.playbackController.setShuffle(true)
                                                        val randomIndex = allTracks.indices.random()
                                                        appContainer.playbackController.playTracks(allTracks, randomIndex)
                                                    }
                                                },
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
                                                        appContainer.mediaStoreScanner.scanMediaStore(force = true)
                                                    }
                                                }
                                            )
                                        }
                                    }
                                    NavTab.EQUALIZER -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(MaterialTheme.colorScheme.background)
                                                .statusBarsPadding()
                                        ) {
                                            EqualizerScreen(
                                                manager = appContainer.equalizerManager,
                                                isLeftHandDrive = isLeftHandDrive
                                            )
                                        }
                                    }
                                    NavTab.BLUETOOTH -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(MaterialTheme.colorScheme.background)
                                                .statusBarsPadding()
                                        ) {
                                            BluetoothScreen(
                                                adapter = appContainer.bluetoothAudioAdapter,
                                                onRequestPermission = onRequestBluetoothPermission,
                                                onEnableBluetooth = onEnableBluetooth,
                                                onMakeDiscoverable = onMakeBluetoothDiscoverable,
                                                onStartScan = onStartBluetoothScan,
                                                onStopScan = { appContainer.bluetoothAudioAdapter.stopScan() },
                                                onPauseLocalPlayback = { appContainer.playbackController.pauseForSourceSwitch() },
                                                onToggleBluetoothPlayback = {
                                                    appContainer.playbackSourceCoordinator.onUserTogglesBluetoothPlayback()
                                                },
                                                onActivateBluetoothAudio = {
                                                    appContainer.playbackSourceCoordinator.onUserRequestsBluetoothPlayback()
                                                },
                                                onOpenAppSettings = onOpenSettings,
                                                oemPackage = customOemPackage,
                                                onOemPackageSave = {
                                                    customOemPackage = it
                                                    appContainer.appSettings.oemBtPackage = it
                                                    appContainer.bluetoothAudioAdapter.refreshState()
                                                }
                                            )
                                        }
                                    }
                                    NavTab.SETTINGS -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(MaterialTheme.colorScheme.background)
                                                .statusBarsPadding()
                                        ) {
                                            when (settingsSubScreen) {
                                                SettingsSubScreen.MAIN -> {
                                                    SettingsMenu(
                                                        onNavigate = { sub -> settingsSubScreen = sub }
                                                    )
                                                }
                                                SettingsSubScreen.DRIVING_UX -> DrivingUxScreen(
                                                    isLeftHandDrive = isLeftHandDrive,
                                                    onLeftHandDriveChange = onIsLeftHandDriveChange,
                                                    onSleepTimerSelected = { ms ->
                                                        sleepJob?.cancel()
                                                        sleepJob = ms?.let {
                                                            scope.launch {
                                                                kotlinx.coroutines.delay(it)
                                                                appContainer.playbackController.pause()
                                                            }
                                                        }
                                                    },
                                                    swipeTrackEnabled = gestureSwipeTrackEnabled,
                                                    onSwipeTrackEnabledChange = {
                                                        gestureSwipeTrackEnabled = it
                                                        appContainer.appSettings.gestureSwipeTrackEnabled = it
                                                    },
                                                    twoFingerVolumeEnabled = gestureTwoFingerVolumeEnabled,
                                                    onTwoFingerVolumeEnabledChange = {
                                                        gestureTwoFingerVolumeEnabled = it
                                                        appContainer.appSettings.gestureTwoFingerVolumeEnabled = it
                                                    },
                                                    twoFingerSeekEnabled = gestureTwoFingerSeekEnabled,
                                                    onTwoFingerSeekEnabledChange = {
                                                        gestureTwoFingerSeekEnabled = it
                                                        appContainer.appSettings.gestureTwoFingerSeekEnabled = it
                                                    },
                                                    folderSwipeEnabled = gestureFolderSwipeEnabled,
                                                    onFolderSwipeEnabledChange = {
                                                        gestureFolderSwipeEnabled = it
                                                        appContainer.appSettings.gestureTwoFingerFolderEnabled = it
                                                    },
                                                    doubleTapPlayPauseEnabled = gestureDoubleTapPlayPauseEnabled,
                                                    onDoubleTapPlayPauseEnabledChange = {
                                                        gestureDoubleTapPlayPauseEnabled = it
                                                        appContainer.appSettings.gestureDoubleTapPlayPauseEnabled = it
                                                    },
                                                    onReplayGestureGuide = {
                                                        appContainer.appSettings.hasSeenHomeGestureGuide = false
                                                        showHomeGestureGuide = true
                                                        settingsSubScreen = SettingsSubScreen.MAIN
                                                        selectedTab = NavTab.NOW_PLAYING
                                                    }
                                                )
                                                SettingsSubScreen.STARTUP -> StartupSettingsScreen(
                                                    prefs = appContainer.startupPreferences
                                                )
                                                SettingsSubScreen.VEHICLE_KEYS -> VehicleKeysScreen(
                                                    adapter = appContainer.vehicleInputAdapter as com.mnz.navaride.vehicle.keys.DefaultVehicleInputAdapter,
                                                    onReset = { appContainer.vehicleInputAdapter.resetMappings() }
                                                )
                                                SettingsSubScreen.APPEARANCE -> AppearanceScreen(
                                                    languageTag = languageTag,
                                                    theme = theme,
                                                    onLanguageChange = onLanguageChange,
                                                    onThemeChange = onThemeChange,
                                                    performanceMode = performanceMode,
                                                    onPerformanceModeChange = onPerformanceModeChange,
                                                    visualizerQuality = visualizerQuality,
                                                    onVisualizerQualityChange = onVisualizerQualityChange,
                                                    autoDetectedLite = autoDetectedLite
                                                )
                                                SettingsSubScreen.DEVICE_INFO -> DeviceInfoScreen(
                                                    detector = appContainer.headUnitDetector,
                                                    bluetoothAdapter = appContainer.bluetoothAudioAdapter,
                                                    currentOemPackage = customOemPackage,
                                                    onApplyOemPackage = { pkg ->
                                                        customOemPackage = pkg
                                                        appContainer.appSettings.oemBtPackage = pkg
                                                        appContainer.bluetoothAudioAdapter.refreshState()
                                                    }
                                                )
                                                SettingsSubScreen.LOGS -> AppLogsScreen(
                                                    bluetoothAdapter = appContainer.bluetoothAudioAdapter,
                                                    appSettings = appContainer.appSettings
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (perf.enableTransitions) {
                                AnimatedContent(
                                    targetState = selectedTab,
                                    transitionSpec = {
                                        if (targetState == NavTab.NOW_PLAYING && openHomeFromMiniPlayer) {
                                            (slideInVertically(
                                                animationSpec = tween(220, easing = FastOutSlowInEasing)
                                            ) { fullHeight -> fullHeight / 3 } + fadeIn(tween(180))) togetherWith
                                                fadeOut(tween(140))
                                        } else {
                                            fadeIn(tween(180)) togetherWith fadeOut(tween(150))
                                        }
                                    },
                                    label = "tab"
                                ) { tab ->
                                    renderTab(tab)
                                }
                            } else {
                                renderTab(selectedTab)
                            }
                            // First launch: keep overlay visible until the first track list is loaded into player
                            androidx.compose.animation.AnimatedVisibility(
                                visible = showInitialOverlay,
                                enter = androidx.compose.animation.fadeIn(animationSpec = tween(200)),
                                exit = androidx.compose.animation.fadeOut(animationSpec = tween(400))
                            ) {
                                ScanLoadingOverlay(scanProgress)
                            }
                        }

                        if (selectedTab != NavTab.NOW_PLAYING && effectivePlaybackState.title.isNotEmpty()) {
                            MiniPlayer(
                                playbackState = effectivePlaybackState,
                                positionFlow = positionFlow,
                                onPrevious = {
                                    appContainer.playbackSourceCoordinator.dispatchVehicleAction(VehicleAction.PREVIOUS)
                                },
                                onPlayPause = {
                                    appContainer.playbackSourceCoordinator.dispatchVehicleAction(VehicleAction.PLAY_PAUSE)
                                },
                                onNext = {
                                    appContainer.playbackSourceCoordinator.dispatchVehicleAction(VehicleAction.NEXT)
                                },
                                onOpen = {
                                    if (isBluetoothActive) {
                                        openHomeFromMiniPlayer = false
                                        selectedTab = NavTab.BLUETOOTH
                                    } else {
                                        openHomeFromMiniPlayer = true
                                        selectedTab = NavTab.NOW_PLAYING
                                    }
                                },
                                accentColor = unifiedAccent
                            )
                        }
                    }
                }

                    if (!isLeftHandDrive) {
                        navigationRailContent()
                    }
                }

                // Single outer-edge toggle handle shown only on Home tab
                if (isHomeTab) {
                    val handleShape = if (isLeftHandDrive) {
                        RoundedCornerShape(topEnd = 16.dp, bottomEnd = 16.dp)
                    } else {
                        RoundedCornerShape(topStart = 16.dp, bottomStart = 16.dp)
                    }
                    val handleIcon = if (isLeftHandDrive) {
                        if (isSidebarCollapsed) Icons.Default.ChevronRight else Icons.Default.ChevronLeft
                    } else {
                        if (isSidebarCollapsed) Icons.Default.ChevronLeft else Icons.Default.ChevronRight
                    }
                    Box(
                        modifier = Modifier
                            .align(if (isLeftHandDrive) androidx.compose.ui.Alignment.TopStart else androidx.compose.ui.Alignment.TopEnd)
                            .statusBarsPadding()
                            .padding(top = 18.dp)
                            .offset(x = if (isLeftHandDrive) sidebarWidth else -sidebarWidth)
                            .width(34.dp)
                            .height(58.dp)
                            .clip(handleShape)
                            .background(MaterialTheme.colorScheme.surface)
                            .clickable { isSidebarCollapsed = !isSidebarCollapsed },
                        contentAlignment = androidx.compose.ui.Alignment.Center
                    ) {
                        Icon(
                            imageVector = handleIcon,
                            contentDescription = stringResource(
                                if (isSidebarCollapsed) R.string.sidebar_expand else R.string.sidebar_collapse
                            ),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                PerfHudOverlay(
                    modifier = Modifier
                        .align(androidx.compose.ui.Alignment.TopEnd)
                        .statusBarsPadding()
                        .padding(top = 6.dp, end = 12.dp)
                )
            }
        }
    }
}

private data class SettingsEntry(
    val target: SettingsSubScreen,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val titleRes: Int,
    val descRes: Int
)

@Composable
fun SettingsMenu(
    onNavigate: (SettingsSubScreen) -> Unit
) {
    val entries = listOf(
        SettingsEntry(SettingsSubScreen.APPEARANCE, Icons.Default.Palette, R.string.appearance_title, R.string.settings_appearance_desc),
        SettingsEntry(SettingsSubScreen.DRIVING_UX, Icons.Default.DirectionsCar, R.string.driving_ux_title, R.string.settings_driving_desc),
        SettingsEntry(SettingsSubScreen.STARTUP, Icons.Default.PowerSettingsNew, R.string.startup_settings_title, R.string.settings_startup_desc),
        SettingsEntry(SettingsSubScreen.VEHICLE_KEYS, Icons.Default.Keyboard, R.string.vehicle_keys_title, R.string.settings_keys_desc),
        SettingsEntry(SettingsSubScreen.DEVICE_INFO, Icons.Default.Memory, R.string.settings_device_info_title, R.string.settings_device_info_desc),
        SettingsEntry(SettingsSubScreen.LOGS, Icons.Default.BugReport, R.string.settings_logs_title, R.string.settings_logs_desc)
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 28.dp, vertical = 20.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.settings_title),
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 6.dp),
                color = MaterialTheme.colorScheme.primary
            )
        }
        items(entries.size) { i ->
            val e = entries[i]
            androidx.compose.material3.Surface(
                shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier
                    .fillMaxWidth()
                    .androidx_clip(20.dp)
                    .clickable { onNavigate(e.target) }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f), androidx.compose.foundation.shape.CircleShape),
                        contentAlignment = androidx.compose.ui.Alignment.Center
                    ) {
                        Icon(e.icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.width(20.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(e.titleRes), style = MaterialTheme.typography.titleLarge)
                        Text(
                            stringResource(e.descRes),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        item {
            Spacer(Modifier.height(18.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                contentAlignment = androidx.compose.ui.Alignment.Center
            ) {
                androidx.compose.material3.Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF080F20).copy(alpha = 0.65f),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF00E5FF).copy(alpha = 0.30f)),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp),
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                    ) {
                        Text(
                            text = stringResource(R.string.app_version_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFF00E5FF).copy(alpha = 0.75f),
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(4.dp)
                                .background(Color(0xFF00E5FF).copy(alpha = 0.5f), CircleShape)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.crafted_by),
                            style = MaterialTheme.typography.labelLarge.copy(
                                shadow = androidx.compose.ui.graphics.Shadow(
                                    color = Color(0xFF00E5FF).copy(alpha = 0.65f),
                                    blurRadius = 16f
                                )
                            ),
                            color = Color(0xFF00E5FF),
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.8.sp
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

private fun Modifier.androidx_clip(radius: androidx.compose.ui.unit.Dp): Modifier =
    this.clip(androidx.compose.foundation.shape.RoundedCornerShape(radius))
