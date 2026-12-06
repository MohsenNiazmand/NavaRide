package com.mnz.navaride.app

import android.app.Application
import com.mnz.navaride.core.perf.PerfMonitor
import com.mnz.navaride.media.source.StorageMediaSourceManager
import com.mnz.navaride.media.source.StorageVolumeReceiver
import com.mnz.navaride.vehicle.power.PowerResumeReceiver

class CarMusicApplication : Application() {
    lateinit var container: AppContainer
        private set

    private var volumeReceiver: StorageVolumeReceiver? = null
    private var powerResumeReceiver: PowerResumeReceiver? = null

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        PerfMonitor.markAppCreated(this, container.appSettings.perfHudEnabled)

        volumeReceiver = StorageVolumeReceiver {
            (container.mediaSourceRepository as? StorageMediaSourceManager)?.refreshSources()
        }.also { it.register(this) }

        powerResumeReceiver = PowerResumeReceiver().also {
            it.register(this, container.appSettings.customPowerActions)
        }
    }

    override fun onTerminate() {
        volumeReceiver?.unregister(this)
        powerResumeReceiver?.unregister(this)
        super.onTerminate()
    }
}
