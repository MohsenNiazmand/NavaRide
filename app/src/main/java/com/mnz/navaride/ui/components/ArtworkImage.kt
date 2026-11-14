package com.mnz.navaride.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.mnz.navaride.media.artwork.ArtworkLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Pure check for whether [ArtworkImage] needs to launch an async load for [contentUri].
 * Keying state by `(contentUri, sizePx)` ensures a track change never keeps the previous track's bitmap.
 */
internal fun shouldLoadArtwork(
    contentUri: String?,
    hasBitmapForCurrentKey: Boolean,
    loadEnabled: Boolean
): Boolean = !contentUri.isNullOrEmpty() && !hasBitmapForCurrentKey && loadEnabled

/** Shows the track artwork, or [fallback] while loading / when no artwork exists. */
@Composable
fun ArtworkImage(
    contentUri: String?,
    modifier: Modifier = Modifier,
    sizePx: Int = 256,
    loadEnabled: Boolean = true,
    fallback: @Composable () -> Unit
) {
    val context = LocalContext.current
    // Keyed by (contentUri, sizePx) so changing tracks immediately resets to the new track's
    // cached bitmap (or null while loading) instead of keeping the previous track's image.
    var image by remember(contentUri, sizePx) {
        val cached = contentUri?.takeIf { it.isNotEmpty() }
            ?.let { ArtworkLoader.peek(it, sizePx)?.asImageBitmap() }
        mutableStateOf<ImageBitmap?>(cached)
    }
    LaunchedEffect(contentUri, sizePx, loadEnabled) {
        if (!shouldLoadArtwork(contentUri, hasBitmapForCurrentKey = image != null, loadEnabled = loadEnabled)) {
            return@LaunchedEffect
        }
        val targetUri = contentUri ?: return@LaunchedEffect
        image = withContext(Dispatchers.IO) {
            ArtworkLoader.load(context, targetUri, sizePx)?.asImageBitmap()
        }
    }
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        val bitmap = image
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
        } else {
            fallback()
        }
    }
}
