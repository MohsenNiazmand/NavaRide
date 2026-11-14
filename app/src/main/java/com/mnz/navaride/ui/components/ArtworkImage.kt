package com.mnz.navaride.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    fallback: @Composable () -> Unit = { ArtworkPlaceholder() }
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

/**
 * Refined placeholder for missing artwork with subtle diagonal gradient,
 * subtle border, and a crisp centered vector icon or styled monogram.
 */
@Composable
fun ArtworkPlaceholder(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(12.dp),
    icon: ImageVector? = Icons.Rounded.MusicNote,
    monogram: String? = null
) {
    val gradient = Brush.linearGradient(
        colors = listOf(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        ),
        start = Offset.Zero,
        end = Offset.Infinite
    )
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(gradient, shape)
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (!monogram.isNullOrBlank()) {
            Text(
                text = monogram.take(1).uppercase(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        } else if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}
