package com.mnz.navaride.vehicle.device

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.mnz.navaride.core.log.BtLog
import com.mnz.navaride.media.bluetooth.BluetoothAudioSourceAdapter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext

/**
 * Detects the underlying car head unit platform, hardware capabilities, and Bluetooth audio
 * technology. Designed to run lazily off the main thread so it adds zero cold-start overhead.
 */
interface HeadUnitDetector {
    suspend fun detect(forceRefresh: Boolean = false): HeadUnitProfile
    fun getCachedProfile(): HeadUnitProfile?
}

internal data class KnownOemPackageSpec(
    val packageName: String,
    val vendorHint: String,
    val platformHint: HeadUnitPlatform
)

internal val KNOWN_OEM_BT_SPECS = listOf(
    KnownOemPackageSpec("com.xyauto.bt", "XYAuto", HeadUnitPlatform.XYAUTO_AC8227L),
    KnownOemPackageSpec("com.xyauto.bluetooth", "XYAuto", HeadUnitPlatform.XYAUTO_AC8227L),
    KnownOemPackageSpec("com.autochips.bluetooth", "Autochips/MTK", HeadUnitPlatform.XYAUTO_AC8227L),
    KnownOemPackageSpec("com.syu.bt", "FYT/SYU", HeadUnitPlatform.FYT_SYU),
    KnownOemPackageSpec("com.syu.ms", "FYT/SYU", HeadUnitPlatform.FYT_SYU),
    KnownOemPackageSpec("com.ts.bt", "Topway TS", HeadUnitPlatform.TOPWAY_TS),
    KnownOemPackageSpec("com.tw.bt", "Topway TW", HeadUnitPlatform.TOPWAY_TS),
    KnownOemPackageSpec("com.tw.service", "Topway TW", HeadUnitPlatform.TOPWAY_TS),
    KnownOemPackageSpec("com.hzbhd.bt", "Allwinner/HZBHD", HeadUnitPlatform.ALLWINNER),
    KnownOemPackageSpec("com.forfan.bt", "Allwinner/Forfan", HeadUnitPlatform.ALLWINNER),
    KnownOemPackageSpec("com.car.bt", "Generic Car BT", HeadUnitPlatform.ALLWINNER),
    KnownOemPackageSpec("com.microntek.bluetooth", "Rockchip/MTC", HeadUnitPlatform.ROCKCHIP_MTC),
    KnownOemPackageSpec("com.hct.bt", "Rockchip/HCT", HeadUnitPlatform.ROCKCHIP_MTC),
    KnownOemPackageSpec("com.goodocom.gocsdk", "Goodocom GOCSDK", HeadUnitPlatform.GOODOCOM_GENERIC),
    KnownOemPackageSpec("com.goc.bt", "Goodocom", HeadUnitPlatform.GOODOCOM_GENERIC),
    KnownOemPackageSpec("com.roadrover.bt", "Roadrover", HeadUnitPlatform.GENERIC_ANDROID),
    KnownOemPackageSpec("com.my.bt", "Generic Car BT", HeadUnitPlatform.GENERIC_ANDROID)
)

/**
 * Pure, deterministic classification of head unit platform and Bluetooth audio technology.
 * Kept separate from Android framework calls for thorough unit testing.
 */
fun classifyHeadUnit(
    manufacturer: String,
    brand: String,
    model: String,
    board: String,
    hardware: String,
    device: String,
    fingerprint: String,
    androidVersion: String,
    sdkInt: Int,
    totalRamMb: Long,
    cpuCores: Int,
    isLowRamDevice: Boolean,
    hasAutomotiveFeature: Boolean,
    a2dpSinkSupported: Boolean,
    avrcpControllerSupported: Boolean,
    mediaBrowserServices: List<String>,
    detectedOemPackages: List<DetectedOemPackage>
): HeadUnitProfile {
    val combinedId = listOf(manufacturer, brand, model, board, hardware, device, fingerprint)
        .joinToString(" ")
        .lowercase()
    val oemPkgNames = detectedOemPackages.map { it.packageName.lowercase() }.toSet()

    val platform = when {
        combinedId.contains("8227l") || combinedId.contains("yt921") || combinedId.contains("xyauto") ||
            oemPkgNames.any { it.contains("xyauto") || it.contains("autochips") } ->
            HeadUnitPlatform.XYAUTO_AC8227L

        combinedId.contains("fyt") || combinedId.contains("uis7862") || combinedId.contains("sc9853") ||
            oemPkgNames.any { it.startsWith("com.syu.") } ->
            HeadUnitPlatform.FYT_SYU

        combinedId.contains("ts10") || combinedId.contains("ts18") || combinedId.contains("ts7") ||
            combinedId.contains("ts8") || combinedId.contains("topway") ||
            oemPkgNames.any { it.startsWith("com.ts.") || it.startsWith("com.tw.") } ->
            HeadUnitPlatform.TOPWAY_TS

        combinedId.contains("allwinner") || combinedId.contains("sun8i") || combinedId.contains("sun50i") ||
            combinedId.contains("k2001") || combinedId.contains("t3_") || combinedId.contains("t5_") ||
            oemPkgNames.any { it.startsWith("com.hzbhd.") || it.startsWith("com.forfan.") } ->
            HeadUnitPlatform.ALLWINNER

        combinedId.contains("rk3368") || combinedId.contains("rk3399") || combinedId.contains("px5") ||
            combinedId.contains("px6") || combinedId.contains("mtcd") || combinedId.contains("mtce") ||
            oemPkgNames.any { it.startsWith("com.microntek.") || it.startsWith("com.hct.") } ->
            HeadUnitPlatform.ROCKCHIP_MTC

        oemPkgNames.any { it.contains("goodocom") || it.contains("goc") } ->
            HeadUnitPlatform.GOODOCOM_GENERIC

        hasAutomotiveFeature ->
            HeadUnitPlatform.AOSP_AUTOMOTIVE

        else ->
            HeadUnitPlatform.GENERIC_ANDROID
    }

    val hasOemBt = detectedOemPackages.isNotEmpty()
    // Require actual A2DP Sink (profile 11) support; many standard phones (e.g. Xiaomi/HyperOS)
    // expose BluetoothMediaBrowserService in com.android.bluetooth without enabling A2DP Sink.
    val hasAospSink = a2dpSinkSupported

    val btTechnology = when {
        hasOemBt && hasAospSink -> BluetoothAudioTechnology.HYBRID_SINK_AND_OEM
        hasOemBt -> BluetoothAudioTechnology.OEM_MCU_BLUETOOTH
        hasAospSink -> BluetoothAudioTechnology.AOSP_A2DP_SINK
        else -> BluetoothAudioTechnology.SOURCE_ONLY_OR_UNSUPPORTED
    }

    val routingStrategy = when (btTechnology) {
        BluetoothAudioTechnology.AOSP_A2DP_SINK -> BluetoothRoutingStrategy.DIRECT_AOSP_SINK
        BluetoothAudioTechnology.OEM_MCU_BLUETOOTH,
        BluetoothAudioTechnology.HYBRID_SINK_AND_OEM -> BluetoothRoutingStrategy.OEM_HANDOFF_REQUIRED
        BluetoothAudioTechnology.SOURCE_ONLY_OR_UNSUPPORTED -> BluetoothRoutingStrategy.UNSUPPORTED
    }

    val primaryOemPackage = detectedOemPackages
        .firstOrNull { it.isLaunchable }?.packageName
        ?: detectedOemPackages.firstOrNull()?.packageName

    return HeadUnitProfile(
        platform = platform,
        btTechnology = btTechnology,
        routingStrategy = routingStrategy,
        manufacturer = manufacturer,
        brand = brand,
        model = model,
        board = board,
        hardware = hardware,
        device = device,
        fingerprint = fingerprint,
        androidVersion = androidVersion,
        sdkInt = sdkInt,
        totalRamMb = totalRamMb,
        cpuCores = cpuCores,
        isLowRamDevice = isLowRamDevice,
        hasAutomotiveFeature = hasAutomotiveFeature,
        a2dpSinkSupported = a2dpSinkSupported,
        avrcpControllerSupported = avrcpControllerSupported,
        mediaBrowserServices = mediaBrowserServices,
        detectedOemPackages = detectedOemPackages,
        primaryOemPackage = primaryOemPackage
    )
}

class AndroidHeadUnitDetector(
    private val context: Context,
    private val bluetoothAdapter: BluetoothAudioSourceAdapter
) : HeadUnitDetector {

    @Volatile
    private var cachedProfile: HeadUnitProfile? = null

    override fun getCachedProfile(): HeadUnitProfile? = cachedProfile

    override suspend fun detect(forceRefresh: Boolean): HeadUnitProfile {
        cachedProfile?.takeIf { !forceRefresh }?.let { return it }

        return withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            val memInfo = ActivityManager.MemoryInfo()
            val totalRamMb = try {
                am?.getMemoryInfo(memInfo)
                memInfo.totalMem / (1024L * 1024L)
            } catch (_: Throwable) {
                0L
            }
            val isLowRam = try {
                am?.isLowRamDevice == true || (totalRamMb in 1..2200)
            } catch (_: Throwable) {
                false
            }
            val hasAutomotive = try {
                pm.hasSystemFeature(PackageManager.FEATURE_AUTOMOTIVE)
            } catch (_: Throwable) {
                false
            }

            val detectedOem = mutableListOf<DetectedOemPackage>()
            for (spec in KNOWN_OEM_BT_SPECS) {
                val installed = try {
                    @Suppress("DEPRECATION")
                    pm.getPackageInfo(spec.packageName, 0) != null
                } catch (_: Throwable) {
                    false
                }
                if (installed) {
                    val launchable = try {
                        pm.getLaunchIntentForPackage(spec.packageName) != null
                    } catch (_: Throwable) {
                        false
                    }
                    detectedOem.add(
                        DetectedOemPackage(
                            packageName = spec.packageName,
                            isLaunchable = launchable,
                            vendorHint = spec.vendorHint
                        )
                    )
                }
            }

            val btMediaBrowsers = try {
                @Suppress("DEPRECATION")
                pm.queryIntentServices(Intent("android.media.browse.MediaBrowserService"), 0)
                    .mapNotNull { ri ->
                        val pkg = ri.serviceInfo?.packageName ?: return@mapNotNull null
                        val cls = ri.serviceInfo?.name ?: return@mapNotNull null
                        if (pkg == context.packageName) return@mapNotNull null
                        val lower = "$pkg/$cls".lowercase()
                        if (lower.contains("bluetooth") || lower.contains("a2dp") || lower.contains("avrcp")) {
                            "$pkg/$cls"
                        } else null
                    }
                    .distinct()
            } catch (_: Throwable) {
                emptyList()
            }

            val btStatus = bluetoothAdapter.status.firstOrNull()
            val profile = classifyHeadUnit(
                manufacturer = Build.MANUFACTURER.orEmpty(),
                brand = Build.BRAND.orEmpty(),
                model = Build.MODEL.orEmpty(),
                board = Build.BOARD.orEmpty(),
                hardware = Build.HARDWARE.orEmpty(),
                device = Build.DEVICE.orEmpty(),
                fingerprint = Build.FINGERPRINT.orEmpty(),
                androidVersion = Build.VERSION.RELEASE.orEmpty(),
                sdkInt = Build.VERSION.SDK_INT,
                totalRamMb = totalRamMb,
                cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1),
                isLowRamDevice = isLowRam,
                hasAutomotiveFeature = hasAutomotive,
                a2dpSinkSupported = btStatus?.a2dpSinkSupported == true,
                avrcpControllerSupported = btStatus?.a2dpSinkSupported == true && btStatus.avrcpConnected,
                mediaBrowserServices = btMediaBrowsers,
                detectedOemPackages = detectedOem
            )
            cachedProfile = profile
            BtLog.i("HeadUnitDetector: platform=${profile.platform}, btTech=${profile.btTechnology}, ram=${profile.totalRamMb}MB, oem=${profile.primaryOemPackage}")
            profile
        }
    }
}
