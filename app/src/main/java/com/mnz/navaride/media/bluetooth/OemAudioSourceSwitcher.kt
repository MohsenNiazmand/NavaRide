package com.mnz.navaride.media.bluetooth

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import com.mnz.navaride.core.log.BtLog

interface OemAudioSourceSwitcher {
    fun isAvailable(): Boolean
    fun switchToBluetoothSource(): Boolean
    fun switchToLocalSource(): Boolean
}

/**
 * Optional audio source switcher for proprietary head units (e.g. FYT/SYU, Topway, TS10, Autochips/AC8227L)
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

        /** Known OEM BT Music activities for packages that omit CATEGORY_LAUNCHER (e.g. AC8227L AutoChips). */
        private val KNOWN_OEM_BT_ACTIVITIES = listOf(
            ComponentName("com.autochips.bluetooth", "com.autochips.bluetooth.BtMusicActivity"),
            ComponentName("com.autochips.bluetooth", "com.autochips.bluetooth.MainBluetoothActivity"),
            ComponentName("com.autochips.bluetooth", "com.autochips.bluetooth.BluetoothActivity"),
            ComponentName("com.xyauto.bt", "com.xyauto.bt.BtMusicActivity"),
            ComponentName("com.xyauto.bluetooth", "com.xyauto.bluetooth.BtMusicActivity")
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

        // 1. Standard launcher intent for installed OEM BT apps
        for (pkg in candidatePackages()) {
            try {
                val launch = pm.getLaunchIntentForPackage(pkg)
                if (launch != null) {
                    return launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            } catch (_: Throwable) {}
        }

        // 2. Explicit known BT Music activities (e.g. AutoChips AC8227L com.autochips.bluetooth/.BtMusicActivity)
        for (comp in KNOWN_OEM_BT_ACTIVITIES) {
            try {
                val explicit = Intent(Intent.ACTION_MAIN).apply {
                    component = comp
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                @Suppress("DEPRECATION")
                val resolved = pm.resolveActivity(explicit, 0)
                if (resolved?.activityInfo?.exported == true) {
                    return explicit
                }
            } catch (_: Throwable) {}
        }

        // 3. Fallback: inspect exported activities of any installed OEM BT package (preferring BT Music)
        for (pkg in candidatePackages()) {
            try {
                @Suppress("DEPRECATION")
                val pkgInfo = pm.getPackageInfo(pkg, PackageManager.GET_ACTIVITIES)
                val exported = pkgInfo.activities?.filter { it.exported && it.enabled }.orEmpty()
                val preferred = exported.firstOrNull { it.name.lowercase().contains("music") }
                    ?: exported.firstOrNull { it.name.lowercase().contains("bt") || it.name.lowercase().contains("bluetooth") }
                    ?: exported.firstOrNull()
                if (preferred != null) {
                    return Intent(Intent.ACTION_MAIN).apply {
                        component = ComponentName(pkg, preferred.name)
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                }
            } catch (_: Throwable) {}
        }

        return null
    }

    override fun isAvailable(): Boolean = findLaunchIntent() != null

    override fun switchToBluetoothSource(): Boolean {
        val intent = findLaunchIntent() ?: return false
        return try {
            val target = intent.component?.flattenToShortString() ?: intent.`package`
            BtLog.i("OemAudioSourceSwitcher: launching OEM BT target $target")
            context.startActivity(intent)
            true
        } catch (t: Throwable) {
            BtLog.e("OemAudioSourceSwitcher: failed to launch OEM BT target", t)
            false
        }
    }

    override fun switchToLocalSource(): Boolean {
        if (!isAvailable()) return false
        BtLog.i("OemAudioSourceSwitcher: switching to local audio source (standard Android audio focus takes over)")
        return true
    }
}
