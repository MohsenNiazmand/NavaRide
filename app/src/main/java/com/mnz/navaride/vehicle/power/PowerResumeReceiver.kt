package com.mnz.navaride.vehicle.power

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import com.mnz.navaride.app.CarMusicApplication
import com.mnz.navaride.core.log.BtLog
import com.mnz.navaride.domain.playback.ActiveAudioSource
import com.mnz.navaride.domain.playback.PlaybackController
import com.mnz.navaride.domain.playback.PlaybackSourceCoordinator
import com.mnz.navaride.domain.playback.ResumePolicy
import com.mnz.navaride.playback.persistence.PlaybackPersistenceManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Handles vehicle power-on and resume broadcast events (such as [Intent.ACTION_BOOT_COMPLETED],
 * fast boot/quickboot broadcasts, [Intent.ACTION_POWER_CONNECTED], and [Intent.ACTION_SCREEN_ON]).
 *
 * Verifies playback eligibility against [ResumePolicy] and arbitrates with [PlaybackSourceCoordinator]
 * before triggering playback, preventing unsolicited playback when the user intentionally paused
 * or when a Bluetooth device is actively playing.
 */
class PowerResumeReceiver(
    private val delayMs: Long = 2500L,
    private val scope: CoroutineScope = CoroutineScope(Dispatchers.Main)
) : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        BtLog.power("Received broadcast action: $action")

        val app = context.applicationContext as? CarMusicApplication ?: return
        val container = app.container
        val startupPrefs = container.startupPreferences
        val coordinator = container.playbackSourceCoordinator
        val persistence = container.playbackPersistenceManager
        val controller = container.playbackController

        if (!startupPrefs.autoResumeOnPower) {
            BtLog.power("Auto-resume skipped: autoResumeOnPower is disabled in settings")
            return
        }

        executeResumeEvaluation(
            action = action,
            coordinator = coordinator,
            persistence = persistence,
            controller = controller,
            maxDurationMinutes = startupPrefs.autoResumeMaxDurationMinutes,
            goAsyncResult = runCatching { goAsync() }.getOrNull()
        )
    }

    internal fun executeResumeEvaluation(
        action: String,
        coordinator: PlaybackSourceCoordinator,
        persistence: PlaybackPersistenceManager,
        controller: PlaybackController,
        maxDurationMinutes: Int,
        goAsyncResult: PendingResult? = null
    ): kotlinx.coroutines.Job? {
        val activeSource = coordinator.activeSource.value
        if (!coordinator.canAutoResumeLocal()) {
            BtLog.power("Auto-resume skipped: local playback not permitted (activeSource=$activeSource)")
            goAsyncResult?.finish()
            return null
        }

        return scope.launch {
            try {
                val snapshot = persistence.loadSnapshot()
                val wasPlayingIntent = snapshot?.wasPlayingIntent ?: false
                val intentTime = snapshot?.intentUpdatedAt ?: 0L
                val now = System.currentTimeMillis()

                val shouldResume = ResumePolicy.shouldAutoResume(
                    wasPlayingIntent = wasPlayingIntent,
                    intentUpdatedAtMs = intentTime,
                    nowMs = now,
                    maxDurationMinutes = maxDurationMinutes,
                    activeSource = activeSource,
                    autoResumeEnabled = true
                )

                if (!shouldResume) {
                    BtLog.power("Auto-resume denied: wasPlayingIntent=$wasPlayingIntent, elapsedSec=${(now - intentTime) / 1000}, maxDurationMin=$maxDurationMinutes")
                    return@launch
                }

                if (delayMs > 0) {
                    BtLog.power("Auto-resume granted. Waiting ${delayMs}ms for audio hardware readiness...")
                    delay(delayMs)

                    // Re-check persisted intent after delay: if user explicitly paused during the
                    // wait window, respect the pause and abort auto-resume.
                    val latestSnapshot = persistence.loadSnapshot()
                    if (latestSnapshot?.wasPlayingIntent == false) {
                        BtLog.power("Auto-resume aborted: user paused playback during delay")
                        return@launch
                    }
                }

                if (!coordinator.canAutoResumeLocal()) {
                    BtLog.power("Auto-resume aborted: activeSource changed to ${coordinator.activeSource.value} during delay")
                    return@launch
                }

                try {
                    if (!controller.isPlaying) {
                        controller.restoreSession()
                        controller.play()
                        BtLog.power("Auto-resume triggered playback successfully (action=$action)")
                    } else {
                        BtLog.power("Auto-resume skipped: local player is already playing (action=$action)")
                    }
                } catch (e: Exception) {
                    BtLog.power("Auto-resume playback start failed: ${e.message}")
                }
            } catch (e: Exception) {
                BtLog.power("PowerResumeReceiver error during evaluation: ${e.message}")
            } finally {
                runCatching { goAsyncResult?.finish() }
            }
        }
    }

    fun register(context: Context, customActions: Set<String> = emptySet()) {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_SCREEN_ON)
            customActions.forEach { action ->
                if (action.isNotBlank()) addAction(action)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(this, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(this, filter)
        }
    }

    fun unregister(context: Context) {
        runCatching { context.unregisterReceiver(this) }
    }
}
