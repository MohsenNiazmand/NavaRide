package com.mnz.navaride.vehicle.device

/**
 * Real underlying head unit hardware/software platform, detected from system properties,
 * Build identifiers, and OEM packages (independent of front-panel marketing stickers).
 */
enum class HeadUnitPlatform {
    XYAUTO_AC8227L,
    FYT_SYU,
    TOPWAY_TS,
    ALLWINNER,
    ROCKCHIP_MTC,
    GOODOCOM_GENERIC,
    AOSP_AUTOMOTIVE,
    GENERIC_ANDROID
}

/**
 * How this device connects to a phone and routes Bluetooth music audio to speakers.
 */
enum class BluetoothAudioTechnology {
    /** Standard Android A2DP Sink (profile 11) + AVRCP MediaBrowserService through Android AudioFlinger. */
    AOSP_A2DP_SINK,

    /** Hardware Bluetooth module routed through the car MCU/DSP and controlled by an OEM BT app/service. */
    OEM_MCU_BLUETOOTH,

    /** Both AOSP A2DP Sink/AVRCP and an OEM Bluetooth package are present (controls may work in 3rd-party apps while MCU audio routing depends on OEM BT). */
    HYBRID_SINK_AND_OEM,

    /** Standard phone/tablet or head unit without A2DP Sink or OEM Bluetooth receiver support. */
    SOURCE_ONLY_OR_UNSUPPORTED
}

/**
 * Recommended strategy for NavaRide to activate Bluetooth audio on this device.
 */
enum class BluetoothRoutingStrategy {
    DIRECT_AOSP_SINK,
    OEM_HANDOFF_REQUIRED,
    UNSUPPORTED
}

data class DetectedOemPackage(
    val packageName: String,
    val isLaunchable: Boolean,
    val vendorHint: String
)

data class HeadUnitProfile(
    val platform: HeadUnitPlatform,
    val btTechnology: BluetoothAudioTechnology,
    val routingStrategy: BluetoothRoutingStrategy,
    val manufacturer: String,
    val brand: String,
    val model: String,
    val board: String,
    val hardware: String,
    val device: String,
    val fingerprint: String,
    val androidVersion: String,
    val sdkInt: Int,
    val totalRamMb: Long,
    val cpuCores: Int,
    val isLowRamDevice: Boolean,
    val hasAutomotiveFeature: Boolean,
    val a2dpSinkSupported: Boolean,
    val avrcpControllerSupported: Boolean,
    val mediaBrowserServices: List<String>,
    val detectedOemPackages: List<DetectedOemPackage>,
    val primaryOemPackage: String?
) {
    /**
     * True when this device can act as a Bluetooth audio receiver (car head unit / A2DP Sink / OEM BT)
     * or the user explicitly configured an OEM Bluetooth package. False on standard phones/tablets/TVs.
     */
    fun shouldShowBluetoothReceiverUi(customOemPackage: String = ""): Boolean {
        if (customOemPackage.isNotBlank()) return true
        if (btTechnology != BluetoothAudioTechnology.SOURCE_ONLY_OR_UNSUPPORTED) return true
        return platform != HeadUnitPlatform.GENERIC_ANDROID
    }

    fun toReportString(): String = buildString {
        appendLine("=== NavaRide Head Unit & Bluetooth Profile ===")
        appendLine("Detected Platform: $platform")
        appendLine("Bluetooth Audio Tech: $btTechnology")
        appendLine("Routing Strategy: $routingStrategy")
        appendLine("Manufacturer / Brand: $manufacturer / $brand")
        appendLine("Model / Device: $model / $device")
        appendLine("Board / Hardware: $board / $hardware")
        appendLine("Android: $androidVersion (SDK $sdkInt)")
        appendLine("RAM / CPU: ${totalRamMb} MB (lowRam=$isLowRamDevice), $cpuCores cores")
        appendLine("Automotive Feature: $hasAutomotiveFeature")
        appendLine("Fingerprint: $fingerprint")
        appendLine("A2DP Sink Supported: $a2dpSinkSupported, AVRCP Controller: $avrcpControllerSupported")
        appendLine("BT MediaBrowser Services: ${mediaBrowserServices.ifEmpty { listOf("none") }}")
        appendLine(
            "Detected OEM BT Packages: " +
                if (detectedOemPackages.isEmpty()) "none"
                else detectedOemPackages.joinToString { "${it.packageName}(${it.vendorHint}, launchable=${it.isLaunchable})" }
        )
        appendLine("Primary OEM BT Package: ${primaryOemPackage ?: "none"}")
    }
}
