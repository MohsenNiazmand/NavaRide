package com.mnz.navaride.media.bluetooth

import android.content.Context
import android.content.Intent
import com.mnz.navaride.core.log.BtLog

interface OemAudioSourceSwitcher {
    fun isAvailable(): Boolean
    fun switchToBluetoothSource(): Boolean
    fun switchToLocalSource(): Boolean
}

/**
 * Optional audio source switcher for proprietary head units (e.g. FYT/SYU, Topway, TS10, Autochips)
 * where Bluetooth audio routing is managed by a separate manufacturer Bluetooth application.
 * Uses only public Android PackageManager intents without hidden APIs or reflection.
 */
class IntentBasedOemSwitcher(
    private val context: Context,
    private val customPackageProvider: () -> String = { "" }
) : OemAudioSourceSwitcher {

    companion object {
        val DEFAULT_OEM_BT_PACKAGES = listOf(
            "com.syu.bt",
            "com.ts.bt",
            "com.tw.bt",
            "com.xyauto.bt",
            "com.xyauto.bluetooth",
            "com.autochips.bluetooth",
            "com.car.bt",
            "com.goodocom.gocsdk",
            "com.goc.bt",
            "com.hzbhd.bt",
            "com.forfan.bt",
            "com.microntek.bluetooth",
            "com.hct.bt",
            "com.my.bt",
            "com.roadrover.bt"
        )
    }

    private fun candidatePackages(): List<String> {
        val custom = customPackageProvider().trim()
        return if (custom.isNotEmpty()) {
            listOf(custom) + DEFAULT_OEM_BT_PACKAGES
        } else {
            DEFAULT_OEM_BT_PACKAGES
        }
    }

    fun findLaunchIntent(): Intent? {
        val pm = context.packageManager
        for (pkg in candidatePackages()) {
            try {
                val launch = pm.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    return launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } catch (_: Throwable) {}
        }
        return null
    }

    override fun isAvailable(): Boolean = findLaunchIntent() != null

    override fun switchToBluetoothSource(): Boolean {
        val intent = findLaunchIntent() ?: return false
        return try {
            BtLog.i("OemAudioSourceSwitcher: launching OEM BT package ${intent.`package`}")
            context.startActivity(intent)
            true
        } catch (t: Throwable) {
            BtLog.e("OemAudioSourceSwitcher: failed to launch OEM BT package", t)
            false
        }
    }

    override fun switchToLocalSource(): Boolean {
        if (!isAvailable()) return false
        BtLog.i("OemAudioSourceSwitcher: switching to local audio source (standard Android audio focus takes over)")
        return true
    }
}
