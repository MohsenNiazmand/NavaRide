package com.mnz.navaride.core.perf

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.mnz.navaride.app.AppSettings

enum class PerformanceMode { AUTO, LITE, FULL }

enum class VisualizerQuality { AUTO, OFF, LOW, HIGH }

@Immutable
data class PerformanceProfile(
    val isLite: Boolean,
    val enableBlur: Boolean,
    val enableVisualizer: Boolean,
    val visualizerFps: Int,
    val visualizerBands: Int,
    val enableTransitions: Boolean,
    val artworkMaxPx: Int,
    val animateAccent: Boolean
) {
    fun withVisualizerQuality(quality: VisualizerQuality): PerformanceProfile = when (quality) {
        VisualizerQuality.AUTO -> this
        VisualizerQuality.OFF -> copy(enableVisualizer = false)
        VisualizerQuality.LOW -> copy(enableVisualizer = true, visualizerFps = 15, visualizerBands = 16)
        VisualizerQuality.HIGH -> copy(enableVisualizer = true, visualizerFps = 30, visualizerBands = 32)
    }

    companion object {
        val Full = PerformanceProfile(
            isLite = false,
            enableBlur = true,
            enableVisualizer = true,
            visualizerFps = 30,
            visualizerBands = 32,
            enableTransitions = true,
            artworkMaxPx = 640,
            animateAccent = true
        )

        val Lite = PerformanceProfile(
            isLite = true,
            enableBlur = false,
            enableVisualizer = true,
            visualizerFps = 15,
            visualizerBands = 16,
            enableTransitions = false,
            artworkMaxPx = 400,
            animateAccent = false
        )
    }
}

val LocalPerformanceProfile = staticCompositionLocalOf { PerformanceProfile.Full }

/**
 * Pure decision rule for whether the device should default to Lite mode when PerformanceMode.AUTO is selected.
 */
internal fun decideIsLite(
    isLowRam: Boolean,
    memClassMb: Int,
    totalMemBytes: Long,
    cores: Int,
    sdkInt: Int,
    is32BitOnly: Boolean
): Boolean {
    val threeGbBytes = 3L * 1024L * 1024L * 1024L
    if (isLowRam) return true
    if (memClassMb in 1..192) return true
    if (totalMemBytes in 1L..threeGbBytes) return true
    if (cores in 1..4 && sdkInt <= 29) return true
    if (is32BitOnly) return true
    return false
}

class PerformanceProfileProvider(
    context: Context,
    private val appSettings: AppSettings
) {
    val autoDetectedLite: Boolean by lazy {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        decideIsLite(
            isLowRam = am?.isLowRamDevice == true,
            memClassMb = am?.memoryClass ?: 0,
            totalMemBytes = mi.totalMem,
            cores = Runtime.getRuntime().availableProcessors(),
            sdkInt = Build.VERSION.SDK_INT,
            is32BitOnly = Build.SUPPORTED_64_BIT_ABIS.isEmpty()
        )
    }

    fun resolve(
        mode: PerformanceMode = appSettings.performanceMode,
        visualizerQuality: VisualizerQuality = appSettings.visualizerQuality
    ): PerformanceProfile {
        val base = when (mode) {
            PerformanceMode.LITE -> PerformanceProfile.Lite
            PerformanceMode.FULL -> PerformanceProfile.Full
            PerformanceMode.AUTO -> if (autoDetectedLite) PerformanceProfile.Lite else PerformanceProfile.Full
        }
        val resolved = base.withVisualizerQuality(visualizerQuality)
        val label = when (mode) {
            PerformanceMode.AUTO -> if (resolved.isLite) "AUTO(LITE)" else "AUTO(FULL)"
            PerformanceMode.LITE -> "LITE"
            PerformanceMode.FULL -> "FULL"
        }
        PerfMonitor.setProfileLabel(label)
        return resolved
    }
}
