package com.mnz.navaride.ui.components

import android.content.Context
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.palette.graphics.Palette
import com.mnz.navaride.media.artwork.ArtworkLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val accentCache = LruCache<String, Color>(256)
private const val ACCENT_PREFS_NAME = "artwork_accent_cache"
private const val MAX_PERSISTED_ACCENTS = 500

/** Keeps an accent color readable on dark surfaces: not too pale, not too dark. */
fun normalizeAccent(color: Color): Color = when {
    color.luminance() > 0.55f -> lerp(color, Color.Black, 0.35f)
    color.luminance() < 0.06f -> lerp(color, Color.White, 0.3f)
    else -> color
}

/**
 * Computes the exact opaque color at the top edge of the Now Playing screen, where the
 * darkened theme background is overlaid with `glow.copy(alpha = 0.50f)`.
 */
fun computeNowPlayingTopColor(themeBackground: Color, accent: Color): Color {
    val background = lerp(themeBackground, Color.Black, 0.55f)
    val glow = lerp(accent, Color.Black, 0.45f)
    return lerp(background, glow, 0.50f)
}

/**
 * Returns the status bar color that seamlessly matches the top of the currently visible screen.
 */
fun computeStatusBarColor(
    isNowPlayingTab: Boolean,
    themeBackground: Color,
    nowPlayingAccent: Color
): Color = if (isNowPlayingTab) {
    computeNowPlayingTopColor(themeBackground, nowPlayingAccent)
} else {
    themeBackground
}

/** True when status bar icons should be dark (on a light background). */
fun shouldUseLightStatusBarIcons(statusBarColor: Color): Boolean =
    statusBarColor.luminance() > 0.5f

/** Dominant vibrant color of the artwork for [contentUri], or null when there is no artwork. */
@Composable
fun rememberArtworkAccent(contentUri: String?): State<Color?> {
    val context = LocalContext.current
    val cached = if (contentUri.isNullOrEmpty()) null else accentCache.get(contentUri)
    return produceState<Color?>(initialValue = cached, contentUri) {
        if (contentUri.isNullOrEmpty()) {
            value = null
            return@produceState
        }
        accentCache.get(contentUri)?.let {
            value = it
            return@produceState
        }
        val computed = withContext(Dispatchers.IO) {
            val prefs = context.applicationContext.getSharedPreferences(ACCENT_PREFS_NAME, Context.MODE_PRIVATE)
            if (prefs.contains(contentUri)) {
                val saved = prefs.getInt(contentUri, 0)
                return@withContext if (saved == 0) null else Color(saved)
            }
            val color = ArtworkLoader.load(context, contentUri, 128)?.let { bitmap ->
                val palette = Palette.from(bitmap)
                    .resizeBitmapArea(64 * 64)
                    .maximumColorCount(12)
                    .generate()
                val swatch = palette.vibrantSwatch ?: palette.dominantSwatch ?: palette.mutedSwatch
                swatch?.rgb?.let { normalizeAccent(Color(it)) }
            }
            if (prefs.all.size > MAX_PERSISTED_ACCENTS) {
                prefs.edit().clear().putInt(contentUri, color?.toArgb() ?: 0).apply()
            } else {
                prefs.edit().putInt(contentUri, color?.toArgb() ?: 0).apply()
            }
            color
        }
        if (computed != null) accentCache.put(contentUri, computed)
        value = computed
    }
}
