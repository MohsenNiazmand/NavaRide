package com.mnz.navaride.core.perf

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Debug
import android.os.Process
import android.os.SystemClock
import android.view.Choreographer
import com.mnz.navaride.core.log.BtLog
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PerfHudSnapshot(
    val fps: Int = 0,
    val jankyPercent: Int = 0,
    val p95Ms: Float = 0f,
    val maxMs: Float = 0f,
    val pssMb: Int = 0,
    val startupMs: Long = 0L,
    val profileLabel: String = ""
)

/**
 * Lightweight in-app performance monitor designed for head units without ADB access.
 * When disabled (default), registers no Choreographer callbacks and incurs zero runtime overhead.
 */
object PerfMonitor {
    private const val WINDOW_MS = 5_000L
    private const val JANK_THRESHOLD_MS = 32f

    private val _enabled = MutableStateFlow(false)
    val enabled: StateFlow<Boolean> = _enabled.asStateFlow()

    private val _snapshot = MutableStateFlow(PerfHudSnapshot())
    val snapshot: StateFlow<PerfHudSnapshot> = _snapshot.asStateFlow()

    @Volatile private var appCreateElapsedMs: Long = 0L
    @Volatile private var startupToFirstFrameMs: Long = 0L
    @Volatile private var firstFrameMarked = false
    @Volatile private var deviceInfoLogged = false
    @Volatile private var currentProfileLabel: String = "AUTO"

    private var appContext: Context? = null
    private var lastFrameNanos: Long = 0L
    private var windowStartMs: Long = 0L
    private val frameDurationsMs = ArrayList<Float>(320)
    private var callbackActive = false

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!_enabled.value) {
                callbackActive = false
                lastFrameNanos = 0L
                return
            }
            if (lastFrameNanos > 0L) {
                val deltaMs = (frameTimeNanos - lastFrameNanos) / 1_000_000f
                if (deltaMs in 0.1f..5_000f) {
                    frameDurationsMs.add(deltaMs)
                }
            }
            lastFrameNanos = frameTimeNanos

            val nowMs = SystemClock.elapsedRealtime()
            if (windowStartMs == 0L) {
                windowStartMs = nowMs
            } else if (nowMs - windowStartMs >= WINDOW_MS && frameDurationsMs.isNotEmpty()) {
                publishWindowStats(nowMs - windowStartMs)
                frameDurationsMs.clear()
                windowStartMs = nowMs
            }

            Choreographer.getInstance().postFrameCallback(this)
        }
    }

    fun markAppCreated(context: Context, initialEnabled: Boolean) {
        appContext = context.applicationContext
        val now = SystemClock.elapsedRealtime()
        appCreateElapsedMs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            (now - Process.getStartElapsedRealtime()).coerceAtLeast(0L)
        } else {
            0L
        }
        setEnabled(initialEnabled)
    }

    fun setProfileLabel(label: String) {
        currentProfileLabel = label
        _snapshot.value = _snapshot.value.copy(profileLabel = label)
    }

    fun setEnabled(enable: Boolean) {
        if (_enabled.value == enable) {
            if (enable && !callbackActive) startFrameTracking()
            return
        }
        _enabled.value = enable
        if (enable) {
            logDeviceInfoIfNeeded()
            startFrameTracking()
        } else {
            callbackActive = false
            lastFrameNanos = 0L
            windowStartMs = 0L
            frameDurationsMs.clear()
            runCatching { Choreographer.getInstance().removeFrameCallback(frameCallback) }
        }
    }

    fun markFirstFrameDrawn() {
        if (firstFrameMarked) return
        firstFrameMarked = true
        val now = SystemClock.elapsedRealtime()
        startupToFirstFrameMs = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            (now - Process.getStartElapsedRealtime()).coerceAtLeast(0L)
        } else {
            appCreateElapsedMs
        }
        _snapshot.value = _snapshot.value.copy(startupMs = startupToFirstFrameMs)
        if (_enabled.value) {
            logDeviceInfoIfNeeded()
            BtLog.perf("startup_to_first_frame_ms=$startupToFirstFrameMs (app_onCreate_ms=$appCreateElapsedMs)")
        }
    }

    fun recordTiming(tag: String, durationMs: Long, detail: String = "") {
        if (!_enabled.value) return
        BtLog.perf(tag, durationMs, detail)
    }

    private fun startFrameTracking() {
        if (callbackActive) return
        runCatching {
            callbackActive = true
            lastFrameNanos = 0L
            windowStartMs = SystemClock.elapsedRealtime()
            frameDurationsMs.clear()
            Choreographer.getInstance().postFrameCallback(frameCallback)
        }.onFailure {
            callbackActive = false
        }
    }

    private fun publishWindowStats(elapsedMs: Long) {
        val count = frameDurationsMs.size
        if (count == 0) return
        val sorted = frameDurationsMs.sorted()
        val jankyCount = sorted.count { it > JANK_THRESHOLD_MS }
        val jankyPct = ((jankyCount * 100f) / count).toInt()
        val p95Idx = ((count - 1) * 0.95f).toInt().coerceIn(0, count - 1)
        val p95 = sorted[p95Idx]
        val max = sorted.last()
        val fps = ((count * 1000f) / elapsedMs.coerceAtLeast(1L)).toInt()
        val pssMb = readPssMb()

        val next = PerfHudSnapshot(
            fps = fps,
            jankyPercent = jankyPct,
            p95Ms = p95,
            maxMs = max,
            pssMb = pssMb,
            startupMs = startupToFirstFrameMs,
            profileLabel = currentProfileLabel
        )
        _snapshot.value = next
        BtLog.perf(
            String.format(
                Locale.US,
                "window=%ds fps=%d jank=%d%% p95=%.1fms max=%.1fms pss=%dMB profile=%s",
                elapsedMs / 1000,
                fps,
                jankyPct,
                p95,
                max,
                pssMb,
                currentProfileLabel
            )
        )
    }

    private fun readPssMb(): Int = runCatching {
        val memInfo = Debug.MemoryInfo()
        Debug.getMemoryInfo(memInfo)
        memInfo.totalPss / 1024
    }.getOrDefault(0)

    fun logDeviceInfoIfNeeded() {
        if (deviceInfoLogged) return
        val ctx = appContext ?: return
        deviceInfoLogged = true
        BtLog.perf(formatDeviceSummary(ctx))
    }

    fun formatDeviceSummary(context: Context): String {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(mi)
        val totalMemMb = mi.totalMem / (1024 * 1024)
        val availMemMb = mi.availMem / (1024 * 1024)
        val memClass = am?.memoryClass ?: 0
        val lowRam = am?.isLowRamDevice ?: false
        val dm = context.resources.displayMetrics
        val cores = Runtime.getRuntime().availableProcessors()
        val abis = Build.SUPPORTED_ABIS.joinToString(",")
        return "device=${Build.MANUFACTURER} ${Build.MODEL} sdk=${Build.VERSION.SDK_INT} " +
            "abis=[$abis] cores=$cores lowRam=$lowRam memClass=${memClass}MB " +
            "ram=${availMemMb}/${totalMemMb}MB lowMem=${mi.lowMemory} " +
            "display=${dm.widthPixels}x${dm.heightPixels}@${dm.densityDpi}dpi " +
            "profile=$currentProfileLabel"
    }

    fun buildPerfReport(context: Context): String {
        val snap = _snapshot.value
        return buildString {
            appendLine("=== NavaRide Perf Report ===")
            appendLine(formatDeviceSummary(context))
            appendLine(
                String.format(
                    Locale.US,
                    "startup_ms=%d fps=%d jank=%d%% p95=%.1fms max=%.1fms pss=%dMB",
                    snap.startupMs,
                    snap.fps,
                    snap.jankyPercent,
                    snap.p95Ms,
                    snap.maxMs,
                    snap.pssMb
                )
            )
            appendLine("============================")
        }
    }
}
