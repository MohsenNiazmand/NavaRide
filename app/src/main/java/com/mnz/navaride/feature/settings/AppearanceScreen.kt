package com.mnz.navaride.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mnz.navaride.R
import com.mnz.navaride.core.perf.PerformanceMode
import com.mnz.navaride.core.perf.VisualizerQuality
import com.mnz.navaride.ui.theme.AppTheme

@Composable
fun AppearanceScreen(
    languageTag: String,
    theme: AppTheme,
    onLanguageChange: (String) -> Unit,
    onThemeChange: (AppTheme) -> Unit,
    performanceMode: PerformanceMode = PerformanceMode.AUTO,
    onPerformanceModeChange: (PerformanceMode) -> Unit = {},
    visualizerQuality: VisualizerQuality = VisualizerQuality.AUTO,
    onVisualizerQualityChange: (VisualizerQuality) -> Unit = {},
    autoDetectedLite: Boolean = false
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = stringResource(R.string.appearance_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(bottom = 16.dp)
        )
        Text(stringResource(R.string.language_title), style = MaterialTheme.typography.titleLarge)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            listOf(
                "" to R.string.language_system,
                "en" to R.string.language_english,
                "fa" to R.string.language_persian
            ).forEach { (tag, label) ->
                FilterChip(
                    selected = languageTag == tag,
                    onClick = { onLanguageChange(tag) },
                    modifier = Modifier.height(56.dp),
                    label = { Text(stringResource(label), style = MaterialTheme.typography.titleMedium) }
                )
            }
        }
        Text(
            stringResource(R.string.theme_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            listOf(
                AppTheme.SYSTEM to R.string.theme_system,
                AppTheme.DARK to R.string.theme_dark,
                AppTheme.LIGHT to R.string.theme_light
            ).forEach { (t, label) ->
                FilterChip(
                    selected = theme == t,
                    onClick = { onThemeChange(t) },
                    modifier = Modifier.height(56.dp),
                    label = { Text(stringResource(label), style = MaterialTheme.typography.titleMedium) }
                )
            }
        }

        Text(
            stringResource(R.string.perf_mode_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp)
        )
        Text(
            stringResource(
                if (autoDetectedLite) R.string.perf_mode_auto_hint_lite else R.string.perf_mode_auto_hint_full
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            listOf(
                PerformanceMode.AUTO to R.string.perf_mode_auto,
                PerformanceMode.LITE to R.string.perf_mode_lite,
                PerformanceMode.FULL to R.string.perf_mode_full
            ).forEach { (mode, label) ->
                FilterChip(
                    selected = performanceMode == mode,
                    onClick = { onPerformanceModeChange(mode) },
                    modifier = Modifier.height(56.dp),
                    label = { Text(stringResource(label), style = MaterialTheme.typography.titleMedium) }
                )
            }
        }

        Text(
            stringResource(R.string.visualizer_quality_title),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 16.dp)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            listOf(
                VisualizerQuality.AUTO to R.string.perf_mode_auto,
                VisualizerQuality.OFF to R.string.visualizer_quality_off,
                VisualizerQuality.LOW to R.string.visualizer_quality_low,
                VisualizerQuality.HIGH to R.string.visualizer_quality_high
            ).forEach { (q, label) ->
                FilterChip(
                    selected = visualizerQuality == q,
                    onClick = { onVisualizerQualityChange(q) },
                    modifier = Modifier.height(56.dp),
                    label = { Text(stringResource(label), style = MaterialTheme.typography.titleMedium) }
                )
            }
        }
    }
}
