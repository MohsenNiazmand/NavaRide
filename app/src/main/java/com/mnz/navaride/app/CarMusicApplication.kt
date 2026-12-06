package com.mnz.navaride.app

import android.app.Application
import android.util.Log
import com.mnz.navaride.core.log.BtLog
import com.mnz.navaride.core.perf.PerfMonitor
import com.mnz.navaride.media.source.StorageMediaSourceManager
import com.mnz.navaride.media.source.StorageVolumeReceiver
import com.mnz.navaride.vehicle.power.PowerResumeReceiver
import java.io.File

class CarMusicApplication : Application() {
    lateinit var container: AppContainer
        private set

    private var volumeReceiver: StorageVolumeReceiver? = null
    private var powerResumeReceiver: PowerResumeReceiver? = null

    override fun onCreate() {
        super.onCreate()
        BtLog.attachFile(File(filesDir, "navaride_logs.txt"))
        installCrashLogger()
        container = AppContainer(this)
        PerfMonitor.markAppCreated(this, container.appSettings.perfHudEnabled)

        volumeReceiver = StorageVolumeReceiver {
            (container.mediaSourceRepository as? StorageMediaSourceManager)?.refreshSources()
        }.also { it.register(this) }

        powerResumeReceiver = PowerResumeReceiver().also {
            it.register(this, container.appSettings.customPowerActions)
        }
    }

    private fun installCrashLogger() {
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val trace = Log.getStackTraceString(throwable).take(2500)
                BtLog.e("UNCAUGHT CRASH on thread '${thread.name}':\n$trace")
                BtLog.buffer.flushNow()
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    override fun onTerminate() {
        volumeReceiver?.unregister(this)
        powerResumeReceiver?.unregister(this)
        super.onTerminate()
    }
}
