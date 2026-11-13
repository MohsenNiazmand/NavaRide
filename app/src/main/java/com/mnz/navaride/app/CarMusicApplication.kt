package com.mnz.navaride.app

import android.app.Application
import com.mnz.navaride.media.source.StorageMediaSourceManager
import com.mnz.navaride.media.source.StorageVolumeReceiver

class CarMusicApplication : Application() {
    lateinit var container: AppContainer
        private set

    private var volumeReceiver: StorageVolumeReceiver? = null

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)

        volumeReceiver = StorageVolumeReceiver {
            (container.mediaSourceRepository as? StorageMediaSourceManager)?.refreshSources()
        }.also { it.register(this) }
    }

    override fun onTerminate() {
        volumeReceiver?.unregister(this)
        super.onTerminate()
    }
}
