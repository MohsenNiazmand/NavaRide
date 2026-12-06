package com.mnz.navaride

import com.mnz.navaride.vehicle.device.BluetoothAudioTechnology
import com.mnz.navaride.vehicle.device.BluetoothRoutingStrategy
import com.mnz.navaride.vehicle.device.DetectedOemPackage
import com.mnz.navaride.vehicle.device.HeadUnitPlatform
import com.mnz.navaride.vehicle.device.classifyHeadUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HeadUnitDetectorTest {

    @Test
    fun classifiesXyAutoAc8227lWithHybridBluetooth() {
        val profile = classifyHeadUnit(
            manufacturer = "alps",
            brand = "alps",
            model = "8227L_demo",
            board = "ac8227l",
            hardware = "mt8227l",
            device = "8227L_demo",
            fingerprint = "alps/full_8227L_demo/8227L_demo:10/QP1A/123:userdebug/test-keys",
            androidVersion = "10",
            sdkInt = 29,
            totalRamMb = 1980L,
            cpuCores = 4,
            isLowRamDevice = true,
            hasAutomotiveFeature = false,
            a2dpSinkSupported = true,
            avrcpControllerSupported = true,
            mediaBrowserServices = listOf("com.android.bluetooth/com.android.bluetooth.avrcpcontroller.BluetoothMediaBrowserService"),
            detectedOemPackages = listOf(
                DetectedOemPackage("com.xyauto.bt", isLaunchable = true, vendorHint = "XYAuto")
            )
        )

        assertEquals(HeadUnitPlatform.XYAUTO_AC8227L, profile.platform)
        assertEquals(BluetoothAudioTechnology.HYBRID_SINK_AND_OEM, profile.btTechnology)
        assertEquals(BluetoothRoutingStrategy.OEM_HANDOFF_REQUIRED, profile.routingStrategy)
        assertEquals("com.xyauto.bt", profile.primaryOemPackage)
        assertTrue(profile.toReportString().contains("XYAUTO_AC8227L"))
    }

    @Test
    fun classifiesFytSyuWithOemMcuBluetoothOnly() {
        val profile = classifyHeadUnit(
            manufacturer = "FYT",
            brand = "SPRD",
            model = "uis7862",
            board = "ums512",
            hardware = "ums512",
            device = "fyt",
            fingerprint = "FYT/uis7862:10",
            androidVersion = "10",
            sdkInt = 29,
            totalRamMb = 4096L,
            cpuCores = 8,
            isLowRamDevice = false,
            hasAutomotiveFeature = false,
            a2dpSinkSupported = false,
            avrcpControllerSupported = false,
            mediaBrowserServices = emptyList(),
            detectedOemPackages = listOf(
                DetectedOemPackage("com.syu.ms", isLaunchable = false, vendorHint = "FYT/SYU"),
                DetectedOemPackage("com.syu.bt", isLaunchable = true, vendorHint = "FYT/SYU")
            )
        )

        assertEquals(HeadUnitPlatform.FYT_SYU, profile.platform)
        assertEquals(BluetoothAudioTechnology.OEM_MCU_BLUETOOTH, profile.btTechnology)
        assertEquals(BluetoothRoutingStrategy.OEM_HANDOFF_REQUIRED, profile.routingStrategy)
        assertEquals("com.syu.bt", profile.primaryOemPackage)
    }

    @Test
    fun classifiesPureAospAutomotiveAsDirectA2dpSink() {
        val profile = classifyHeadUnit(
            manufacturer = "Google",
            brand = "Android",
            model = "Automotive Emulator",
            board = "goldfish",
            hardware = "ranchu",
            device = "generic_car",
            fingerprint = "Android/sdk_car:14",
            androidVersion = "14",
            sdkInt = 34,
            totalRamMb = 4096L,
            cpuCores = 4,
            isLowRamDevice = false,
            hasAutomotiveFeature = true,
            a2dpSinkSupported = true,
            avrcpControllerSupported = true,
            mediaBrowserServices = listOf("com.android.bluetooth/com.android.bluetooth.a2dpsink.mbs.A2dpMediaBrowserService"),
            detectedOemPackages = emptyList()
        )

        assertEquals(HeadUnitPlatform.AOSP_AUTOMOTIVE, profile.platform)
        assertEquals(BluetoothAudioTechnology.AOSP_A2DP_SINK, profile.btTechnology)
        assertEquals(BluetoothRoutingStrategy.DIRECT_AOSP_SINK, profile.routingStrategy)
        assertEquals(null, profile.primaryOemPackage)
    }

    @Test
    fun classifiesGenericPhoneAsUnsupportedReceiver() {
        val profile = classifyHeadUnit(
            manufacturer = "Samsung",
            brand = "samsung",
            model = "SM-S918B",
            board = "kalama",
            hardware = "qcom",
            device = "dm3q",
            fingerprint = "samsung/dm3q:14",
            androidVersion = "14",
            sdkInt = 34,
            totalRamMb = 12288L,
            cpuCores = 8,
            isLowRamDevice = false,
            hasAutomotiveFeature = false,
            a2dpSinkSupported = false,
            avrcpControllerSupported = false,
            mediaBrowserServices = emptyList(),
            detectedOemPackages = emptyList()
        )

        assertEquals(HeadUnitPlatform.GENERIC_ANDROID, profile.platform)
        assertEquals(BluetoothAudioTechnology.SOURCE_ONLY_OR_UNSUPPORTED, profile.btTechnology)
        assertEquals(BluetoothRoutingStrategy.UNSUPPORTED, profile.routingStrategy)
        assertFalse(profile.shouldShowBluetoothReceiverUi())
        assertTrue(profile.shouldShowBluetoothReceiverUi(customOemPackage = "com.xyauto.bt"))
    }

    @Test
    fun xiaomiPhoneWithUnusedBluetoothMediaBrowserServiceHidesBluetoothReceiverUi() {
        val profile = classifyHeadUnit(
            manufacturer = "Xiaomi",
            brand = "Redmi",
            model = "23090RA98G",
            board = "zircon",
            hardware = "mt6886",
            device = "zircon",
            fingerprint = "Redmi/zircon_global/zircon:16/BP2A.250605.031.A3/OS3.0.302.0.WNOMIXM:user/release-keys",
            androidVersion = "16",
            sdkInt = 36,
            totalRamMb = 11385L,
            cpuCores = 8,
            isLowRamDevice = false,
            hasAutomotiveFeature = false,
            a2dpSinkSupported = false,
            avrcpControllerSupported = false,
            mediaBrowserServices = listOf(
                "com.android.bluetooth/com.android.bluetooth.avrcpcontroller.BluetoothMediaBrowserService"
            ),
            detectedOemPackages = emptyList()
        )

        assertEquals(HeadUnitPlatform.GENERIC_ANDROID, profile.platform)
        assertEquals(BluetoothAudioTechnology.SOURCE_ONLY_OR_UNSUPPORTED, profile.btTechnology)
        assertEquals(BluetoothRoutingStrategy.UNSUPPORTED, profile.routingStrategy)
        assertFalse(profile.shouldShowBluetoothReceiverUi())
    }
}
