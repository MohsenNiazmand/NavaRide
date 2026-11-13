package com.mnz.navaride.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import com.mnz.navaride.media.artwork.ArtworkLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Keeps an accent color readable on dark surfaces: not too pale, not too dark. */
fun normalizeAccent(color: Color): Color = when {
    color.luminance() > 0.55f -> lerp(color, Color.Black, 0.35f)
    color.luminance() < 0.06f -> lerp(color, Color.White, 0.3f)
    else -> color
}

/** Dominant vibrant color of the artwork for [contentUri], or null when there is no artwork. */
@Composable
fun rememberArtworkAccent(contentUri: String?): State<Color?> {
    val context = LocalContext.current
    return produceState<Color?>(initialValue = null, contentUri) {
        value = if (contentUri.isNullOrEmpty()) null else withContext(Dispatchers.IO) {
            ArtworkLoader.load(context, contentUri, 128)?.let { bitmap ->
                val palette = Palette.from(bitmap).maximumColorCount(12).generate()
                val swatch = palette.vibrantSwatch ?: palette.dominantSwatch ?: palette.mutedSwatch
                swatch?.rgb?.let { normalizeAccent(Color(it)) }
            }
        }
    }
}
