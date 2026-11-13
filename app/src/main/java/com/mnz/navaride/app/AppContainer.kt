package com.mnz.navaride.app

import android.content.Context
import com.mnz.navaride.core.coroutine.AppDispatchers
import com.mnz.navaride.domain.playback.PlaybackController
import com.mnz.navaride.domain.repository.MediaSourceRepository
import com.mnz.navaride.media.source.StorageMediaSourceManager
import com.mnz.navaride.playback.controller.Media3PlaybackController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob

/**
 * Manual DI container. Holds app-level singletons.
 * Avoids DI framework overhead until real complexity justifies it (see ADR-005).
 */
class AppContainer(private val context: Context) {
    val dispatchers = AppDispatchers()
    private val appScope = CoroutineScope(SupervisorJob() + dispatchers.main)

    val playbackController: PlaybackController by lazy {
        Media3PlaybackController(context, appScope)
    }

    val mediaSourceRepository: MediaSourceRepository by lazy {
        StorageMediaSourceManager(context)
    }
}
