package com.mnz.navaride.app

import android.content.Context
import androidx.room.Room
import com.mnz.navaride.core.coroutine.AppDispatchers
import com.mnz.navaride.core.perf.PerformanceProfileProvider
import com.mnz.navaride.data.local.database.NavaRideDatabase
import com.mnz.navaride.data.repository.RoomPlaylistRepository
import com.mnz.navaride.data.repository.RoomTrackRepository
import com.mnz.navaride.domain.playback.PlaybackController
import com.mnz.navaride.domain.playback.PlaybackSourceCoordinator
import com.mnz.navaride.domain.repository.MediaSourceRepository
import com.mnz.navaride.domain.repository.PlaylistRepository
import com.mnz.navaride.domain.repository.TrackRepository
import com.mnz.navaride.media.bluetooth.BluetoothAudioSourceAdapter
import com.mnz.navaride.media.bluetooth.IntentBasedOemSwitcher
import com.mnz.navaride.media.bluetooth.OemAudioSourceSwitcher
import com.mnz.navaride.media.bluetooth.SystemBluetoothAudioAdapter
import com.mnz.navaride.audio.effects.AudioCapabilitiesProvider
import com.mnz.navaride.audio.effects.EqualizerManager
import com.mnz.navaride.app.startup.StartupPreferences
import com.mnz.navaride.vehicle.device.AndroidHeadUnitDetector
import com.mnz.navaride.vehicle.device.HeadUnitDetector
import com.mnz.navaride.vehicle.ignition.DefaultIgnitionStateProvider
import com.mnz.navaride.vehicle.ignition.IgnitionStateProvider
import com.mnz.navaride.vehicle.keys.DefaultVehicleInputAdapter
import com.mnz.navaride.vehicle.keys.VehicleInputAdapter
import com.mnz.navaride.media.deletion.TrackDeletionManager
import com.mnz.navaride.media.scanner.MediaStoreScanner
import com.mnz.navaride.media.source.StorageMediaSourceManager
import com.mnz.navaride.playback.controller.Media3PlaybackController
import com.mnz.navaride.playback.coordinator.DefaultPlaybackSourceCoordinator
import com.mnz.navaride.playback.persistence.PlaybackPersistenceManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

/**
 * Manual DI container. Holds app-level singletons.
 * Avoids DI framework overhead until real complexity justifies it (see ADR-005).
 */
class AppContainer(private val context: Context) {
    val dispatchers = AppDispatchers()
    private val appScope = CoroutineScope(SupervisorJob() + dispatchers.main)

    val database: NavaRideDatabase by lazy {
        Room.databaseBuilder(
            context,
            NavaRideDatabase::class.java,
            NavaRideDatabase.DATABASE_NAME
        )
            .addMigrations(NavaRideDatabase.MIGRATION_1_2)
            .fallbackToDestructiveMigration()
            .build()
    }

    val trackRepository: TrackRepository by lazy {
        RoomTrackRepository(database.trackDao())
    }

    val playlistRepository: PlaylistRepository by lazy {
        RoomPlaylistRepository(database.playlistDao())
    }

    val mediaStoreScanner: MediaStoreScanner by lazy {
        MediaStoreScanner(context, database)
    }

    private val rawPlaybackController: PlaybackController by lazy {
        Media3PlaybackController(
            context = context,
            coroutineScope = appScope,
            persistenceManager = playbackPersistenceManager,
            trackRepository = trackRepository,
            autoResume = { startupPreferences.autoResume },
            startupPreferences = startupPreferences
        )
    }

    val oemAudioSourceSwitcher: OemAudioSourceSwitcher by lazy {
        IntentBasedOemSwitcher(context, customPackageProvider = { appSettings.oemBtPackage })
    }

    private val rawBluetoothAudioAdapter: BluetoothAudioSourceAdapter by lazy {
        SystemBluetoothAudioAdapter(context, oemSwitcher = oemAudioSourceSwitcher)
    }

    val playbackSourceCoordinator: PlaybackSourceCoordinator by lazy {
        DefaultPlaybackSourceCoordinator(
            localGate = rawPlaybackController,
            bluetoothGate = rawBluetoothAudioAdapter,
            oemSwitcher = oemAudioSourceSwitcher
        ).also { coordinator ->
            rawPlaybackController.bindSourceCoordinator(coordinator)
            rawBluetoothAudioAdapter.bindSourceCoordinator(coordinator)
        }
    }

    val playbackController: PlaybackController
        get() {
            playbackSourceCoordinator // ensure coordinator is bound
            return rawPlaybackController
        }

    val mediaSourceRepository: MediaSourceRepository by lazy {
        StorageMediaSourceManager(context)
    }

    val playbackPersistenceManager: PlaybackPersistenceManager by lazy {
        PlaybackPersistenceManager(database.playbackSnapshotDao())
    }

    val trackDeletionManager: TrackDeletionManager by lazy {
        TrackDeletionManager(context, trackRepository)
    }

    val bluetoothAudioAdapter: BluetoothAudioSourceAdapter
        get() {
            playbackSourceCoordinator // ensure coordinator is bound
            return rawBluetoothAudioAdapter
        }

    val vehicleInputAdapter: VehicleInputAdapter by lazy {
        DefaultVehicleInputAdapter(context)
    }

    val audioCapabilitiesProvider: AudioCapabilitiesProvider by lazy {
        AudioCapabilitiesProvider()
    }

    val equalizerManager: EqualizerManager by lazy {
        EqualizerManager(context)
    }

    val appSettings: AppSettings by lazy { AppSettings(context) }

    val performanceProfileProvider: PerformanceProfileProvider by lazy {
        PerformanceProfileProvider(context, appSettings)
    }

    val startupPreferences: StartupPreferences by lazy {
        StartupPreferences(context)
    }

    val ignitionStateProvider: IgnitionStateProvider by lazy {
        DefaultIgnitionStateProvider()
    }

    val headUnitDetector: HeadUnitDetector by lazy {
        AndroidHeadUnitDetector(context, bluetoothAudioAdapter)
    }
}
