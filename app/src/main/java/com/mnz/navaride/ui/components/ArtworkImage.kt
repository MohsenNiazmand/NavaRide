package com.mnz.navaride.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.mnz.navaride.media.artwork.ArtworkLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Shows the track artwork, or [fallback] while loading / when no artwork exists. */
@Composable
fun ArtworkImage(
    contentUri: String?,
    modifier: Modifier = Modifier,
    sizePx: Int = 256,
    fallback: @Composable () -> Unit
) {
    val context = LocalContext.current
    val image by produceState<ImageBitmap?>(initialValue = null, contentUri, sizePx) {
        value = if (contentUri.isNullOrEmpty()) null else withContext(Dispatchers.IO) {
            ArtworkLoader.load(context, contentUri, sizePx)?.asImageBitmap()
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
